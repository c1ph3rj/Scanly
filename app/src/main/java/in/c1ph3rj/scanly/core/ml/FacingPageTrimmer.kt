package `in`.c1ph3rj.scanly.core.ml

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Cuts a strip of the facing page off a book page outline.
 *
 * Framing one page of an open book leaves part of the other page in view, and the corner models
 * outline both. Two things together identify the strip: it runs off the edge of the photo, and a
 * gutter separates it from the page. A gutter is a soft, wide shadow down the whole height, which
 * a search for sharp lines misses. Each band of rows is reduced to its paper level (a high
 * percentile, so text drops out); the gutter is a valley in that level at the same place in nearly
 * every band. Printed rules, margin lines and table borders can run the full height too, but they
 * are narrow; and a page that merely lies near the photo edge has desk, not paper, beside it.
 */
internal object FacingPageTrimmer {
    private const val COLUMNS = 240
    private const val USED_COLUMNS = 136
    private const val BANDS = 20
    private const val ROWS_PER_BAND = 16
    private const val PAPER_PERCENTILE = 0.85f
    /** The outline may stop this far (share of the photo width) short of the photo edge. */
    private const val MAX_EDGE_DISTANCE = 0.14f
    /** The strip is the smaller part: the gutter sits within this share of the outline. */
    private const val MAX_STRIP_SHARE = 0.42f
    private const val MIN_STRIP_COLUMNS = 8
    private const val MIN_HALF_WIDTH = 2
    private const val EDGE_COLUMNS = 5
    /** Share of the page's paper level the strip must reach, and of the bands that must reach it. */
    private const val MIN_EDGE_PAPER = 0.68f
    private const val MIN_EDGE_BANDS = 0.5f
    private const val MAX_OUTWARD_MOVE = 0.01f
    /** Allow the spine to shift up to 15% of the sampled width from top to bottom. */
    private const val MAX_TILT_COLUMNS = 36
    private const val MIN_BAND_DEPTH = 9f
    private const val MIN_BAND_SHARE = 0.80f
    /** Grey levels, at [MIN_HALF_WIDTH] columns from the darkest one; narrow gutters reach 19. */
    private const val MIN_MEAN_DEPTH = 14f

    /** [quad] without the facing page, or null when there is none. */
    fun trim(grid: LumaGrid, quad: DocumentCornerQuad): DocumentCornerQuad? =
        listOfNotNull(trimSide(grid, quad, left = true), trimSide(grid, quad, left = false))
            .maxByOrNull { it.score }
            ?.quad
            ?.takeIf { it.isValid() && it.isConvex() }

    private class Trimmed(val quad: DocumentCornerQuad, val score: Float)

    private fun trimSide(grid: LumaGrid, quad: DocumentCornerQuad, left: Boolean): Trimmed? {
        // "Near" is the side by the photo edge, "far" the opposite side of the page.
        val nearTop = if (left) quad.topLeft else quad.topRight
        val nearBottom = if (left) quad.bottomLeft else quad.bottomRight
        val farTop = if (left) quad.topRight else quad.topLeft
        val farBottom = if (left) quad.bottomRight else quad.bottomLeft
        fun edgeDistance(point: NormalizedPoint) = if (left) point.x else 1f - point.x
        if (min(edgeDistance(nearTop), edgeDistance(nearBottom)) > MAX_EDGE_DISTANCE) return null

        val top = extendToEdge(farTop, nearTop, left)
        val bottom = extendToEdge(farBottom, nearBottom, left)
        val paper = paperLevels(grid, top, farTop, farBottom, bottom)
        if (!reachesPhotoEdge(paper)) return null
        val depth = Array(BANDS) { band -> valleyDepth(paper[band]) }

        val limit = (COLUMNS * MAX_STRIP_SHARE).toInt()
        var bestScore = 0f
        var bestTop = 0
        var bestBottom = 0
        for (start in MIN_STRIP_COLUMNS until limit) {
            for (tilt in -MAX_TILT_COLUMNS..MAX_TILT_COLUMNS step 2) {
                val end = start + tilt
                if (end < MIN_STRIP_COLUMNS || end >= limit) continue
                var deepBands = 0
                var total = 0f
                for (band in 0 until BANDS) {
                    // The first and last samples are half a band inside the outline.
                    val value = depth[band][(start + tilt * (band + 0.5f) / BANDS).roundToInt()]
                    if (value >= MIN_BAND_DEPTH) deepBands++
                    total += value
                }
                val share = deepBands.toFloat() / BANDS
                if (share < MIN_BAND_SHARE || total / BANDS < MIN_MEAN_DEPTH) continue
                val score = share * 0.6f + min(total / BANDS, 80f) / 80f * 0.4f
                if (score > bestScore) {
                    bestScore = score
                    bestTop = start
                    bestBottom = end
                }
            }
        }
        if (bestScore <= 0f) return null
        val seamTop = between(top, farTop, bestTop.toFloat() / (COLUMNS - 1))
        val seamBottom = between(bottom, farBottom, bestBottom.toFloat() / (COLUMNS - 1))
        // Only ever cut into the outline: a dark line beyond it is not this page's gutter. Judged
        // on the middle of the side, because the models often slant it across the strip.
        val before = (edgeDistance(nearTop) + edgeDistance(nearBottom)) / 2f
        if ((edgeDistance(seamTop) + edgeDistance(seamBottom)) / 2f < before - MAX_OUTWARD_MOVE) return null
        val trimmed = if (left) {
            quad.copy(topLeft = seamTop, bottomLeft = seamBottom)
        } else {
            quad.copy(topRight = seamTop, bottomRight = seamBottom)
        }
        return Trimmed(trimmed, bestScore)
    }

    /** Carries the outline's top or bottom side on to the photo edge, where the strip runs out. */
    private fun extendToEdge(far: NormalizedPoint, near: NormalizedPoint, left: Boolean): NormalizedPoint {
        val edge = if (left) 0f else 1f
        val run = near.x - far.x
        if (abs(run) < 0.05f) return near
        return NormalizedPoint(edge, (far.y + (near.y - far.y) * (edge - far.x) / run).coerceIn(0f, 1f))
    }

    /** Paper level per band and column, with column 0 at the photo edge. */
    private fun paperLevels(
        grid: LumaGrid,
        nearTop: NormalizedPoint,
        farTop: NormalizedPoint,
        farBottom: NormalizedPoint,
        nearBottom: NormalizedPoint,
    ): Array<FloatArray> {
        val levels = Array(BANDS) { FloatArray(COLUMNS) }
        val values = FloatArray(ROWS_PER_BAND)
        val pick = ((ROWS_PER_BAND - 1) * PAPER_PERCENTILE).roundToInt()
        val lastX = grid.width - 1
        val lastY = grid.height - 1
        // The gutter is searched in the near part only, plus the paper beyond it.
        for (column in 0 until USED_COLUMNS) {
            val across = column / (COLUMNS - 1f)
            val topX = (nearTop.x + (farTop.x - nearTop.x) * across) * lastX
            val topY = (nearTop.y + (farTop.y - nearTop.y) * across) * lastY
            val stepX = ((nearBottom.x + (farBottom.x - nearBottom.x) * across) * lastX - topX) / (BANDS * ROWS_PER_BAND)
            val stepY = ((nearBottom.y + (farBottom.y - nearBottom.y) * across) * lastY - topY) / (BANDS * ROWS_PER_BAND)
            for (band in 0 until BANDS) {
                for (row in 0 until ROWS_PER_BAND) {
                    val down = band * ROWS_PER_BAND + row + 0.5f
                    val x = (topX + stepX * down + 0.5f).toInt().coerceIn(0, lastX)
                    val y = (topY + stepY * down + 0.5f).toInt().coerceIn(0, lastY)
                    values[row] = grid.luma[y * grid.width + x]
                }
                values.sort()
                levels[band][column] = values[pick]
            }
        }
        return levels
    }

    /** Whether paper, not desk, lies right at the photo edge over most of the height. */
    private fun reachesPhotoEdge(paper: Array<FloatArray>): Boolean {
        val page = FloatArray(BANDS) { band -> paper[band].maxOrNull() ?: 0f }
        page.sort()
        val level = page[BANDS / 2] * MIN_EDGE_PAPER
        return paper.count { band -> (0 until EDGE_COLUMNS).maxOf { band[it] } >= level } >= BANDS * MIN_EDGE_BANDS
    }

    /** How far each column lies below the brighter paper on both of its sides. */
    private fun valleyDepth(paper: FloatArray): FloatArray {
        val depth = FloatArray(COLUMNS)
        for (column in 6 until (COLUMNS * 0.44f).toInt()) {
            var before = 0f
            for (index in max(0, column - 26)..max(0, column - 6)) before = max(before, paper[index])
            var after = 0f
            for (index in column + 6 until min(COLUMNS, column + 30)) after = max(after, paper[index])
            // Dark on both sides of the column as well: a shadow is wide, a printed line is not.
            val level = max(paper[column], max(paper[column - MIN_HALF_WIDTH], paper[column + MIN_HALF_WIDTH]))
            depth[column] = min(before, after) - level
        }
        return depth
    }

    private fun between(from: NormalizedPoint, to: NormalizedPoint, fraction: Float) = NormalizedPoint(
        x = from.x + (to.x - from.x) * fraction,
        y = from.y + (to.y - from.y) * fraction,
    )
}
