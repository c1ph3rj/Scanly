package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.processing.filter.PageBackgroundModel
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Fades print from the back of a thin page. Show-through is faint, colourless and scattered, so a
 * pixel becomes paper only when it is all of these:
 * - much lighter than real ink, and not right beside real ink (the soft edges of letters);
 * - the paper's own colour (highlighter and coloured print stay);
 * - outside solid areas (photos and shaded table cells stay).
 *
 * Very faint pencil looks the same as show-through, so this is the user's choice for each page.
 */
object ShowThroughRemover {
    private const val PAPER_STROKE_FRACTION = 0.04

    /** Brightness relative to the paper: below is ink, and marks from [FAINT_FROM] up can be removed. */
    private const val INK_BELOW = 0.62
    private const val FAINT_FROM = 0.66
    private const val FAINT_FULL = 0.74
    private const val MAX_COLOUR = 0.12

    /** How far the soft edge of a letter reaches, as a share of the page's long side. */
    private const val INK_EDGE = 0.0012

    /** A change of paper brightness this sharp is the edge of a tint, not uneven light. */
    private const val TINT_STEP = 0.05
    private const val TINT_WINDOW = 9.0

    /** Marks at least this wide in every direction, on a page scaled to [SOLID_EDGE], are not letters. */
    private const val SOLID_EDGE = 720.0
    private const val SOLID_WIDTH = 13.0
    private const val SOLID_COVERAGE = 0.9
    private const val MARK_BELOW = 0.95

    fun remove(source: Bitmap): Bitmap {
        OpenCvRuntime.ensureLoaded()
        val mats = ArrayList<Mat>()
        fun mat() = Mat().also(mats::add)
        var model: PageBackgroundModel? = null
        try {
            val rgba = mat()
            val rgb = mat()
            Utils.bitmapToMat(source, rgba)
            Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
            val size = rgb.size()
            val edge = max(rgb.cols(), rgb.rows())
            val softness = max(0.6, edge / 2800.0)
            val paperModel = PageBackgroundModel.estimate(rgb, PAPER_STROKE_FRACTION).also { model = it }

            // Brightness relative to the paper around it: 1 = paper, 0 = black.
            val gray = mat()
            val paperGray = mat()
            val relative = mat()
            Imgproc.cvtColor(rgb, gray, Imgproc.COLOR_RGB2GRAY)
            gray.convertTo(gray, CvType.CV_32F)
            val smallGray = paperModel.grayBackground().also(mats::add)
            val level = awayFromTintEdges(smallGray, size).also(mats::add)
            Imgproc.resize(smallGray, paperGray, size, 0.0, 0.0, Imgproc.INTER_LINEAR)
            Core.max(paperGray, Scalar.all(1.0), paperGray)
            Core.divide(gray, paperGray, relative)
            gray.release()
            paperGray.release()
            Imgproc.GaussianBlur(relative, relative, Size(0.0, 0.0), softness)

            // 1 away from ink, 0 on it and right beside it.
            val away = mat()
            Imgproc.threshold(relative, away, INK_BELOW, 1.0, Imgproc.THRESH_BINARY_INV)
            val reach = 2 * max(2, (edge * INK_EDGE).roundToInt()) + 1
            val kernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_ELLIPSE, Size(reach.toDouble(), reach.toDouble()),
            ).also(mats::add)
            Imgproc.dilate(away, away, kernel)
            Imgproc.GaussianBlur(away, away, Size(0.0, 0.0), softness)
            away.convertTo(away, -1, -1.0, 1.0)

            // Largest difference from the paper's colour in any channel.
            // One channel at a time: full-size float images add up on phones.
            val channel = mat()
            val paper = mat()
            val colour = mat()
            val work = mat()
            fun loadChannel(index: Int) {
                Core.extractChannel(rgb, channel, index)
                channel.convertTo(channel, CvType.CV_32F)
                Imgproc.resize(paperModel.channel(index), paper, size, 0.0, 0.0, Imgproc.INTER_LINEAR)
                Core.max(paper, Scalar.all(1.0), paper)
            }
            for (i in 0..2) {
                loadChannel(i)
                Core.divide(channel, paper, work)
                Core.absdiff(work, relative, work)
                if (i == 0) work.copyTo(colour) else Core.max(colour, work, colour)
            }

            val weight = outsideSolidAreas(relative, size)
            mats += weight
            Core.multiply(weight, away, weight)
            Core.multiply(weight, level, weight)
            ramp(relative, FAINT_FROM, FAINT_FULL, work)
            Core.multiply(weight, work, weight)
            ramp(colour, MAX_COLOUR, MAX_COLOUR - 0.05, work)
            Core.multiply(weight, work, weight)

            // out = page + weight * (paper - page)
            for (i in 0..2) {
                loadChannel(i)
                Core.subtract(paper, channel, work)
                Core.max(work, Scalar.all(0.0), work)
                Core.multiply(work, weight, work)
                Core.add(channel, work, channel)
                channel.convertTo(channel, CvType.CV_8U)
                Core.insertChannel(channel, rgb, i)
            }
            Imgproc.cvtColor(rgb, rgba, Imgproc.COLOR_RGB2RGBA)
            return Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
                .also { Utils.matToBitmap(rgba, it) }
        } finally {
            mats.forEach(Mat::release)
            model?.release()
        }
    }

    /**
     * 0 on solid areas (photos, shaded cells, color blocks), 1 elsewhere. Letters are thin, so an
     * opening with a disc wider than their strokes leaves only the solid areas, edges included.
     */
    private fun outsideSolidAreas(relative: Mat, size: Size): Mat {
        val scale = minOf(1.0, SOLID_EDGE / max(relative.cols(), relative.rows()))
        val marks = Mat()
        val small = Mat()
        val kernel = disc(SOLID_WIDTH)
        val margin = disc(3.0)
        val full = Mat()
        try {
            // Mark first, then shrink: the paper between letters has to stay visible as gaps.
            Imgproc.threshold(relative, marks, MARK_BELOW, 1.0, Imgproc.THRESH_BINARY_INV)
            Imgproc.resize(marks, small, Size(), scale, scale, Imgproc.INTER_AREA)
            marks.release()
            Imgproc.threshold(small, small, SOLID_COVERAGE, 1.0, Imgproc.THRESH_BINARY)
            Imgproc.morphologyEx(small, small, Imgproc.MORPH_OPEN, kernel)
            Imgproc.dilate(small, small, margin)
            small.convertTo(small, -1, -1.0, 1.0)
            Imgproc.resize(small, full, size, 0.0, 0.0, Imgproc.INTER_LINEAR)
            return full
        } finally {
            listOf(marks, small, kernel, margin).forEach(Mat::release)
        }
    }

    /**
     * 0 along the edges of large tints, 1 elsewhere. A tint is wide enough to count as paper itself,
     * so without this its rim would look like a faint mark and be washed out.
     */
    private fun awayFromTintEdges(paper: Mat, size: Size): Mat {
        val high = Mat()
        val low = Mat()
        val window = disc(TINT_WINDOW)
        val full = Mat()
        try {
            Imgproc.dilate(paper, high, window)
            Imgproc.erode(paper, low, window)
            Core.scaleAdd(low, -1.0, high, low)
            Core.max(high, Scalar.all(1.0), high)
            Core.divide(low, high, low)
            Imgproc.threshold(low, low, TINT_STEP, 1.0, Imgproc.THRESH_BINARY_INV)
            Imgproc.resize(low, full, size, 0.0, 0.0, Imgproc.INTER_LINEAR)
            return full
        } finally {
            listOf(high, low, window).forEach(Mat::release)
        }
    }

    private fun disc(width: Double) = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(width, width))

    /** 0 at [zero], 1 at [one] and linear between; [one] may be the smaller value. */
    private fun ramp(input: Mat, zero: Double, one: Double, output: Mat) {
        input.convertTo(output, -1, 1.0 / (one - zero), -zero / (one - zero))
        Core.min(output, Scalar.all(1.0), output)
        Core.max(output, Scalar.all(0.0), output)
    }
}
