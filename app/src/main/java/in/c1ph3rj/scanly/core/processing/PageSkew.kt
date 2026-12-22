package `in`.c1ph3rj.scanly.core.processing

import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * How far the lines of text on a page are tilted. Text recognition uses [estimate] to level its own
 * copy; [confidentAngle] is the stricter answer for changing the saved page.
 * Input is a CV_8UC1 grayscale page; angles are degrees in OpenCV's rotation convention.
 */
internal object PageSkew {
    private const val FINE_SIDE = 800
    private const val COARSE_SIDE = 400

    /** Below this the page already looks level, and turning it would only soften it. */
    private const val MIN_ANGLE = 0.3

    /** Pages tilted further are usually not tilted text (diagonal art, a wrong crop). */
    private const val MAX_ANGLE = 10.0

    /**
     * How much sharper the rows are at the angle than a few degrees away. On generated pages
     * printed text scored 17 or more (Latin, Tamil, Devanagari), photos and handwriting under 8.
     */
    private const val MIN_PEAK = 14.0

    /** How much sharper the rows get than on the page as it is. */
    private const val MIN_GAIN = 1.15

    /** Fewer rows of text than this could as well be a drawn line or a picture's edge. */
    private const val MIN_LINES = 3
    private const val LINE_LEVEL = 0.12
    private const val HALF_RANGE = 2.0
    private const val HALF_STEP = 0.25
    private const val HALF_TOLERANCE = 0.5
    private const val HALF_MIN_SHARE = 0.05

    /** Tilt whose horizontal ink profile changes most sharply; 0 for a blank page. */
    fun estimate(gray: Mat): Double {
        val fine = inkThumbnail(gray, FINE_SIDE)
        return try {
            estimate(gray, fine)
        } finally {
            fine.release()
        }
    }

    /** The tilt when the page clearly has level-able text, else null: the page should stay as it is. */
    fun confidentAngle(gray: Mat): Double? {
        val fine = inkThumbnail(gray, FINE_SIDE)
        try {
            val angle = estimate(gray, fine)
            if (abs(angle) < MIN_ANGLE || abs(angle) > MAX_ANGLE) return null
            val level = profile(fine, angle)
            if (lineCount(level) < MIN_LINES) return null
            val best = score(level)
            if (best < MIN_GAIN * score(profile(fine, 0.0))) return null
            val around = listOf(-6, -5, -4, -3, 3, 4, 5, 6).map { score(profile(fine, angle + it)) }.sorted()
            if (best < MIN_PEAK * (around[3] + around[4]) / 2) return null
            return angle.takeIf { halvesAgree(fine, angle) }
        } finally {
            fine.release()
        }
    }

    /** Separate rows of ink on the levelled page. */
    private fun lineCount(profile: DoubleArray): Int {
        val paper = profile.sorted()[profile.size / 10]
        val limit = paper + LINE_LEVEL * (profile.max() - paper)
        return profile.indices.count { profile[it] > limit && (it == 0 || profile[it - 1] <= limit) }
    }

    /** One slanted card or line can win the vote for a whole page; real text leans the same way throughout. */
    private fun halvesAgree(fine: Mat, angle: Double): Boolean {
        val steps = (HALF_RANGE / HALF_STEP).roundToInt()
        val offsets = (-steps..steps).map { it * HALF_STEP }
        val profiles = offsets.map { profile(fine, angle + it) }
        val middle = profiles.first().size / 2
        val total = profiles.maxOf(::score)
        return listOf(0 to middle, middle to profiles.first().size).all { (from, to) ->
            val scores = profiles.map { score(it, from, to) }
            val peak = scores.max()
            peak < HALF_MIN_SHARE * total || abs(offsets[scores.indexOf(peak)]) <= HALF_TOLERANCE
        }
    }

    private fun estimate(gray: Mat, fine: Mat): Double {
        if (Core.mean(fine).`val`[0] < 0.003 * 255) return 0.0
        val coarse = inkThumbnail(gray, COARSE_SIDE)
        val coarseScores = ArrayList<Pair<Double, Double>>()
        try {
            var angle = -45.0
            while (angle <= 45.0 + 1e-9) {
                coarseScores += angle to score(profile(coarse, angle))
                angle += 2.0
            }
        } finally {
            coarse.release()
        }
        val starts = LinkedHashSet<Double>()
        starts += coarseScores.sortedByDescending { it.second }.take(2).map { it.first }
        starts += 0.0
        var bestAngle = 0.0
        var bestScore = Double.NEGATIVE_INFINITY
        val tried = HashMap<Double, Double>()
        fun consider(candidate: Double) {
            val value = tried.getOrPut(candidate) { score(profile(fine, candidate)) }
            if (value > bestScore) {
                bestScore = value
                bestAngle = candidate
            }
        }
        for (start in starts) for (step in -4..4) consider(start + step * 0.5)
        val center = bestAngle
        for (step in -5..5) consider(center + step * 0.1)
        return bestAngle
    }

    private fun inkThumbnail(gray: Mat, side: Int): Mat {
        val scale = side.toDouble() / max(gray.cols(), gray.rows())
        val thumb = Mat()
        val ink = Mat()
        try {
            val size = Size(
                max(1, (gray.cols() * scale).roundToInt()).toDouble(),
                max(1, (gray.rows() * scale).roundToInt()).toDouble(),
            )
            Imgproc.resize(gray, thumb, size, 0.0, 0.0, Imgproc.INTER_AREA)
            thumb.convertTo(ink, CvType.CV_32F, -1.0, 255.0)
        } finally {
            thumb.release()
        }
        return ink
    }

    /** Ink per row after turning the page by [angle]. */
    private fun profile(ink: Mat, angle: Double): DoubleArray {
        val rotated = if (angle == 0.0) ink else {
            val out = Mat()
            val matrix = Geometry.getRotationMatrix2D(Point(ink.cols() / 2.0, ink.rows() / 2.0), angle, 1.0)
            Imgproc.warpAffine(
                ink, out, matrix, ink.size(), Imgproc.INTER_LINEAR, Core.BORDER_CONSTANT, Scalar(0.0),
            )
            matrix.release()
            out
        }
        val sums = Mat()
        try {
            Core.reduce(rotated, sums, 1, Core.REDUCE_SUM, CvType.CV_64F)
            return DoubleArray(sums.rows()).also { sums.get(0, 0, it) }
        } finally {
            sums.release()
            if (rotated !== ink) rotated.release()
        }
    }

    private fun score(profile: DoubleArray, from: Int = 0, to: Int = profile.size): Double {
        var total = 0.0
        for (i in from until to - 1) {
            val d = profile[i + 1] - profile[i]
            total += d * d
        }
        return total
    }
}
