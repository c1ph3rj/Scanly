package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.processing.filter.PageBackgroundModel
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Levels tilted lines of text on an already cropped page. The page grows just enough to keep its
 * corners, and the new wedges are filled with the page's own paper, shading included.
 */
object PageStraightener {
    private const val PAPER_STROKE_FRACTION = 0.04

    /** The levelled page, or null when it is level already or has no clear printed text. */
    fun straighten(source: Bitmap): Bitmap? {
        OpenCvRuntime.ensureLoaded()
        val rgba = Mat()
        val gray = Mat()
        try {
            Utils.bitmapToMat(source, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            val angle = PageSkew.confidentAngle(gray) ?: return null
            return rotate(rgba, angle)
        } finally {
            rgba.release()
            gray.release()
        }
    }

    private fun rotate(rgba: Mat, angle: Double): Bitmap {
        val width = rgba.cols()
        val height = rgba.rows()
        val radians = Math.toRadians(abs(angle))
        val outWidth = ceil(width * cos(radians) + height * sin(radians)).toInt()
        val outHeight = ceil(height * cos(radians) + width * sin(radians)).toInt()
        val outSize = Size(outWidth.toDouble(), outHeight.toDouble())

        val rgb = Mat()
        val turned = Mat()
        val inside = Mat()
        val outside = Mat()
        val paper = Mat()
        val page = Mat()
        try {
            Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
            val matrix = rotation(width, height, outWidth, outHeight, angle)
            Imgproc.warpAffine(
                rgb, turned, matrix, outSize, Imgproc.INTER_CUBIC, Core.BORDER_CONSTANT, Scalar(255.0, 255.0, 255.0),
            )
            page.create(height, width, CvType.CV_8UC1)
            page.setTo(Scalar(255.0))
            Imgproc.warpAffine(page, inside, matrix, outSize, Imgproc.INTER_LINEAR, Core.BORDER_CONSTANT, Scalar(0.0))
            matrix.release()
            // A thin overlap hides the blended pixels along the turned edge.
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
            Core.compare(inside, Scalar(255.0), outside, Core.CMP_LT)
            Imgproc.dilate(outside, outside, kernel)
            kernel.release()

            turnedPaper(rgb, outWidth, outHeight, angle, paper)
            paper.copyTo(turned, outside)

            Imgproc.cvtColor(turned, rgba, Imgproc.COLOR_RGB2RGBA)
            return Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888).also { Utils.matToBitmap(rgba, it) }
        } finally {
            listOf(rgb, turned, inside, outside, paper, page).forEach(Mat::release)
        }
    }

    /** The page's paper without its ink, turned the same way and continued past its edges. */
    private fun turnedPaper(rgb: Mat, outWidth: Int, outHeight: Int, angle: Double, output: Mat) {
        val model = PageBackgroundModel.estimate(rgb, PAPER_STROKE_FRACTION)
        val small = Mat()
        val turned = Mat()
        try {
            Core.merge(listOf(model.channel(0), model.channel(1), model.channel(2)), small)
            val scale = small.cols().toDouble() / rgb.cols()
            val w = max(1, ceil(outWidth * scale).toInt())
            val h = max(1, ceil(outHeight * scale).toInt())
            val matrix = rotation(small.cols(), small.rows(), w, h, angle)
            Imgproc.warpAffine(
                small, turned, matrix, Size(w.toDouble(), h.toDouble()), Imgproc.INTER_LINEAR, Core.BORDER_REPLICATE,
            )
            matrix.release()
            turned.convertTo(turned, CvType.CV_8U)
            Imgproc.resize(
                turned, output, Size(outWidth.toDouble(), outHeight.toDouble()), 0.0, 0.0, Imgproc.INTER_LINEAR,
            )
        } finally {
            small.release()
            turned.release()
            model.release()
        }
    }

    private fun rotation(width: Int, height: Int, outWidth: Int, outHeight: Int, angle: Double): Mat {
        val matrix = Geometry.getRotationMatrix2D(Point(width / 2.0, height / 2.0), angle, 1.0)
        matrix.put(0, 2, matrix.get(0, 2)[0] + (outWidth - width) / 2.0)
        matrix.put(1, 2, matrix.get(1, 2)[0] + (outHeight - height) / 2.0)
        return matrix
    }
}
