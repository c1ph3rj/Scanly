package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import android.util.Log
import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.ml.restore.PageSharpness
import `in`.c1ph3rj.scanly.core.processing.AdaptivePageFilterTuning
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.PageFilterAdjustmentsApplier
import `in`.c1ph3rj.scanly.core.processing.PageImageProfile
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import kotlin.math.roundToInt

/**
 * The page engine: the one place an upright photo becomes a finished page.
 *
 * ```
 * photo ── prepare ──► page ── clean up ──► clean page ── draw ──► look ── tone ──► finished page
 *          cut out             AI: no shadow,             the filter       brightness, contrast,
 *          straighten          clean or B&W                                colour, sharpness
 *          show-through
 *          sharpen
 * ```
 *
 * Saving calls [render], which runs all four phases. The editor calls the phases one by one and
 * keeps each result, so moving a slider redraws only what changed. Both give the same page because
 * they run the same code, the preview on a smaller copy of the photo. So add or change page work
 * here (or in [PageSteps]), never in a caller.
 *
 * The engine knows nothing about files, settings, storage or screens; see `DocumentEngine` for those.
 * It is slow and stays on the caller's thread: never call it from the main thread.
 */
object PageEngine {
    private const val TAG = "PageEngine"
    private const val THUMBNAIL_EDGE = 320

    private val preparation = PagePipeline(PageSteps.prepare, release = Bitmap::recycle)

    /**
     * Phase 1: the page from [photo], which is taken over (returned inside the result, or
     * recycled). Throws when the page cannot be cut out; every other step is skipped if it fails.
     */
    suspend fun prepare(photo: Bitmap, recipe: PageRecipe): PreparedPage {
        val (bitmap, reports) = preparation.run(photo, recipe)
        reports.filter { it.outcome == StepReport.Outcome.FAILED }.forEach { step ->
            Log.w(TAG, "Skipped \"${step.name}\": it failed", step.error)
        }
        return PreparedPage(bitmap, recipe.showsScreen, reports)
    }

    /**
     * Phase 2: [page] cleaned up by the AI models, as a page of its own that filters are drawn on
     * and measured from. [page] itself when [cleanup] is off, null when the models could not run.
     */
    fun cleanUp(page: PreparedPage, cleanup: AiCleanup, strength: Float = 1f): PreparedPage? {
        if (cleanup == AiCleanup.OFF) return page
        return PageRestoration.cleanUp(page.bitmap, cleanup, strength, page::restorationMaps)?.let(page::withImage)
    }

    /** [page] in every cleanup, small, for the picker. Only [AiCleanup.OFF] when the models could not run. */
    fun cleanUpThumbnails(page: PreparedPage): Map<AiCleanup, Bitmap> {
        val small = page.bitmap.shrunkTo(THUMBNAIL_EDGE)
        // Off shows the page itself, so it must not be the caller's own bitmap.
        val off = if (small === page.bitmap) small.copy(Bitmap.Config.ARGB_8888, false) else small
        return mapOf(AiCleanup.OFF to off) + PageRestoration.cleanUps(small, AiCleanup.entries, page::restorationMaps)
    }

    /** Phase 3: [page] drawn in [look]. [page] stays usable for the next look. */
    fun draw(page: PreparedPage, look: PageFilterPreset, intensity: Float = 1f): DrawnLook =
        PageLooks.draw(page.bitmap, look, intensity) { page.profile }

    /**
     * [page] in every one of [looks], small, for the picker. Measurements come from the full page, so
     * a thumbnail shows what saving gives. Looks may share a bitmap: do not recycle them.
     */
    fun drawThumbnails(page: PreparedPage, looks: List<PageFilterPreset>): Map<PageFilterPreset, Bitmap> {
        val small = page.bitmap.shrunkTo(THUMBNAIL_EDGE)
        return try {
            PageLooks.drawAll(small, looks, page.profile)
        } finally {
            if (small !== page.bitmap) small.recycle()
        }
    }

    /** Phase 4: the user's tonal tweaks. Returns [drawn] itself when there is nothing to change or it fails. */
    fun tone(drawn: Bitmap, adjustments: PageFilterAdjustments): Bitmap {
        if (!PageFilterAdjustmentsApplier.changesTone(adjustments)) return drawn
        return runCatchingImageWork { PageFilterAdjustmentsApplier.apply(drawn, adjustments) }
            .onFailure { Log.w(TAG, "Skipped tone adjustments: they failed", it) }
            .getOrDefault(drawn)
    }

    /** All phases at once. Takes over [photo]; the caller owns the finished page. */
    suspend fun render(photo: Bitmap, recipe: PageRecipe): RenderedPage {
        val adjustments = recipe.adjustments.sanitized()
        val page = prepare(photo, recipe)
        var clean = page
        var cleanup = AiCleanup.OFF
        val drawn = try {
            val wanted = adjustments.ai.cleanup
            if (wanted != AiCleanup.OFF && (!recipe.cleanUpDocumentsOnly || page.isDocument)) {
                val cleaned = cleanUp(page, wanted, adjustments.cleanupStrength(recipe.look))
                if (cleaned == null) Log.w(TAG, "Skipped the AI cleanup: it could not run") else {
                    clean = cleaned
                    cleanup = wanted
                }
            }
            draw(clean, recipe.look, adjustments.intensity)
        } finally {
            page.bitmap.recycle()
            if (clean !== page) clean.bitmap.recycle()
        }
        val finished = tone(drawn.bitmap, adjustments)
        if (finished !== drawn.bitmap) drawn.bitmap.recycle()
        return RenderedPage(finished, drawn.look, page.reports, cleanup)
    }

    private fun Bitmap.shrunkTo(longestEdge: Int): Bitmap {
        val scale = longestEdge / maxOf(width, height).toFloat()
        if (scale >= 1f) return this
        return Bitmap.createScaledBitmap(
            this, (width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1), true,
        )
    }
}

/** A page ready for any look. */
class PreparedPage internal constructor(
    val bitmap: Bitmap,
    private val showsScreen: Boolean = false,
    val reports: List<StepReport> = emptyList(),
) {
    /** The page's measurements, shared by every look drawn from it; null when they cannot be taken. */
    val profile: PageImageProfile? by lazy {
        runCatchingImageWork { OpenCvPageFilterProcessor.analyze(bitmap) }.getOrNull()?.copy(screenLikely = showsScreen)
    }

    /** Whether this is print on paper, rather than a photo, a screen or a vivid picture. */
    internal val isDocument: Boolean
        get() = AdaptivePageFilterTuning.automatic(profile) in DOCUMENT_LOOKS

    /** This page showing [image] instead. */
    internal fun withImage(image: Bitmap) = PreparedPage(image, showsScreen, reports)

    private var maps: FloatArray? = null

    /** The restoration model's answer, shared by every cleanup drawn from this page. A failure is tried again. */
    @Synchronized
    internal fun restorationMaps(): FloatArray? = maps ?: PageRestoration.predictMaps(bitmap)?.also { maps = it }

    /** Whether AI sharpen helps (or already helped) this page; null when it is not available. Slow on first use. */
    val isBlurry: Boolean? by lazy {
        when {
            !PageRestoration.isAvailable -> null
            reports.any { it.name == PageSteps.Sharpen.name && it.outcome == StepReport.Outcome.CHANGED } -> true
            else -> runCatchingImageWork { PageSharpness.isBlurry(bitmap) }.getOrNull()
        }
    }

    private companion object {
        /** What Auto picks for documents. */
        val DOCUMENT_LOOKS = setOf(PageFilterPreset.MAGIC_COLOR, PageFilterPreset.GRAYSCALE, PageFilterPreset.FADED)
    }
}

class RenderedPage internal constructor(
    val bitmap: Bitmap,
    /** The look that was drawn; Auto is replaced by the one it picked. */
    val look: PageFilterPreset,
    val reports: List<StepReport>,
    /** The AI cleanup that was drawn: off when it was skipped or could not run. */
    val cleanup: AiCleanup = AiCleanup.OFF,
)
