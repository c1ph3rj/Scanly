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
import kotlin.math.abs
import kotlin.math.ceil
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
 * - [MAP]: one pass predicts smooth correction maps on a 512 px copy; [RestorationLooks] applies them to the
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

    fun renderLook(src: Bitmap, maps: FloatArray, look: Look): Bitmap = RestorationLooks.draw(src, maps, look)

    /** Correction maps for [renderLook]. */
    fun predictMaps(src: Bitmap): FloatArray =
        infer(MAP, toInput(src, MAP_IN, MAP_IN), MAP_CH * MAP_OUT * MAP_OUT)

    /** The Clean look's last step on its own: see [RestorationLooks.stretchLevels]. */
    internal fun gentleClean(shadowFree: Bitmap): Bitmap {
        val px = shadowFree.pixels()
        RestorationLooks.stretchLevels(px, shadowFree.width, shadowFree.height)
        return bitmapOf(px, shadowFree.width, shadowFree.height)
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
        val px = src.pixels()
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
        // The grid in photo pixels, with one extra point past each edge.
        val gridX = extended(::gx)
        val gridY = extended(::gy)
        val columns = GridPositions(w)
        val lines = GridPositions(h)
        rows(h) { y ->
            val top = lines.first[y] * GRID_EXT
            val rowX = FloatArray(GRID_EXT)
            val rowY = FloatArray(GRID_EXT)
            for (j in 0 until GRID_EXT) for (t in 0..3) {
                val share = lines.weight[y * 4 + t]
                rowX[j] += share * gridX[top + t * GRID_EXT + j]
                rowY[j] += share * gridY[top + t * GRID_EXT + j]
            }
            val start = y * w
            for (x in 0 until w) {
                val j = columns.first[x]
                val k0 = columns.weight[x * 4]
                val k1 = columns.weight[x * 4 + 1]
                val k2 = columns.weight[x * 4 + 2]
                val k3 = columns.weight[x * 4 + 3]
                out[start + x] = bicubic(
                    px, sw, sh,
                    k0 * rowX[j] + k1 * rowX[j + 1] + k2 * rowX[j + 2] + k3 * rowX[j + 3],
                    k0 * rowY[j] + k1 * rowY[j + 1] + k2 * rowY[j + 2] + k3 * rowY[j + 3],
                )
            }
        }
        return bitmapOf(out, w, h)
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
        val px = s.pixels()
        if (s !== src) s.recycle()
        val acc = FloatArray(w * h * 3)
        val wt = FloatArray(w * h)
        val step = TILE - OVERLAP
        val nx = ceil(max(0, w - TILE) / step.toFloat()).toInt() + 1
        val ny = ceil(max(0, h - TILE) / step.toFloat()).toInt() + 1
        val ramp = FloatArray(TILE) { min(1f, (min(it, TILE - 1 - it) + 1f) / OVERLAP) }
        val buf = ByteBuffer.allocateDirect(TILE * TILE * 12).order(ByteOrder.nativeOrder())
        val n = TILE * TILE
        val tile = FloatArray(n * 3)
        for (ty in 0 until ny) for (tx in 0 until nx) {
            val x0 = min(tx * step, max(0, w - TILE))
            val y0 = min(ty * step, max(0, h - TILE))
            for (y in 0 until TILE) for (x in 0 until TILE) {
                val p = px[min(y0 + y, h - 1) * w + min(x0 + x, w - 1)]
                val i = (y * TILE + x) * 3
                tile[i] = (p shr 16 and 255) / 255f
                tile[i + 1] = (p shr 8 and 255) / 255f
                tile[i + 2] = (p and 255) / 255f
            }
            buf.rewind()
            buf.asFloatBuffer().put(tile)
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
        return bitmapOf(px, w, h)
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
        val px = src.pixels()
        val res = FloatArray(w * h * 3)
        val columns = AreaWeights(sw, w)
        val lines = AreaWeights(sh, h)
        rows(h) { y ->
            val row = y * w * 3
            for (yy in lines.start[y]..lines.end[y]) {
                val wy = lines.weight[y * lines.stride + yy - lines.start[y]]
                val line = yy * sw
                for (x in 0 until w) {
                    var r = 0f
                    var g = 0f
                    var b = 0f
                    var k = x * columns.stride
                    for (i in line + columns.start[x]..line + columns.end[x]) {
                        val q = columns.weight[k++]
                        val p = px[i]
                        r += q * (p shr 16 and 255)
                        g += q * (p shr 8 and 255)
                        b += q * (p and 255)
                    }
                    val o = row + x * 3
                    res[o] += wy * r
                    res[o + 1] += wy * g
                    res[o + 2] += wy * b
                }
            }
            for (x in 0 until w) {
                val area = lines.total[y] * columns.total[x] * 255f
                val o = row + x * 3
                res[o] /= area
                res[o + 1] /= area
                res[o + 2] /= area
            }
        }
        return ByteBuffer.allocateDirect(res.size * 4).order(ByteOrder.nativeOrder()).also { it.asFloatBuffer().put(res) }
    }

    /**
     * Catmull-Rom weights of the four [extended] grid points around each output pixel. Together with
     * the straight extension past the edges, an evenly spaced grid stays exactly straight (a clamped
     * a = -0.75 kernel moved pixels by up to 1.3 px and cost 14-20% of readable text).
     */
    private class GridPositions(size: Int) {
        val first = IntArray(size)
        val weight = FloatArray(size * 4)

        init {
            for (i in 0 until size) {
                val p = i * (GRID - 1f) / (size - 1)
                val f = floor(p).toInt().coerceIn(0, GRID - 2)
                val t = p - f
                first[i] = f // The extra point in front moves every index by one, and the first tap is f - 1.
                weight[i * 4] = ((-t + 2) * t - 1) * t / 2
                weight[i * 4 + 1] = ((3 * t - 5) * t * t + 2) / 2
                weight[i * 4 + 2] = ((-3 * t + 4) * t + 1) * t / 2
                weight[i * 4 + 3] = (t - 1) * t * t / 2
            }
        }
    }

    /** The page grid with one more point on every side, continued in a straight line. */
    private inline fun extended(at: (Int, Int) -> Float): FloatArray {
        val n = GRID_EXT
        val out = FloatArray(n * n)
        for (i in 0 until GRID) {
            val row = (i + 1) * n
            for (j in 0 until GRID) out[row + j + 1] = at(i, j)
            out[row] = 2 * out[row + 1] - out[row + 2]
            out[row + n - 1] = 2 * out[row + n - 2] - out[row + n - 3]
        }
        for (j in 0 until n) {
            out[j] = 2 * out[n + j] - out[2 * n + j]
            out[(n - 1) * n + j] = 2 * out[(n - 2) * n + j] - out[(n - 3) * n + j]
        }
        return out
    }

    /** The photo at ([u], [v]), from the 4 x 4 pixels around it (cubic, a = -0.75). */
    private fun bicubic(px: IntArray, w: Int, h: Int, u: Float, v: Float): Int {
        val x = u.coerceIn(0f, w - 1f)
        val y = v.coerceIn(0f, h - 1f)
        val x0 = x.toInt()
        val y0 = y.toInt()
        val a = x - x0
        val b = y - y0
        val w0 = far(1 + a)
        val w1 = near(a)
        val w2 = near(1 - a)
        val w3 = far(2 - a)
        val i0 = max(x0 - 1, 0)
        val i2 = min(x0 + 1, w - 1)
        val i3 = min(x0 + 2, w - 1)
        var r = 0f
        var g = 0f
        var bl = 0f
        for (j in -1..2) {
            val wy = when (j) {
                -1 -> far(1 + b)
                0 -> near(b)
                1 -> near(1 - b)
                else -> far(2 - b)
            }
            val row = min(max(y0 + j, 0), h - 1) * w
            val p0 = px[row + i0]
            val p1 = px[row + x0]
            val p2 = px[row + i2]
            val p3 = px[row + i3]
            r += wy * (w0 * (p0 shr 16 and 255) + w1 * (p1 shr 16 and 255) + w2 * (p2 shr 16 and 255) + w3 * (p3 shr 16 and 255))
            g += wy * (w0 * (p0 shr 8 and 255) + w1 * (p1 shr 8 and 255) + w2 * (p2 shr 8 and 255) + w3 * (p3 shr 8 and 255))
            bl += wy * (w0 * (p0 and 255) + w1 * (p1 and 255) + w2 * (p2 and 255) + w3 * (p3 and 255))
        }
        return argb(r / 255f, g / 255f, bl / 255f)
    }

    /** Cubic weight of a pixel at most one away. */
    private fun near(d: Float): Float = (1.25f * d - 2.25f) * d * d + 1

    /** Cubic weight of a pixel one to two away. */
    private fun far(d: Float): Float = ((-.75f * d + 3.75f) * d - 6f) * d + 3f

    companion object {
        const val ASSET_DIR = "models/restore"
        const val MAP = "doc_map.tflite"
        const val WARP = "doc_warp.tflite"
        const val SHARP = "doc_sharp.tflite"
        val MODEL_FILES = listOf(MAP, WARP, SHARP)

        private const val DEFAULT_THREADS = 4
        private const val MAP_IN = 512
        internal const val MAP_OUT = 256
        private const val MAP_CH = 8
        private const val WARP_IN = 384
        private const val GRID = 48
        private const val GRID_EXT = GRID + 2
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
        val px = src.pixels()
        fun gray(p: Int) = (p shr 16 and 255) * .299f + (p shr 8 and 255) * .587f + (p and 255) * .114f
        val out = FloatArray(w * h)
        if (w == sw && h == src.height) {
            for (i in out.indices) out[i] = gray(px[i])
            return out
        }
        val columns = AreaWeights(sw, w)
        val lines = AreaWeights(src.height, h)
        rows(h) { y ->
            val row = y * w
            for (yy in lines.start[y]..lines.end[y]) {
                val wy = lines.weight[y * lines.stride + yy - lines.start[y]]
                val line = yy * sw
                for (x in 0 until w) {
                    var sum = 0f
                    var k = x * columns.stride
                    for (i in line + columns.start[x]..line + columns.end[x]) sum += columns.weight[k++] * gray(px[i])
                    out[row + x] += wy * sum
                }
            }
            for (x in 0 until w) out[row + x] /= lines.total[y] * columns.total[x]
        }
        return out
    }
}
