package `in`.c1ph3rj.scanly.core.ml

import kotlin.math.abs
import kotlin.math.hypot

/**
 * How an ID card lies in the photo as the user sees it: [LANDSCAPE] is wider than tall on screen.
 * Frames and saved photos are turned to the display's rotation first, so this means the same on a
 * phone held upright, on its side and on a tablet.
 */
enum class CardOrientation {
    LANDSCAPE,
    PORTRAIT,
    ;

    companion object {
        /** Squarer than this could be either way round. */
        private const val MIN_CLEAR_RATIO = 1.15f
        /** Largest lean of a side from level, as a share of its length (about 27 degrees). */
        private const val MAX_LEAN = 0.45f

        /**
         * Which way round the card outlined by [quad] lies, or null when that is not clear (almost
         * square, or turned towards the diagonal). Does not depend on which corner is labelled first.
         */
        fun of(quad: DocumentCornerQuad, frameAspectRatio: Float): CardOrientation? {
            val xScale = sanitizeFrameAspectRatio(frameAspectRatio)
            fun side(from: NormalizedPoint, to: NormalizedPoint) =
                abs(to.x - from.x) * xScale to abs(to.y - from.y)
            val first = listOf(side(quad.topLeft, quad.topRight), side(quad.bottomLeft, quad.bottomRight))
            val second = listOf(side(quad.topRight, quad.bottomRight), side(quad.topLeft, quad.bottomLeft))
            val firstIsLevel = first.sumOf { (it.first - it.second).toDouble() } >= 0.0
            val level = if (firstIsLevel) first else second
            val upright = if (firstIsLevel) second else first
            if (level.any { (x, y) -> y > x * MAX_LEAN } || upright.any { (x, y) -> x > y * MAX_LEAN }) return null
            val width = level.map { (x, y) -> hypot(x, y) }.average().toFloat()
            val height = upright.map { (x, y) -> hypot(x, y) }.average().toFloat()
            return when {
                width >= height * MIN_CLEAR_RATIO -> LANDSCAPE
                height >= width * MIN_CLEAR_RATIO -> PORTRAIT
                else -> null
            }
        }
    }
}
