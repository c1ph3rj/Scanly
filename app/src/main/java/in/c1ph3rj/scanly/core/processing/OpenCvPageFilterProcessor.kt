package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.common.runCatchingCancellable
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.processing.filter.PageFilterEngine
import `in`.c1ph3rj.scanly.core.processing.filter.PageImageAnalyzer
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat

object OpenCvPageFilterProcessor {

    data class AppliedFilter(
        val bitmap: Bitmap,
        /**
         * Preset that was selected for this pass (Auto resolves to a concrete look).
         * If rendering fails, [bitmap] is an unfiltered copy and this is [PageFilterPreset.ORIGINAL].
         */
        val appliedPreset: PageFilterPreset,
    )

    @Volatile
    private var initialized = false

    /**
     * @param intensity filter strength (0 = lighting correction only, 1 = tuned default, 1.5 = max).
     */
    fun apply(
        sourceBitmap: Bitmap,
        filterPreset: PageFilterPreset,
        profile: PageImageProfile? = null,
        intensity: Float = 1f,
    ): Bitmap = applyWithResolvedPreset(sourceBitmap, filterPreset, profile, intensity).bitmap

    fun applyWithResolvedPreset(
        sourceBitmap: Bitmap,
        filterPreset: PageFilterPreset,
        profile: PageImageProfile? = null,
        intensity: Float = 1f,
    ): AppliedFilter {
        if (filterPreset == PageFilterPreset.AUTO && PageRestoration.active) {
            // With AI page restoration on, Auto picks the AI look for document pages.
            val resolvedProfile = profile ?: runCatchingCancellable { analyze(sourceBitmap) }.getOrNull()
            val target = PageRestoration.autoLook(resolvePreset(PageFilterPreset.AUTO, resolvedProfile))
            if (target.isAiRestoration) return applyWithResolvedPreset(sourceBitmap, target, resolvedProfile, intensity)
        }
        if (filterPreset.isAiRestoration) {
            PageRestoration.renderLook(sourceBitmap, filterPreset, intensity)?.let { rendered ->
                return AppliedFilter(bitmap = rendered, appliedPreset = filterPreset)
            }
            // Models missing or rendering failed: keep a processed page with the closest classic look.
            return applyWithResolvedPreset(sourceBitmap, filterPreset.classicFallback, profile, intensity)
        }
        ensureInitialized()
        if (filterPreset == PageFilterPreset.ORIGINAL) {
            return AppliedFilter(
                bitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, false),
                appliedPreset = PageFilterPreset.ORIGINAL,
            )
        }

        val sourceRgba = sourceBitmap.toMat()
        return try {
            val resolvedProfile = profile ?: runCatchingCancellable {
                PageImageAnalyzer.analyze(
                    sourceRgba = sourceRgba,
                    sourceAspectRatio = aspectRatio(sourceBitmap.width, sourceBitmap.height),
                )
            }.getOrNull()
            val resolvedPreset = resolvePreset(filterPreset, resolvedProfile)
            val rendered = runCatchingCancellable {
                PageFilterEngine.render(
                    sourceRgba = sourceRgba,
                    filterPreset = resolvedPreset,
                    profile = resolvedProfile,
                    intensity = intensity.toDouble(),
                    renderLongestEdge = maxOf(sourceBitmap.width, sourceBitmap.height),
                )
            }.getOrNull()
            if (rendered != null) {
                AppliedFilter(bitmap = rendered, appliedPreset = resolvedPreset)
            } else {
                AppliedFilter(
                    bitmap = sourceRgba.toBitmap(),
                    appliedPreset = PageFilterPreset.ORIGINAL,
                )
            }
        } finally {
            sourceRgba.release()
        }
    }

    fun analyze(sourceBitmap: Bitmap): PageImageProfile {
        ensureInitialized()
        val sourceRgba = sourceBitmap.toMat()
        return try {
            PageImageAnalyzer.analyze(
                sourceRgba = sourceRgba,
                sourceAspectRatio = aspectRatio(sourceBitmap.width, sourceBitmap.height),
            )
        } finally {
            sourceRgba.release()
        }
    }

    /** Resolves Auto to a concrete preset using the same analysis as rendering. */
    private fun resolvePreset(
        filterPreset: PageFilterPreset,
        profile: PageImageProfile?,
    ): PageFilterPreset =
        if (filterPreset == PageFilterPreset.AUTO) {
            AdaptivePageFilterTuning.automatic(profile)
        } else {
            filterPreset
        }

    internal fun applyAll(
        sourceBitmap: Bitmap,
        filterPresets: List<PageFilterPreset> = PageFilterPreset.entries,
        profile: PageImageProfile? = null,
    ): Map<PageFilterPreset, Bitmap> {
        ensureInitialized()
        val resolvedProfile = profile ?: runCatchingCancellable { analyze(sourceBitmap) }.getOrNull()
        // Auto's thumbnail shows what saving will give, including the AI look when restoration is on.
        val autoTarget = if (PageFilterPreset.AUTO in filterPresets && PageRestoration.active) {
            PageRestoration.autoLook(resolvePreset(PageFilterPreset.AUTO, resolvedProfile))
        } else {
            null
        }
        // AI looks share one pass of the map model; any it cannot draw get their classic look.
        val restored = PageRestoration.renderLooks(
            sourceBitmap,
            (filterPresets + listOfNotNull(autoTarget)).filter { it.isAiRestoration }.distinct(),
        )
        val sourceRgba = sourceBitmap.toMat()
        return try {
            val renderLongestEdge = maxOf(sourceBitmap.width, sourceBitmap.height)
            filterPresets.associateWith { filterPreset ->
                val restoredLook = if (filterPreset == PageFilterPreset.AUTO && autoTarget != null) {
                    restored[autoTarget]?.let { it.copy(it.config ?: Bitmap.Config.ARGB_8888, false) }
                } else {
                    restored[filterPreset]
                }
                if (restoredLook != null) {
                    restoredLook
                } else if (filterPreset == PageFilterPreset.ORIGINAL) {
                    sourceRgba.toBitmap()
                } else {
                    val resolvedPreset = resolvePreset(filterPreset.classicFallback, resolvedProfile)
                    runCatchingCancellable {
                        PageFilterEngine.render(
                            sourceRgba = sourceRgba,
                            filterPreset = resolvedPreset,
                            profile = resolvedProfile,
                            intensity = 1.0,
                            renderLongestEdge = renderLongestEdge,
                        )
                    }.getOrElse {
                        sourceRgba.toBitmap()
                    }
                }
            }
        } finally {
            sourceRgba.release()
        }
    }

    internal fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            check(OpenCVLoader.initLocal()) { "OpenCV could not be initialized." }
            initialized = true
        }
    }

    private fun Bitmap.toMat(): Mat {
        val mat = Mat(height, width, CvType.CV_8UC4)
        Utils.bitmapToMat(this, mat)
        return mat
    }

    private fun Mat.toBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(cols(), rows(), Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(this, bitmap)
        return bitmap
    }

    private fun aspectRatio(width: Int, height: Int): Double {
        val shortEdge = minOf(width, height).coerceAtLeast(1)
        return maxOf(width, height).toDouble() / shortEdge.toDouble()
    }
}
