package `in`.c1ph3rj.scanly.core.ml.restore

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import org.tensorflow.lite.InterpreterApi
import org.tensorflow.lite.TensorFlowLite
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * On-device page restoration with three small LiteRT models (about 9 MB together), a mobile
 * replacement for DocRes. Developed and measured in the separate docres-mobile project, where the
 * same code is checked against its Python reference.
 *
 * - [MAP]: one pass predicts smooth correction maps on a 512 px copy; [applyMaps] applies them to the
 *   full-size page for the shadow-free, clean and black-and-white looks, so text is never redrawn.
 * - [WARP]: a 48 x 48 grid of where each point of the flat page lies in the photo ([flatten]).
 * - [SHARP]: deblurs 256 px tiles ([sharpen]).
 *
 * Not thread safe: [PageRestoration] serializes access to the one shared instance.
 */
class PageRestorer(
    private val context: Context,
    private val threads: Int = DEFAULT_THREADS,
) : Closeable {
    enum class Look { SHADOW_FREE, CLEAN, BLACK_AND_WHITE }

    private val models = HashMap<String, InterpreterApi>()

    /** Renders [look]. For several looks of one page, call [predictMaps] once and [renderLook] per look. */
    fun look(src: Bitmap, look: Look): Bitmap = renderLook(src, predictMaps(src), look)

    fun renderLook(src: Bitmap, maps: FloatArray, look: Look): Bitmap = when (look) {
        // Clean = the shadow-free page plus one levels stretch for the whole page.
        Look.CLEAN -> applyMaps(src, maps, Look.SHADOW_FREE).let { shadowFree ->
            gentleClean(shadowFree).also { shadowFree.recycle() }
        }
        else -> applyMaps(src, maps, look)
    }

    /** Correction maps for [renderLook]. */
    fun predictMaps(src: Bitmap): FloatArray =
        infer(MAP, toInput(src, MAP_IN, MAP_IN), MAP_CH * MAP_OUT * MAP_OUT)

    private fun applyMaps(src: Bitmap, maps: FloatArray, look: Look): Bitmap {
        val w = src.width
        val h = src.height
        val px = pixels(src)
        val n = MAP_OUT * MAP_OUT
        rows(h) { y ->
            val m = FloatArray(MAP_CH)
            val fy = ((y + .5f) * MAP_OUT / h - .5f).coerceIn(0f, MAP_OUT - 1f)
            val y0 = fy.toInt()
            val y1 = min(y0 + 1, MAP_OUT - 1)
            val wy = fy - y0
            for (x in 0 until w) {
                val fx = ((x + .5f) * MAP_OUT / w - .5f).coerceIn(0f, MAP_OUT - 1f)
                val x0 = fx.toInt()
                val x1 = min(x0 + 1, MAP_OUT - 1)
                val wx = fx - x0
                for (c in 0 until MAP_CH) {
                    val o = c * n
                    val a = maps[o + y0 * MAP_OUT + x0] * (1 - wx) + maps[o + y0 * MAP_OUT + x1] * wx
                    val b = maps[o + y1 * MAP_OUT + x0] * (1 - wx) + maps[o + y1 * MAP_OUT + x1] * wx
                    m[c] = a * (1 - wy) + b * wy
                }
                val p = px[y * w + x]
                val r = (p shr 16 and 255) / 255f
                val g = (p shr 8 and 255) / 255f
                val b = (p and 255) / 255f
                px[y * w + x] = when (look) {
                    Look.SHADOW_FREE -> argb(r * exp(m[0]), g * exp(m[1]), b * exp(m[2]))
                    Look.CLEAN -> {
                        val k = m[6] * .8f
                        argb((r - k) / max(m[3] - k, .04f), (g - k) / max(m[4] - k, .04f), (b - k) / max(m[5] - k, .04f))
                    }
                    Look.BLACK_AND_WHITE -> {
                        val white = m[3] * .299f + m[4] * .587f + m[5] * .114f
                        val v = 1f / (1f + exp(-((r * .299f + g * .587f + b * .114f) - m[7]) * 24f / (white + .1f)))
                        val s = (v - .5f) * 2.2f + .5f // steep but still smooth edges
                        argb(s, s, s)
                    }
                }
            }
        }
        return bitmap(px, w, h)
    }

    /**
     * Clean look: one levels stretch per channel for the whole page (paper to white at the 90th
     * percentile, ink to black at the 1st). Kept 6% more readable text than local levels.
     */
    internal fun gentleClean(shadowFree: Bitmap): Bitmap {
        val w = shadowFree.width
        val h = shadowFree.height
        val px = pixels(shadowFree)
        val n = px.size
        val lo = IntArray(3)
        val hi = IntArray(3)
        for ((k, shift) in intArrayOf(16, 8, 0).withIndex()) {
            val hist = IntArray(256)
            for (p in px) hist[p shr shift and 255]++
            fun pct(q: Double): Int {
                val target = (q * (n - 1)).toLong()
                var acc = 0L
                for (v in 0..255) {
                    acc += hist[v]
                    if (acc > target) return v
                }
                return 255
            }
            lo[k] = pct(.01)
            hi[k] = pct(.90)
        }
        val lut = Array(3) { k -> FloatArray(256) { v -> (v - lo[k]) / max(hi[k] - lo[k], 1).toFloat() } }
        rows(h) { y ->
            for (x in 0 until w) {
                val i = y * w + x
                val p = px[i]
                px[i] = argb(lut[0][p shr 16 and 255], lut[1][p shr 8 and 255], lut[2][p and 255])
            }
        }
        return bitmap(px, w, h)
    }

    /**
     * Where each point of the flat page lies in the photo: 48 x 48 (x, y) pairs in -1..1, averaged
     * over the photo and its three mirrored copies (each copy's grid mapped back), which cancels much
     * of the network's wobble.
     */
    fun predictGrid(src: Bitmap): FloatArray {
        val n = WARP_IN
        val a = FloatArray(n * n * 3)
        toInput(src, n, n).asFloatBuffer().get(a)
        val gg = GRID * GRID
        val out = FloatArray(2 * gg)
        for (fh in booleanArrayOf(false, true)) for (fv in booleanArrayOf(false, true)) {
            val f = FloatArray(a.size)
            for (y in 0 until n) {
                val sy = if (fv) n - 1 - y else y
                for (x in 0 until n) System.arraycopy(a, (sy * n + (if (fh) n - 1 - x else x)) * 3, f, (y * n + x) * 3, 3)
            }
            val input = ByteBuffer.allocateDirect(f.size * 4).order(ByteOrder.nativeOrder()).also { it.asFloatBuffer().put(f) }
            val g = infer(WARP, input, 2 * gg)
            for (c in 0..1) {
                val sign = if ((c == 0 && fh) || (c == 1 && fv)) -.25f else .25f
                for (i in 0 until GRID) {
                    val si = if (fv) GRID - 1 - i else i
                    for (j in 0 until GRID) out[c * gg + i * GRID + j] += sign * g[c * gg + si * GRID + (if (fh) GRID - 1 - j else j)]
                }
            }
        }
        return out
    }

    /** Flattens a curved or folded page. The output keeps the page's own proportions. */
    fun flatten(src: Bitmap, grid: FloatArray = predictGrid(src)): Bitmap {
        val sw = src.width
        val sh = src.height
        val px = pixels(src)
        fun gx(i: Int, j: Int) = (grid[i * GRID + j] * TRIM + 1) / 2 * (sw - 1)
        fun gy(i: Int, j: Int) = (grid[GRID * GRID + i * GRID + j] * TRIM + 1) / 2 * (sh - 1)
        // Page size measured along the middle of the page.
        var lw = 0f
        var lh = 0f
        val c = GRID / 2
        for (k in 1 until GRID) {
            lw += hypot(gx(c, k) - gx(c, k - 1), gy(c, k) - gy(c, k - 1))
            lh += hypot(gx(k, c) - gx(k - 1, c), gy(k, c) - gy(k - 1, c))
        }
        val k = (FLAT_TARGET_EDGE / max(lw, lh)).coerceIn(1f, 1.5f) // resampling at the same size would blur small text
        val w = (lw * k).roundToInt().coerceIn(16, sw * 3)
        val h = (lh * k).roundToInt().coerceIn(16, sh * 3)
        val out = IntArray(w * h)
        val wxs = Array(w) { cubic(it * (GRID - 1f) / (w - 1)) }
        rows(h) { y ->
            val cy = cubic(y * (GRID - 1f) / (h - 1))
            val cols = FloatArray(GRID * 2)
            for (j in 0 until GRID) for (t in cy.w.indices) {
                cols[j] += cy.w[t] * gx(cy.i[t], j)
                cols[GRID + j] += cy.w[t] * gy(cy.i[t], j)
            }
            for (x in 0 until w) {
                val cx = wxs[x]
                var u = 0f
                var v = 0f
                for (t in cx.w.indices) {
                    u += cx.w[t] * cols[cx.i[t]]
                    v += cx.w[t] * cols[GRID + cx.i[t]]
                }
                out[y * w + x] = bicubic(px, sw, sh, u, v)
            }
        }
        return bitmap(out, w, h)
    }

    /** See [PageSharpness.measure]. */
    fun sharpness(src: Bitmap): Float = PageSharpness.measure(src)

    fun isBlurry(src: Bitmap): Boolean = PageSharpness.isBlurry(src)

    /** Deblurs overlapping tiles. Pages longer than [maxEdge] are reduced first to bound the time. */
    fun sharpen(src: Bitmap, maxEdge: Int = SHARPEN_MAX_EDGE): Bitmap {
        val k = min(1f, maxEdge / max(src.width, src.height).toFloat())
        val s = if (k < 1f) src.scale((src.width * k).roundToInt(), (src.height * k).roundToInt()) else src
        val w = s.width
        val h = s.height
        val px = pixels(s)
        if (s !== src) s.recycle()
        val acc = FloatArray(w * h * 3)
        val wt = FloatArray(w * h)
        val step = TILE - OVERLAP
        val nx = ceil(max(0, w - TILE) / step.toFloat()).toInt() + 1
        val ny = ceil(max(0, h - TILE) / step.toFloat()).toInt() + 1
        val ramp = FloatArray(TILE) { min(1f, (min(it, TILE - 1 - it) + 1f) / OVERLAP) }
        val buf = ByteBuffer.allocateDirect(TILE * TILE * 12).order(ByteOrder.nativeOrder())
        val n = TILE * TILE
        for (ty in 0 until ny) for (tx in 0 until nx) {
            val x0 = min(tx * step, max(0, w - TILE))
            val y0 = min(ty * step, max(0, h - TILE))
            buf.clear()
            for (y in 0 until TILE) for (x in 0 until TILE) {
                val p = px[min(y0 + y, h - 1) * w + min(x0 + x, w - 1)]
                buf.putFloat((p shr 16 and 255) / 255f)
                buf.putFloat((p shr 8 and 255) / 255f)
                buf.putFloat((p and 255) / 255f)
            }
            buf.rewind()
            val o = infer(SHARP, buf, 3 * n)
            for (y in 0 until min(TILE, h - y0)) for (x in 0 until min(TILE, w - x0)) {
                val i = (y0 + y) * w + x0 + x
                val q = ramp[y] * ramp[x]
                for (c in 0..2) acc[i * 3 + c] += q * o[c * n + y * TILE + x]
                wt[i] += q
            }
        }
        rows(h) { y ->
            for (x in 0 until w) {
                val i = y * w + x
                px[i] = argb(acc[i * 3] / wt[i], acc[i * 3 + 1] / wt[i], acc[i * 3 + 2] / wt[i])
            }
        }
        return bitmap(px, w, h)
    }

    override fun close() {
        models.values.forEach { it.close() }
        models.clear()
    }

    private fun infer(name: String, input: ByteBuffer, size: Int): FloatArray {
        val m = models.getOrPut(name) {
            TensorFlowLite.init()
            val map = context.assets.openFd("$ASSET_DIR/$name").use { fd ->
                FileInputStream(fd.fileDescriptor).channel.use { channel ->
                    channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                }
            }
            InterpreterApi.create(map, InterpreterApi.Options().setNumThreads(threads)).also { it.allocateTensors() }
        }
        val out = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
        m.run(input, out)
        out.rewind()
        return FloatArray(size).also { out.asFloatBuffer().get(it) }
    }

    /** Area-averaged resize, the same as training used. Plain bilinear would alias thin text. */
    private fun toInput(src: Bitmap, w: Int, h: Int): ByteBuffer {
        val sw = src.width
        val sh = src.height
        val px = pixels(src)
        val res = FloatArray(w * h * 3)
        rows(h) { y ->
            val a = y * sh / h.toFloat()
            val b = (y + 1) * sh / h.toFloat()
            for (x in 0 until w) {
                val c = x * sw / w.toFloat()
                val d = (x + 1) * sw / w.toFloat()
                var r = 0f
                var g = 0f
                var bl = 0f
                var t = 0f
                for (yy in a.toInt()..min(sh - 1, ceil(b).toInt() - 1)) {
                    val wy = min(b, yy + 1f) - max(a, yy.toFloat())
                    for (xx in c.toInt()..min(sw - 1, ceil(d).toInt() - 1)) {
                        val q = wy * (min(d, xx + 1f) - max(c, xx.toFloat()))
                        val p = px[yy * sw + xx]
                        r += q * (p shr 16 and 255)
                        g += q * (p shr 8 and 255)
                        bl += q * (p and 255)
                        t += q
                    }
                }
                val i = (y * w + x) * 3
                res[i] = r / t / 255f
                res[i + 1] = g / t / 255f
                res[i + 2] = bl / t / 255f
            }
        }
        return ByteBuffer.allocateDirect(res.size * 4).order(ByteOrder.nativeOrder()).also { it.asFloatBuffer().put(res) }
    }

    private class Cubic(val i: IntArray, val w: FloatArray)

    /**
     * Catmull-Rom weights for the page grid, with the grid extended linearly past its edges, so a
     * straight, evenly spaced grid stays exactly straight (a clamped a = -0.75 kernel moved pixels by
     * up to 1.3 px and cost 14-20% of readable text).
     */
    private fun cubic(p: Float): Cubic {
        val f = floor(p).toInt().coerceIn(0, GRID - 2)
        val t = p - f
        val w = floatArrayOf(
            ((-t + 2) * t - 1) * t / 2,
            ((3 * t - 5) * t * t + 2) / 2,
            ((-3 * t + 4) * t + 1) * t / 2,
            (t - 1) * t * t / 2,
        )
        val ii = ArrayList<Int>(6)
        val ww = ArrayList<Float>(6)
        for (k in 0..3) {
            val m = f - 1 + k
            when {
                m < 0 -> {
                    ii += 0; ww += 2 * w[k]
                    ii += 1; ww += -w[k]
                }
                m > GRID - 1 -> {
                    ii += GRID - 1; ww += 2 * w[k]
                    ii += GRID - 2; ww += -w[k]
                }
                else -> {
                    ii += m; ww += w[k]
                }
            }
        }
        return Cubic(ii.toIntArray(), ww.toFloatArray())
    }

    private fun weight(d: Float): Float {
        val a = -.75f
        return if (d <= 1) ((a + 2) * d - (a + 3)) * d * d + 1 else ((a * d - 5 * a) * d + 8 * a) * d - 4 * a
    }

    private fun bicubic(px: IntArray, w: Int, h: Int, u: Float, v: Float): Int {
        val x = u.coerceIn(0f, w - 1f)
        val y = v.coerceIn(0f, h - 1f)
        val x0 = x.toInt()
        val y0 = y.toInt()
        val a = x - x0
        val b = y - y0
        var r = 0f
        var g = 0f
        var bl = 0f
        for (j in -1..2) {
            val wy = weight(abs(j - b))
            val row = (y0 + j).coerceIn(0, h - 1) * w
            for (i in -1..2) {
                val q = wy * weight(abs(i - a))
                val p = px[row + (x0 + i).coerceIn(0, w - 1)]
                r += q * (p shr 16 and 255)
                g += q * (p shr 8 and 255)
                bl += q * (p and 255)
            }
        }
        return argb(r / 255f, g / 255f, bl / 255f)
    }

    private fun argb(r: Float, g: Float, b: Float): Int {
        fun q(v: Float) = (v.coerceIn(0f, 1f) * 255f + .5f).toInt()
        return (255 shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b)
    }

    private fun pixels(b: Bitmap): IntArray =
        IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }

    private fun bitmap(px: IntArray, w: Int, h: Int): Bitmap = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)

    private inline fun rows(h: Int, crossinline f: (Int) -> Unit) = IntStream.range(0, h).parallel().forEach { f(it) }

    companion object {
        const val ASSET_DIR = "models/restore"
        const val MAP = "doc_map.tflite"
        const val WARP = "doc_warp.tflite"
        const val SHARP = "doc_sharp.tflite"
        val MODEL_FILES = listOf(MAP, WARP, SHARP)

        private const val DEFAULT_THREADS = 4
        private const val MAP_IN = 512
        private const val MAP_OUT = 256
        private const val MAP_CH = 8
        private const val WARP_IN = 384
        private const val GRID = 48
        private const val FLAT_TARGET_EDGE = 2_000f

        /** Pulls the predicted page edge in by 0.75% per side, so no sliver of table shows. */
        private const val TRIM = .985f

        const val SHARPEN_MAX_EDGE = 2_400
        private const val TILE = 256
        private const val OVERLAP = 32
    }
}

/**
 * How much fine detail a page has, without the models: Sharpen only helps below
 * [SHARP_ENOUGH] and costs readable text on sharp pages. Stateless, so editor previews can
 * measure it while a page is being restored elsewhere.
 */
object PageSharpness {
    /** Below this a page counts as blurry (chosen on 90 real photos). */
    const val SHARP_ENOUGH = 72f

    fun isBlurry(src: Bitmap): Boolean = measure(src) < SHARP_ENOUGH

    /** The 99th percentile of the absolute Laplacian on a gray copy at most 1000 px long. */
    fun measure(src: Bitmap): Float {
        val k = min(1f, 1000f / max(src.width, src.height))
        val w = if (k < 1f) (src.width * k).roundToInt() else src.width
        val h = if (k < 1f) (src.height * k).roundToInt() else src.height
        val g = grayArea(src, w, h)
        val hist = IntArray(4096)
        var n = 0
        for (y in 0 until h) for (x in 0 until w) {
            val c = g[y * w + x]
            val l = g[y * w + max(x - 1, 0)] + g[y * w + min(x + 1, w - 1)] +
                g[max(y - 1, 0) * w + x] + g[min(y + 1, h - 1) * w + x] - 4 * c
            hist[(abs(l) * 4).toInt().coerceAtMost(4095)]++
            n++
        }
        var acc = 0
        val target = (n * .99).toInt()
        for (v in 0 until 4096) {
            acc += hist[v]
            if (acc > target) return v / 4f
        }
        return 1024f
    }

    /** Gray copy resized by area averaging (like OpenCV INTER_AREA), matching the reference measurement. */
    private fun grayArea(src: Bitmap, w: Int, h: Int): FloatArray {
        val sw = src.width
        val sh = src.height
        val px = IntArray(sw * sh).also { src.getPixels(it, 0, sw, 0, 0, sw, sh) }
        val gray = FloatArray(sw * sh) { i ->
            val p = px[i]
            (p shr 16 and 255) * .299f + (p shr 8 and 255) * .587f + (p and 255) * .114f
        }
        if (w == sw && h == sh) return gray
        val out = FloatArray(w * h)
        IntStream.range(0, h).parallel().forEach { y ->
            val a = y * sh / h.toFloat()
            val b = (y + 1) * sh / h.toFloat()
            for (x in 0 until w) {
                val c = x * sw / w.toFloat()
                val d = (x + 1) * sw / w.toFloat()
                var s = 0f
                var t = 0f
                for (yy in a.toInt()..min(sh - 1, ceil(b).toInt() - 1)) {
                    val wy = min(b, yy + 1f) - max(a, yy.toFloat())
                    for (xx in c.toInt()..min(sw - 1, ceil(d).toInt() - 1)) {
                        val q = wy * (min(d, xx + 1f) - max(c, xx.toFloat()))
                        s += q * gray[yy * sw + xx]
                        t += q
                    }
                }
                out[y * w + x] = s / t
            }
        }
        return out
    }
}
