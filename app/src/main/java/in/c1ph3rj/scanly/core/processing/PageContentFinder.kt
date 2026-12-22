package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import `in`.c1ph3rj.scanly.core.common.runCatchingCancellable
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/** A box in fractions of the page's width and height, origin at the top left. */
data class PageBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * @property ink everything printed or written on the page.
 * @property body the main text block: [ink] without a detached page number, header or footer.
 * @property paperColor ARGB color of the paper around the text.
 */
data class PageContent(val ink: PageBox, val body: PageBox, val paperColor: Int)

/** Finds where a saved page's content sits, to line up margins across pages. */
object PageContentFinder {
    private const val EDGE = 600
    private const val INK_CONTRAST = 0.80

    /** Marks this close to an edge are crop leftovers, not content. */
    private const val EDGE_BAND = 0.012
    private const val MIN_MARK_AREA = 6

    /** Marks cut by the page edge beyond this share mean a photo or full-bleed page: nothing to line up. */
    private const val MAX_EDGE_SHARE = 0.04

    /** Text covers far less of a page than this; more ink, or paper this dark or colorful, means a picture. */
    private const val MAX_INK_SHARE = 0.25
    private const val MIN_PAPER_LUMINANCE = 90
    private const val MAX_PAPER_SATURATION = 0.35

    /** A gap this tall (of the page height) separates a page number, header or footer from the body. */
    private const val DETACHED_GAP = 0.03
    private const val DETACHED_MAX_HEIGHT = 0.035

    private class Entry(val content: PageContent?)

    private val cache = LruCache<String, Entry>(256)

    /** Null when the page is blank, a photo or unreadable: it then keeps its place. Cached per saved image. */
    fun find(path: String): PageContent? {
        val file = File(path)
        val key = "$path:${file.lastModified()}:${file.length()}"
        cache.get(key)?.let { return it.content }
        val content = runCatchingCancellable { decode(path)?.let { page -> find(page).also { page.recycle() } } }
            .getOrNull()
        cache.put(key, Entry(content))
        return content
    }

    fun find(page: Bitmap): PageContent? {
        OpenCvRuntime.ensureLoaded()
        val mats = ArrayList<Mat>()
        fun mat() = Mat().also(mats::add)
        try {
            val rgba = mat()
            val gray = mat()
            Utils.bitmapToMat(page, rgba)
            val scale = minOf(1.0, EDGE.toDouble() / max(page.width, page.height))
            Imgproc.resize(rgba, rgba, Size(), scale, scale, Imgproc.INTER_AREA)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            val width = gray.cols()
            val height = gray.rows()

            val background = mat()
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(25.0, 25.0)).also(mats::add)
            Imgproc.morphologyEx(gray, background, Imgproc.MORPH_CLOSE, kernel)
            background.convertTo(background, CvType.CV_8U, INK_CONTRAST)
            val ink = mat()
            Core.compare(gray, background, ink, Core.CMP_LT)

            val labels = mat()
            val stats = mat()
            val centroids = mat()
            val count = Imgproc.connectedComponentsWithStats(ink, labels, stats, centroids, 8, CvType.CV_32S)
            val bandX = max(1, (width * EDGE_BAND).roundToInt())
            val bandY = max(1, (height * EDGE_BAND).roundToInt())
            val rowInk = IntArray(height)
            val marks = ArrayList<IntArray>()
            var atEdge = 0L
            val stat = IntArray(5)
            for (label in 1 until count) {
                stats.get(label, 0, stat)
                val (x, y, w, h, area) = stat
                if (x < bandX || y < bandY || x + w > width - bandX || y + h > height - bandY) {
                    atEdge += area
                    continue
                }
                if (area < MIN_MARK_AREA) continue
                marks += intArrayOf(x, y, x + w, y + h)
                for (row in y until y + h) rowInk[row]++
            }
            if (marks.isEmpty() || atEdge > MAX_EDGE_SHARE * width * height) return null
            if (Core.countNonZero(ink) > MAX_INK_SHARE * width * height) return null

            val bodyRows = bodyRows(rowInk)
            val body = marks.filter { it[1] >= bodyRows.first && it[3] - 1 <= bodyRows.last }.ifEmpty { marks }

            // Median color of everything that is not ink.
            Core.bitwise_not(ink, ink)
            val (red, green, blue) = List(3) { channel -> medianOf(rgba, channel, ink, mats) }
            val brightest = maxOf(red, green, blue)
            val saturation = (brightest - minOf(red, green, blue)) / brightest.coerceAtLeast(1).toDouble()
            if ((red * 3 + green * 6 + blue) / 10 < MIN_PAPER_LUMINANCE || saturation > MAX_PAPER_SATURATION) return null
            val paper = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
            return PageContent(marks.box(width, height), body.box(width, height), paper)
        } finally {
            mats.forEach(Mat::release)
        }
    }

    /** Rows of the main block, after dropping one short detached line at the top and at the bottom. */
    private fun bodyRows(rowInk: IntArray): IntRange {
        val gap = (rowInk.size * DETACHED_GAP).roundToInt()
        val groups = ArrayList<IntRange>()
        var start = -1
        var last = -1
        for (row in rowInk.indices) {
            if (rowInk[row] == 0) continue
            if (start < 0) start = row
            else if (row - last > gap) {
                groups += start..last
                start = row
            }
            last = row
        }
        groups += start..last
        val maxHeight = rowInk.size * DETACHED_MAX_HEIGHT
        fun IntRange.isShort() = last - first + 1 <= maxHeight
        if (groups.size > 1 && groups.last().isShort()) groups.removeAt(groups.lastIndex)
        if (groups.size > 1 && groups.first().isShort()) groups.removeAt(0)
        return groups.first().first..groups.last().last
    }

    private fun List<IntArray>.box(width: Int, height: Int) = PageBox(
        left = minOf { it[0] } / width.toFloat(),
        top = minOf { it[1] } / height.toFloat(),
        right = maxOf { it[2] } / width.toFloat(),
        bottom = maxOf { it[3] } / height.toFloat(),
    )

    private fun medianOf(rgba: Mat, channel: Int, mask: Mat, mats: MutableList<Mat>): Int {
        val plane = Mat().also(mats::add)
        Core.extractChannel(rgba, plane, channel)
        val bytes = ByteArray(plane.total().toInt())
        plane.get(0, 0, bytes)
        val paper = ByteArray(bytes.size).also { mask.get(0, 0, it) }
        val histogram = IntArray(256)
        var total = 0
        for (i in bytes.indices) if (paper[i].toInt() != 0) {
            histogram[bytes[i].toInt() and 0xFF]++
            total++
        }
        var seen = 0
        for (value in histogram.indices) {
            seen += histogram[value]
            if (seen * 2 >= total) return value
        }
        return 255
    }

    private fun decode(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= EDGE) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
