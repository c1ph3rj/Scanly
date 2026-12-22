package `in`.c1ph3rj.scanly.core.ml.restore

import android.graphics.Bitmap
import java.util.stream.IntStream
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Draws the AI looks from the maps [PageRestorer.predictMaps] made. Pure pixel work, millions of
 * them per page, so everything that is the same for a row or a column is worked out once. It needs
 * no model, so it can run while the models are busy with another page.
 */
internal object RestorationLooks {
    private const val SIZE = PageRestorer.MAP_OUT

    fun draw(src: Bitmap, maps: FloatArray, look: PageRestorer.Look): Bitmap {
        val w = src.width
        val h = src.height
        val px = src.pixels()
        when (look) {
            PageRestorer.Look.SHADOW_FREE -> removeShadows(px, w, h, maps)
            // Clean = the shadow-free page plus one levels stretch for the whole page.
            PageRestorer.Look.CLEAN -> {
                removeShadows(px, w, h, maps)
                stretchLevels(px, w, h)
            }
            PageRestorer.Look.BLACK_AND_WHITE -> blackAndWhite(px, w, h, maps)
        }
        return bitmapOf(px, w, h)
    }

    /** Maps 0-2: how much brighter each colour gets, as a logarithm. */
    private fun removeShadows(px: IntArray, w: Int, h: Int, maps: FloatArray) {
        val columns = MapPositions(w)
        rows(h) { y ->
            val red = mapRow(maps, 0, y, h)
            val green = mapRow(maps, 1, y, h)
            val blue = mapRow(maps, 2, y, h)
            val start = y * w
            for (x in 0 until w) {
                val i = columns.first[x]
                val j = columns.second[x]
                val t = columns.share[x]
                val s = 1 - t
                val p = px[start + x]
                px[start + x] = argb(
                    (p shr 16 and 255) / 255f * FastExp.of(red[i] * s + red[j] * t),
                    (p shr 8 and 255) / 255f * FastExp.of(green[i] * s + green[j] * t),
                    (p and 255) / 255f * FastExp.of(blue[i] * s + blue[j] * t),
                )
            }
        }
    }

    /** Maps 3-5 are the paper's colour and map 7 the brightness that separates ink from paper. */
    private fun blackAndWhite(px: IntArray, w: Int, h: Int, maps: FloatArray) {
        val columns = MapPositions(w)
        rows(h) { y ->
            val paper = mapRow(maps, 3, y, h)
            val green = mapRow(maps, 4, y, h)
            val blue = mapRow(maps, 5, y, h)
            for (k in paper.indices) paper[k] = paper[k] * .299f + green[k] * .587f + blue[k] * .114f
            val threshold = mapRow(maps, 7, y, h)
            val start = y * w
            for (x in 0 until w) {
                val i = columns.first[x]
                val j = columns.second[x]
                val t = columns.share[x]
                val s = 1 - t
                val p = px[start + x]
                val gray = (p shr 16 and 255) / 255f * .299f + (p shr 8 and 255) / 255f * .587f + (p and 255) / 255f * .114f
                val white = paper[i] * s + paper[j] * t
                val v = 1f / (1f + FastExp.of(-(gray - (threshold[i] * s + threshold[j] * t)) * 24f / (white + .1f)))
                val ink = (v - .5f) * 2.2f + .5f // steep but still smooth edges
                px[start + x] = argb(ink, ink, ink)
            }
        }
    }

    /**
     * One levels stretch per channel for the whole page (paper to white at the 90th percentile, ink
     * to black at the 1st). Kept 6% more readable text than local levels.
     */
    fun stretchLevels(px: IntArray, w: Int, h: Int) {
        val red = IntArray(256)
        val green = IntArray(256)
        val blue = IntArray(256)
        for (p in px) {
            red[p shr 16 and 255]++
            green[p shr 8 and 255]++
            blue[p and 255]++
        }
        val r = levels(red, px.size, 16)
        val g = levels(green, px.size, 8)
        val b = levels(blue, px.size, 0)
        rows(h) { y ->
            for (i in y * w until (y + 1) * w) {
                val p = px[i]
                px[i] = (255 shl 24) or r[p shr 16 and 255] or g[p shr 8 and 255] or b[p and 255]
            }
        }
    }

    /** The new value of every old one, already in its place in the pixel. */
    private fun levels(histogram: IntArray, count: Int, shift: Int): IntArray {
        fun percentile(q: Double): Int {
            val target = (q * (count - 1)).toLong()
            var sum = 0L
            for (v in 0..255) {
                sum += histogram[v]
                if (sum > target) return v
            }
            return 255
        }
        val low = percentile(.01)
        val range = max(percentile(.90) - low, 1).toFloat()
        return IntArray(256) { channel((it - low) / range) shl shift }
    }

    /** Between which two map columns each pixel lies, and how close to the second one. */
    private class MapPositions(width: Int) {
        val first = IntArray(width)
        val second = IntArray(width)
        val share = FloatArray(width)

        init {
            for (x in 0 until width) {
                val at = positionInMap(x, width)
                first[x] = at.toInt()
                second[x] = min(first[x] + 1, SIZE - 1)
                share[x] = at - first[x]
            }
        }
    }

    private fun positionInMap(pixel: Int, size: Int): Float = ((pixel + .5f) * SIZE / size - .5f).coerceIn(0f, SIZE - 1f)

    /** Map [channel] blended for pixel row [y]. */
    private fun mapRow(maps: FloatArray, channel: Int, y: Int, height: Int): FloatArray {
        val at = positionInMap(y, height)
        val y0 = at.toInt()
        val share = at - y0
        val above = (channel * SIZE + y0) * SIZE
        val below = (channel * SIZE + min(y0 + 1, SIZE - 1)) * SIZE
        return FloatArray(SIZE) { maps[above + it] * (1 - share) + maps[below + it] * share }
    }
}

/**
 * e to the power x from a table, a few millionths off: far less than one step of a colour. The real
 * one took most of the time an AI look needs.
 */
internal object FastExp {
    private const val RANGE = 16f
    private const val STEPS = 512
    private val table = FloatArray(2 * RANGE.toInt() * STEPS + 2) { exp(it / STEPS.toDouble() - RANGE).toFloat() }

    fun of(x: Float): Float {
        if (!(x > -RANGE && x < RANGE)) return exp(x)
        val at = (x + RANGE) * STEPS
        val i = at.toInt()
        val low = table[i]
        return low + (table[i + 1] - low) * (at - i)
    }
}

/** Which source pixels each output pixel covers along one side, and by how much (area averaging). */
internal class AreaWeights(source: Int, output: Int) {
    val start = IntArray(output)
    val end = IntArray(output)
    val total = FloatArray(output)
    /** Weights of output pixel i begin at i * [stride]. */
    val stride = source / output + 2
    val weight = FloatArray(output * stride)

    init {
        for (i in 0 until output) {
            val from = i * source / output.toFloat()
            val to = (i + 1) * source / output.toFloat()
            start[i] = from.toInt()
            end[i] = min(source - 1, ceil(to).toInt() - 1)
            for (s in start[i]..end[i]) {
                val share = min(to, s + 1f) - max(from, s.toFloat())
                weight[i * stride + s - start[i]] = share
                total[i] += share
            }
        }
    }
}

internal fun channel(v: Float): Int = (v.coerceIn(0f, 1f) * 255f + .5f).toInt()

internal fun argb(r: Float, g: Float, b: Float): Int =
    (255 shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)

internal fun Bitmap.pixels(): IntArray = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

internal fun bitmapOf(px: IntArray, w: Int, h: Int): Bitmap = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)

/** Runs [row] for every row on all cores. */
internal inline fun rows(h: Int, crossinline row: (Int) -> Unit) = IntStream.range(0, h).parallel().forEach { row(it) }
