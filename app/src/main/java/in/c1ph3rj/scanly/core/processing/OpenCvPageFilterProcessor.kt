package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.common.runCatchingCancellable
import `in`.c1ph3rj.scanly.core.processing.filter.PageFilterEngine
import `in`.c1ph3rj.scanly.core.processing.filter.PageImageAnalyzer
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat

/**
 * The classic looks, drawn with OpenCV: analysis, one look or many. AI looks are not drawn here;
 * [`in`.c1ph3rj.scanly.core.engine.PageLooks] chooses between the two.
 */
object OpenCvPageFilterProcessor {

    data class AppliedFilter(
        val bitmap: Bitmap,
        /**
         * Preset that was selected for this pass (Auto resolves to a concrete look).
         * If rendering fails, [bitmap] is an unfiltered copy and this is [PageFilterPreset.ORIGINAL].
         */
        val appliedPreset: PageFilterPreset,
    )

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

    /** Auto becomes the look it picks for this page; AI looks become their closest classic look. */
    private fun resolvePreset(
        filterPreset: PageFilterPreset,
        profile: PageImageProfile?,
    ): PageFilterPreset =
        if (filterPreset == PageFilterPreset.AUTO) {
            AdaptivePageFilterTuning.automatic(profile)
        } else {
            filterPreset.classicFallback
        }

    internal fun applyAll(
        sourceBitmap: Bitmap,
        filterPresets: List<PageFilterPreset> = PageFilterPreset.entries,
        profile: PageImageProfile? = null,
    ): Map<PageFilterPreset, Bitmap> {
        if (filterPresets.isEmpty()) return emptyMap()
        ensureInitialized()
        val resolvedProfile = profile ?: runCatchingCancellable { analyze(sourceBitmap) }.getOrNull()
        val sourceRgba = sourceBitmap.toMat()
        return try {
            val renderLongestEdge = maxOf(sourceBitmap.width, sourceBitmap.height)
            filterPresets.associateWith { filterPreset ->
                if (filterPreset == PageFilterPreset.ORIGINAL) {
                    sourceRgba.toBitmap()
                } else {
                    runCatchingCancellable {
                        PageFilterEngine.render(
                            sourceRgba = sourceRgba,
                            filterPreset = resolvePreset(filterPreset, resolvedProfile),
                            profile = resolvedProfile,
                            intensity = 1.0,
                            renderLongestEdge = renderLongestEdge,
                        )
                    }.getOrElse { sourceRgba.toBitmap() }
                }
            }
        } finally {
            sourceRgba.release()
        }
    }

    internal fun ensureInitialized() = OpenCvRuntime.ensureLoaded()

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
