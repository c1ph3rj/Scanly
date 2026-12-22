package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import android.util.Log
import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.ml.restore.PageSharpness
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.PageFilterAdjustmentsApplier
import `in`.c1ph3rj.scanly.core.processing.PageImageProfile
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import kotlin.math.roundToInt

/**
 * The page engine: the one place an upright photo becomes a finished page.
 *
 * ```
 * photo ── prepare ──► clean page ── draw ──► look ── tone ──► finished page
 *          cut out                  Auto, classic      brightness, contrast,
 *          straighten               or AI look         colour, sharpness
 *          show-through
 *          sharpen
 * ```
 *
 * Saving calls [render], which runs all three phases. The editor calls the phases one by one and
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
     * Phase 1: a clean page from [photo], which is taken over (returned inside the result, or
     * recycled). Throws when the page cannot be cut out; every other step is skipped if it fails.
     */
    suspend fun prepare(photo: Bitmap, recipe: PageRecipe): PreparedPage {
        val (bitmap, reports) = preparation.run(photo, recipe)
        reports.filter { it.outcome == StepReport.Outcome.FAILED }.forEach { step ->
            Log.w(TAG, "Skipped \"${step.name}\": it failed", step.error)
        }
        return PreparedPage(bitmap, recipe.showsScreen, reports)
    }

    /** Phase 2: [page] drawn in [look]. [page] stays usable for the next look. */
    fun draw(
        page: PreparedPage,
        look: PageFilterPreset,
        intensity: Float = 1f,
        restoreWithAi: Boolean = false,
    ): DrawnLook = PageLooks.draw(page.bitmap, look, intensity, restoreWithAi, page::restorationMaps) { page.profile }

    /**
     * [page] in every one of [looks], small, for the picker. Measurements come from the full page, so
     * a thumbnail shows what saving gives. Looks may share a bitmap: do not recycle them.
     */
    fun drawThumbnails(
        page: PreparedPage,
        looks: List<PageFilterPreset>,
        restoreWithAi: Boolean = false,
    ): Map<PageFilterPreset, Bitmap> {
        val small = page.bitmap.shrunkTo(THUMBNAIL_EDGE)
        return try {
            PageLooks.drawAll(small, looks, restoreWithAi, page::restorationMaps, page.profile)
        } finally {
            if (small !== page.bitmap) small.recycle()
        }
    }

    /** Phase 3: the user's tonal tweaks. Returns [drawn] itself when there is nothing to change or it fails. */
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
        val drawn = try {
            draw(page, recipe.look, adjustments.intensity, recipe.restoreWithAi)
        } finally {
            page.bitmap.recycle()
        }
        val finished = tone(drawn.bitmap, adjustments)
        if (finished !== drawn.bitmap) drawn.bitmap.recycle()
        return RenderedPage(finished, drawn.look, page.reports)
    }

    private fun Bitmap.shrunkTo(longestEdge: Int): Bitmap {
        val scale = longestEdge / maxOf(width, height).toFloat()
        if (scale >= 1f) return this
        return Bitmap.createScaledBitmap(
            this, (width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1), true,
        )
    }
}

/** A clean page ready for any look. */
class PreparedPage internal constructor(
    val bitmap: Bitmap,
    private val showsScreen: Boolean = false,
    val reports: List<StepReport> = emptyList(),
) {
    /** The page's measurements, shared by every look drawn from it; null when they cannot be taken. */
    val profile: PageImageProfile? by lazy {
        runCatchingImageWork { OpenCvPageFilterProcessor.analyze(bitmap) }.getOrNull()?.copy(screenLikely = showsScreen)
    }

    private var maps: FloatArray? = null

    /** The restoration model's answer, shared by every AI look drawn from this page. A failure is tried again. */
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
}

class RenderedPage internal constructor(
    val bitmap: Bitmap,
    /** The look that was drawn; Auto is replaced by the one it picked. */
    val look: PageFilterPreset,
    val reports: List<StepReport>,
)
