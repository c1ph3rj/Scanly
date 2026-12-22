package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.processing.AdaptivePageFilterTuning
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.PageImageProfile
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset

/** A page drawn in a look. [look] is the one actually used: Auto becomes the look it picked. */
data class DrawnLook(val bitmap: Bitmap, val look: PageFilterPreset)

/** Draws a page's look. Sources are never changed or recycled. */
object PageLooks {
    fun draw(
        page: Bitmap,
        look: PageFilterPreset,
        intensity: Float = 1f,
        /** The page's measurements; asked for only when the look needs them. */
        profile: () -> PageImageProfile?,
    ): DrawnLook {
        val chosen = resolve(look, profile)
        val usesProfile = chosen != PageFilterPreset.ORIGINAL
        val applied = OpenCvPageFilterProcessor.applyWithResolvedPreset(
            page, chosen, if (usesProfile) profile() else null, intensity,
        )
        return DrawnLook(applied.bitmap, applied.appliedPreset)
    }

    /**
     * Every look in [looks] at its designed strength, for picker thumbnails. Looks that come out the
     * same share one bitmap: do not recycle them.
     */
    fun drawAll(
        page: Bitmap,
        looks: List<PageFilterPreset>,
        profile: PageImageProfile?,
    ): Map<PageFilterPreset, Bitmap> {
        val chosen = looks.associateWith { resolve(it) { profile } }
        val drawn = OpenCvPageFilterProcessor.applyAll(page, chosen.values.distinct(), profile)
        return chosen.mapValues { (_, look) -> drawn.getValue(look) }
    }

    /** Auto becomes the look it picks for this page; every other look is itself. */
    private fun resolve(look: PageFilterPreset, profile: () -> PageImageProfile?): PageFilterPreset =
        if (look == PageFilterPreset.AUTO) AdaptivePageFilterTuning.automatic(profile()) else look
}
