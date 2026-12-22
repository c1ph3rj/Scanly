package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.processing.AdaptivePageFilterTuning
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.PageImageProfile
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset

/** A page drawn in a look. [look] is the one actually used: Auto becomes the look it picked. */
data class DrawnLook(val bitmap: Bitmap, val look: PageFilterPreset)

/**
 * Draws a page's look, choosing between the classic OpenCV looks and the AI restoration looks.
 * An AI look that cannot be drawn (models missing, out of memory) becomes its closest classic look,
 * so a page is never lost. Sources are never changed or recycled.
 */
object PageLooks {
    fun draw(
        page: Bitmap,
        look: PageFilterPreset,
        intensity: Float = 1f,
        restoreWithAi: Boolean = false,
        /** The restoration model's answer for this page; asked for only when an AI look is drawn. */
        maps: () -> FloatArray? = { PageRestoration.predictMaps(page) },
        /** The page's measurements; asked for only when the look needs them. */
        profile: () -> PageImageProfile?,
    ): DrawnLook {
        val chosen = resolve(look, restoreWithAi, profile)
        if (chosen.isAiRestoration) {
            PageRestoration.renderLook(page, chosen, intensity, maps)?.let { return DrawnLook(it, chosen) }
        }
        val classic = chosen.classicFallback
        val usesProfile = classic != PageFilterPreset.ORIGINAL
        val applied = OpenCvPageFilterProcessor.applyWithResolvedPreset(
            page, classic, if (usesProfile) profile() else null, intensity,
        )
        return DrawnLook(applied.bitmap, applied.appliedPreset)
    }

    /**
     * Every look in [looks] at its designed strength, for picker thumbnails. Analysis and the AI
     * pass are shared, and looks that come out the same may share one bitmap: do not recycle them.
     */
    fun drawAll(
        page: Bitmap,
        looks: List<PageFilterPreset>,
        restoreWithAi: Boolean = false,
        maps: () -> FloatArray? = { PageRestoration.predictMaps(page) },
        profile: PageImageProfile?,
    ): Map<PageFilterPreset, Bitmap> {
        val chosen = looks.associateWith { resolve(it, restoreWithAi) { profile } }
        val restored = PageRestoration.renderLooks(page, chosen.values.filter { it.isAiRestoration }.distinct(), maps)
        val classic = OpenCvPageFilterProcessor.applyAll(
            page, chosen.values.filter { it !in restored }.map { it.classicFallback }.distinct(), profile,
        )
        return chosen.mapValues { (_, look) -> restored[look] ?: classic.getValue(look.classicFallback) }
    }

    /** Auto becomes the look it picks for this page; every other look is itself. */
    private fun resolve(
        look: PageFilterPreset,
        restoreWithAi: Boolean,
        profile: () -> PageImageProfile?,
    ): PageFilterPreset {
        if (look != PageFilterPreset.AUTO) return look
        val classic = AdaptivePageFilterTuning.automatic(profile())
        return if (restoreWithAi) PageRestoration.autoLook(classic) else classic
    }
}
