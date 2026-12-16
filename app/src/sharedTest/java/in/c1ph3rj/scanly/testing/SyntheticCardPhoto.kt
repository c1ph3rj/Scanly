package `in`.c1ph3rj.scanly.testing

import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** What the card lies on. */
enum class CardBackground {
    DARK_DESK, WOOD, LIGHT_TABLE, CLOTH, PAPER_SHEET, LINED_PAPER,
    /** A sheet (1.41 : 1) wholly in the photo, so its own outline could pass for a card. */
    WHOLE_SHEET,
}

/** How the card is printed. */
enum class CardDesign { HEADER_BAND, WHITE_PLASTIC, TINTED_LICENCE, DARK_BADGE }

/**
 * A freshly drawn photo of a card, with the corners it was drawn at. Pure Kotlin, so JVM and
 * device tests measure detection on exactly the same pictures.
 *
 * @property ratio long / short side of the card (1.586 for ID-1).
 * @property fill long side of the card as a share of what the camera guide gives it.
 */
data class CardScene(
    val ratio: Float,
    val upright: Boolean,
    val background: CardBackground,
    val design: CardDesign,
    val frameWidth: Int = 480,
    val frameHeight: Int = 640,
    val fill: Float = 1f,
    val degrees: Float = 0f,
    /** How much further away the top (or, negative, the bottom) is: shrinks that side by the share. */
    val keystone: Float = 0f,
    val seed: Int = 1,
) {
    /** Where the card is, without drawing it. */
    val quad: DocumentCornerQuad get() = CardPhotoRenderer(this).quad

    fun render(): CardPhoto = CardPhotoRenderer(this).render()
}

class CardPhoto(val width: Int, val height: Int, val pixels: IntArray, val quad: DocumentCornerQuad) {
    val aspect: Float get() = width.toFloat() / height

    /** Worst corner error as a share of the card's diagonal; corners are matched by position. */
    fun error(found: DocumentCornerQuad): Float {
        val expected = quad.points()
        val actual = found.points()
        val diagonal = distance(expected[0], expected[2])
        return (0 until 4).minOf { turn ->
            (0 until 4).maxOf { index -> distance(expected[index], actual[(index + turn) % 4]) }
        } / diagonal
    }

    private fun DocumentCornerQuad.points() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    private fun distance(a: NormalizedPoint, b: NormalizedPoint) = hypot((a.x - b.x) * width, (a.y - b.y) * height)
}

private class CardPhotoRenderer(private val scene: CardScene) {
    private val width = scene.frameWidth
    private val height = scene.frameHeight
    private val random = Random(scene.seed * 7919 + 13)
    private val phase = random.nextFloat() * 6f
    private val lightX = random.nextFloat() * 2f - 1f
    private val lightY = random.nextFloat() * 2f - 1f
    private val sheetLeft = -0.2f + random.nextFloat() * 0.24f
    private val sheetTop = -0.2f + random.nextFloat() * 0.24f

    /** Card width and height in units of its short side. */
    private val cardWidth = if (scene.upright) 1f else scene.ratio
    private val cardHeight = if (scene.upright) scene.ratio else 1f
    private val cornersX = FloatArray(4)
    private val cornersY = FloatArray(4)
    private val toCard: FloatArray

    init {
        // The card's long side matches the camera guide's (0.82 of the width or 0.70 of the height).
        val shortSide = if (scene.upright) {
            min(0.70f * height / 1.586f, 0.82f * width) * 1.586f * scene.fill / scene.ratio
        } else {
            min(0.82f * width, 0.70f * height * 1.586f) * scene.fill / scene.ratio
        }
        val w = cardWidth * shortSide
        val h = cardHeight * shortSide
        val middleX = width / 2f + (random.nextFloat() - 0.5f) * width * 0.05f
        val middleY = height / 2f + (random.nextFloat() - 0.5f) * height * 0.05f
        val angle = Math.toRadians(scene.degrees.toDouble())
        val sine = sin(angle).toFloat()
        val cosine = cos(angle).toFloat()
        val acrossSigns = floatArrayOf(-0.5f, 0.5f, 0.5f, -0.5f)
        val downSigns = floatArrayOf(-0.5f, -0.5f, 0.5f, 0.5f)
        for (corner in 0 until 4) {
            val shrink = if (downSigns[corner] < 0f) 1f - max(0f, scene.keystone) else 1f + min(0f, scene.keystone)
            val x = acrossSigns[corner] * w * shrink
            val y = downSigns[corner] * h
            cornersX[corner] = middleX + x * cosine - y * sine
            cornersY[corner] = middleY + x * sine + y * cosine
        }
        toCard = homography(cornersX, cornersY)
    }

    fun render(): CardPhoto {
        val pixels = IntArray(width * height)
        val shadeX = width * 0.006f
        val shadeY = height * 0.008f
        val color = FloatArray(3)
        val sum = FloatArray(3)
        for (y in 0 until height) for (x in 0 until width) {
            sum.fill(0f)
            for (sub in 0 until 9) {
                val px = x + (sub % 3 + 0.5f) / 3f
                val py = y + (sub / 3 + 0.5f) / 3f
                if (!cardColor(px, py, color)) {
                    backgroundColor(px, py, color)
                    if (shadowAt(px - shadeX, py - shadeY)) for (c in 0 until 3) color[c] *= 0.80f
                }
                for (c in 0 until 3) sum[c] += color[c] / 9f
            }
            val light = 1f + 0.10f * (lightX * (x / width.toFloat() - 0.5f) + lightY * (y / height.toFloat() - 0.5f))
            val noise = random.nextInt(-4, 5)
            var packed = 0
            for (c in 0 until 3) packed = (packed shl 8) or (sum[c] * light + noise).toInt().coerceIn(0, 255)
            pixels[y * width + x] = packed or (0xFF shl 24)
        }
        return CardPhoto(width, height, pixels, quad)
    }

    val quad: DocumentCornerQuad
        get() = DocumentCornerQuad(corner(0), corner(1), corner(2), corner(3))

    private fun corner(index: Int) = NormalizedPoint(cornersX[index] / width, cornersY[index] / height)

    /** Position on the card in short sides from its top left, or null off the card. */
    private fun locate(x: Float, y: Float): Pair<Float, Float>? {
        val m = toCard
        val w = m[6] * x + m[7] * y + m[8]
        val u = (m[0] * x + m[1] * y + m[2]) / w * cardWidth
        val v = (m[3] * x + m[4] * y + m[5]) / w * cardHeight
        if (u < 0f || v < 0f || u > cardWidth || v > cardHeight) return null
        val radius = 0.055f
        val cornerX = max(0f, max(radius - u, u - (cardWidth - radius)))
        val cornerY = max(0f, max(radius - v, v - (cardHeight - radius)))
        return if (hypot(cornerX, cornerY) > radius) null else u to v
    }

    private fun shadowAt(x: Float, y: Float) = locate(x, y) != null

    private fun cardColor(x: Float, y: Float, out: FloatArray): Boolean {
        val (u, v) = locate(x, y) ?: return false
        val across = u / cardWidth
        val down = v / cardHeight
        when (scene.design) {
            CardDesign.HEADER_BAND -> out.set(if (down < 0.20f) 0x2F5FA8 else 0xF1EEDF)
            CardDesign.WHITE_PLASTIC -> out.set(0xF4F4F2)
            CardDesign.TINTED_LICENCE -> {
                val wave = sin(u * 34f + sin(v * 17f + phase) * 2f) * 7f
                out.set(0xC9DCC6)
                out[0] += wave + across * 22f
                out[1] += wave
                out[2] += wave + down * 24f
            }
            CardDesign.DARK_BADGE -> out.set(if (down > 0.84f) 0xE0A030 else 0x23304A)
        }
        val ink = if (scene.design == CardDesign.DARK_BADGE) 0xDDE3EC else 0x2C2C30
        val photo = if (scene.upright) {
            across in 0.28f..0.72f && down in 0.25f..0.56f
        } else {
            across in 0.07f..0.31f && down in 0.28f..0.80f
        }
        if (photo) {
            val face = hypot((across - if (scene.upright) 0.5f else 0.19f) * cardWidth, (down - 0.44f) * cardHeight)
            out.set(if (face < 0.12f) 0xC99B7C else 0x8497A8)
            return true
        }
        val lineHeight = 0.085f
        val rows = if (scene.upright) down in 0.60f..0.82f else down in 0.28f..0.80f && across > 0.37f
        if (rows && across in 0.08f..0.90f) {
            val row = (v / lineHeight).toInt()
            val end = 0.55f + 0.33f * abs(sin(row * 2.3f + phase))
            if (v / lineHeight - row in 0.20f..0.62f && across < end && sin(u * 95f + row * 5f) > -0.55f) out.set(ink)
        }
        return true
    }

    private fun backgroundColor(x: Float, y: Float, out: FloatArray) {
        when (scene.background) {
            CardBackground.DARK_DESK -> out.set(0x3B3430)
            CardBackground.LIGHT_TABLE -> out.set(0xB9B4AC)
            CardBackground.WOOD -> {
                out.set(0x9A6E48)
                val grain = sin(y * 0.16f + sin(x * 0.012f + phase) * 5f) * 9f + sin(y * 0.71f + x * 0.01f) * 5f
                for (c in 0 until 3) out[c] += grain
            }
            CardBackground.CLOTH -> {
                val check = ((x / 30f).toInt() + (y / 30f).toInt()) % 2
                out.set(if (check == 0) 0x6C7F91 else 0x8394A3)
            }
            CardBackground.WHOLE_SHEET -> {
                val half = 0.43f * min(width.toFloat(), height / 1.414f * 1.05f)
                val across = if (width > height) abs(y - height / 2f) else abs(x - width / 2f)
                val down = if (width > height) abs(x - width / 2f) else abs(y - height / 2f)
                out.set(if (across < half && down < half * 1.414f) 0xE6E5DF else 0x4E4239)
            }
            CardBackground.PAPER_SHEET, CardBackground.LINED_PAPER -> {
                val left = sheetLeft * width
                val top = sheetTop * height
                val lean = (y - height / 2f) * 0.03f
                if (x + lean < left || y < top || x + lean > left + width * 1.12f || y > top + height * 1.12f) {
                    out.set(0x4E4239)
                } else {
                    out.set(0xE6E5DF)
                    val line = (y - top) % 24f
                    if (scene.background == CardBackground.LINED_PAPER && y > top + 40f && line < 1.3f) out.set(0x9FB2D6)
                }
            }
        }
    }

    private fun FloatArray.set(rgb: Int) {
        this[0] = ((rgb shr 16) and 0xFF).toFloat()
        this[1] = ((rgb shr 8) and 0xFF).toFloat()
        this[2] = (rgb and 0xFF).toFloat()
    }

    /** Maps the photo's card corners onto the unit square: the inverse of square-to-quad. */
    private fun homography(x: FloatArray, y: FloatArray): FloatArray {
        val dx1 = x[1] - x[2]
        val dx2 = x[3] - x[2]
        val dx3 = x[0] - x[1] + x[2] - x[3]
        val dy1 = y[1] - y[2]
        val dy2 = y[3] - y[2]
        val dy3 = y[0] - y[1] + y[2] - y[3]
        val det = dx1 * dy2 - dx2 * dy1
        val g = (dx3 * dy2 - dx2 * dy3) / det
        val h = (dx1 * dy3 - dx3 * dy1) / det
        val m = floatArrayOf(
            x[1] - x[0] + g * x[1], x[3] - x[0] + h * x[3], x[0],
            y[1] - y[0] + g * y[1], y[3] - y[0] + h * y[3], y[0],
            g, h, 1f,
        )
        // The adjugate is the inverse up to scale, which a homography does not care about.
        return floatArrayOf(
            m[4] * m[8] - m[5] * m[7], m[2] * m[7] - m[1] * m[8], m[1] * m[5] - m[2] * m[4],
            m[5] * m[6] - m[3] * m[8], m[0] * m[8] - m[2] * m[6], m[2] * m[3] - m[0] * m[5],
            m[3] * m[7] - m[4] * m[6], m[1] * m[6] - m[0] * m[7], m[0] * m[4] - m[1] * m[3],
        )
    }
}

/** The measured set: every ratio and orientation over every background, with mixed design and pose. */
object CardScenes {
    val BACKGROUNDS = CardBackground.entries - CardBackground.WHOLE_SHEET
    val RATIOS = listOf(1.25f, 1.35f, 1.42f, 1.47f, 1.586f, 1.75f, 1.9f)

    fun all(frameWidth: Int = 480, frameHeight: Int = 640): List<CardScene> = buildList {
        var index = 0
        for (ratio in RATIOS) for (upright in listOf(false, true)) for (background in BACKGROUNDS) {
            for (variant in 0 until 2) {
                val random = Random(index * 31 + 5)
                add(
                    CardScene(
                        ratio = ratio,
                        upright = upright,
                        background = background,
                        design = CardDesign.entries[(index + index / 4) % CardDesign.entries.size],
                        frameWidth = frameWidth,
                        frameHeight = frameHeight,
                        // From a little inside the guide to clearly bigger than it.
                        fill = 0.80f + random.nextFloat() * 0.30f,
                        degrees = (random.nextFloat() - 0.5f) * 12f,
                        keystone = (random.nextFloat() - 0.5f) * 0.14f,
                        seed = index,
                    ),
                )
                index++
            }
        }
    }
}
