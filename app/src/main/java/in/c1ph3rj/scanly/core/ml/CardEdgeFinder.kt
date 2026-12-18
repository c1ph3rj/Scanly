package `in`.c1ph3rj.scanly.core.ml

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.tan

/** A card outline and how well the photo's edges support it, 0..1. */
internal data class CardMatch(val quad: DocumentCornerQuad, val score: Float)

/**
 * Finds an ID card from its own printed edges, for cards lying on a sheet of paper, where the
 * corner models return the sheet or mix its corners with the card's.
 *
 * Long straight edges are collected in both directions, and every pair of pairs that could be a
 * card is scored on what tells a card from its surroundings: all four sides are backed by an edge,
 * those edges stop at the corners (a sheet edge, ruled line or table rule carries on), the shape
 * is that of a card (ID-1 slightly preferred, see [DocumentQuadPolicy.cardRatioScore]), and the
 * border just inside the sides is plain (text columns are not).
 * [score] rates any other outline on the same scale, so a model's result can be compared.
 *
 * Edges are the strongest of brightness and two colour differences: a blue card on brown wood can
 * have no brightness edge at all. Works on a grid of [LONG_SIDE] cells; free of Android types.
 */
internal class CardEdgeFinder(grid: PixelGrid) {
    private val width = grid.width
    private val height = grid.height
    private val channels: Array<FloatArray> = smoothedChannels(grid)
    /** Edge strength across horizontal and vertical lines, each the maximum within one cell. */
    private val rows = edgeStrength(horizontal = true)
    private val columns = edgeStrength(horizontal = false)

    /**
     * The card's own edges when the photo supports them better than [modelQuad], or null to keep
     * the model's outline. [live] skips the search while a model already sits on a clear ID-1 card.
     */
    fun improve(modelQuad: DocumentCornerQuad?, live: Boolean): CardMatch? {
        val modelScore = if (modelQuad == null) 0f else score(modelQuad)
        if (modelQuad != null && isId1Shaped(modelQuad)) {
            // Card-shaped but too close or too near the photo's edge to judge: trust the model.
            if (modelScore == null) return null
            if (live && modelScore >= CLEAR_CARD_SCORE) return null
        }
        val match = find() ?: return null
        if (match.score < MIN_CARD_SCORE) return null
        if (modelQuad == null) return match
        // Both on the same card: nothing to gain.
        if (modelQuad.maxCornerDistance(match.quad) < SAME_CARD_DISTANCE) return null
        // A sheet of paper is shaped like some cards and has edges as clear as a card's. With a
        // clear card lying well inside the model's outline, that outline is the sheet.
        val share = match.quad.area() / modelQuad.area()
        val insideModel = share in MIN_NESTED_SHARE..MAX_NESTED_SHARE && isInside(match.quad, modelQuad)
        val toBeat = modelScore ?: if (insideModel) 0f else return null
        return match.takeIf { it.score > if (insideModel) toBeat - NESTED_ALLOWANCE else toBeat }
    }

    private fun isInside(inner: DocumentCornerQuad, outer: DocumentCornerQuad): Boolean {
        val points = outer.orderedPoints().map { it.second }
        return inner.orderedPoints().all { (_, point) ->
            points.indices.all { index ->
                val from = points[index]
                val to = points[(index + 1) % points.size]
                (to.x - from.x) * (point.y - from.y) - (to.y - from.y) * (point.x - from.x) > -0.004f
            }
        }
    }

    fun find(): CardMatch? {
        val horizontals = edgeLines(rows, width, height)
        val verticals = edgeLines(columns, height, width)
        if (horizontals.size < 2 || verticals.size < 2) return null

        // Intersections of every horizontal and vertical line.
        val crossX = Array(horizontals.size) { FloatArray(verticals.size) }
        val crossY = Array(horizontals.size) { FloatArray(verticals.size) }
        for (h in horizontals.indices) for (v in verticals.indices) {
            val row = horizontals[h]
            val column = verticals[v]
            val y = (row.middle + (column.middle - height / 2f * column.slope - width / 2f) * row.slope) /
                (1f - column.slope * row.slope)
            crossY[h][v] = y
            crossX[h][v] = column.middle + (y - height / 2f) * column.slope
        }

        val shortlist = ArrayList<Outline>()
        val outline = Outline()
        val lines = arrayOfNulls<EdgeLine>(4)
        val coverage = Coverage { side, from, to -> checkNotNull(lines[side]).coverage(from, to) }
        for (top in horizontals.indices) for (bottom in top + 1 until horizontals.size) {
            val down = horizontals[bottom].middle - horizontals[top].middle
            if (down <= height * MIN_SIDE_GAP) continue
            for (left in verticals.indices) for (right in left + 1 until verticals.size) {
                // Most pairs are nowhere near card proportions; the gaps alone rule them out.
                val across = verticals[right].middle - verticals[left].middle
                if (across <= width * MIN_SIDE_GAP) continue
                val roughRatio = if (across > down) across / down else down / across
                if (roughRatio < MIN_ROUGH_RATIO || roughRatio > MAX_ROUGH_RATIO) continue
                outline.set(
                    crossX[top][left], crossY[top][left], crossX[top][right], crossY[top][right],
                    crossX[bottom][right], crossY[bottom][right], crossX[bottom][left], crossY[bottom][left],
                )
                if (!outline.isInside(width, height)) continue
                val shape = shapeScore(outline, MAX_CENTRE_OFFSET)
                if (shape < 0f) continue
                lines[0] = horizontals[top]
                lines[1] = verticals[right]
                lines[2] = horizontals[bottom]
                lines[3] = verticals[left]
                val edges = edgeScore(outline, coverage)
                if (edges == NO_SUPPORT) continue
                val total = shape + edges
                if (total > 0f) shortlist += outline.copy(total)
            }
        }
        val rated = shortlist.sortedByDescending { it.score }
            .take(SHORTLIST)
            .map { it.copy(combined(it.score, it)) }
        val clearest = rated.maxByOrNull { it.score - smallness(it) } ?: return null
        // A sheet of paper is shaped like some cards; with a clear card on it, take the card.
        var best = rated.filter { liesOn(it, clearest) && it.score >= clearest.score - NESTED_ALLOWANCE }
            .maxByOrNull { it.score - smallness(it) } ?: clearest
        // A band printed along the top, the bottom or both.
        repeat(2) { best = withBand(best, rated) ?: return@repeat }
        return CardMatch(refined(best).toQuad(width, height), best.score)
    }

    /**
     * A coloured band across a card ends in an edge as clear as the card's own, and the rest of the
     * card may even look more like one. But then both neighbouring sides run straight on beyond
     * [card]'s corners, up to another edge where they stop: the card reaches that far.
     */
    private fun withBand(card: Outline, outlines: List<Outline>): Outline? = outlines
        .filter { it.score >= card.score - BAND_ALLOWANCE && it.area() in card.area() * 1.04f..card.area() * 1.7f }
        .filter { whole ->
            (0 until 4).any { side ->
                val next = (side + 1) % 4
                val shared = listOf((side + 2) % 4, (side + 3) % 4)
                val fitted by lazy(LazyThreadSafetyMode.NONE) { refined(whole) }
                shared.all { hypot(whole.x[it] - card.x[it], whole.y[it] - card.y[it]) <= SAME_CORNER } &&
                    listOf(side to (side + 3) % 4, next to next).all { (corner, along) ->
                        val inner = if (along % 2 == 0) card.x[corner] else card.y[corner]
                        val outer = if (along % 2 == 0) fitted.x[corner] else fitted.y[corner]
                        abs(outer - inner) >= MIN_BAND &&
                            sampledCoverage(fitted, along, min(inner, outer) + 2f, max(inner, outer) - 2f) >= BAND_SUPPORT
                    }
            }
        }
        .maxByOrNull { it.score }

    /**
     * Portraits and panels printed on a card have edges as clean as its own, but are far smaller
     * than a card held to the guide. Only weighs outlines against each other.
     */
    private fun smallness(outline: Outline): Float {
        val guide = ScanGuide.card(width.toFloat() / height, outline.orientation())
        return (SMALL_SHARE - outline.area() / (guide.width * guide.height * width * height)).coerceAtLeast(0f) * 0.5f
    }

    private fun liesOn(card: Outline, sheet: Outline): Boolean =
        card.area() in sheet.area() * MIN_NESTED_SHARE..sheet.area() * MAX_NESTED_SHARE &&
            isInside(card.toQuad(width, height), sheet.toQuad(width, height))

    /**
     * How well the photo supports [quad] as a card, on the scale of [find]: 0 when it is not shaped
     * like one, null when it is but cannot be judged here (a close-up that fills the photo, or a
     * card at its edge), so the caller does not mistake "unknown" for "wrong".
     */
    fun score(quad: DocumentCornerQuad): Float? {
        val outline = Outline.of(quad, width, height)
        if (!outline.isInside(width, height) || !isJudgeable(outline)) {
            return if (ratioOf(quad) in DocumentQuadPolicy.CARD_RATIOS) null else 0f
        }
        return rate(outline, MAX_SCORED_CENTRE_OFFSET)
    }

    private fun rate(outline: Outline, maxCentreOffset: Float): Float {
        val shape = shapeScore(outline, maxCentreOffset)
        if (shape < 0f) return 0f
        val edges = edgeScore(outline) { side, from, to -> sampledCoverage(outline, side, from, to) }
        return if (edges == NO_SUPPORT) 0f else combined(shape + edges, outline).coerceAtLeast(0f)
    }

    /**
     * Close to 85.6 x 54 mm. Sheets of paper (1.41 or 1.29 to 1) are not, though they score well;
     * neither are cards of other formats, which is why this only decides when to stop looking.
     */
    fun isId1Shaped(quad: DocumentCornerQuad): Boolean =
        abs(ratioOf(quad) - DocumentQuadPolicy.ID_CARD_ASPECT_RATIO) <= ID1_RATIO_TOLERANCE

    /** Long / short side in pixels, 0 for a degenerate outline. */
    private fun ratioOf(quad: DocumentCornerQuad): Float {
        val outline = Outline.of(quad, width, height)
        val across = (outline.side(0) + outline.side(2)) / 2f
        val down = (outline.side(1) + outline.side(3)) / 2f
        return if (min(across, down) < 1f) 0f else max(across, down) / min(across, down)
    }

    private fun isJudgeable(outline: Outline): Boolean {
        val area = outline.area() / (width * height)
        return area < MAX_AREA && outline.centreOffset(width, height) <= MAX_SCORED_CENTRE_OFFSET
    }

    /**
     * The search works on whole cells and degrees. This fits each side to where its edge is
     * strongest across the line, which places the corners within a fraction of a cell.
     */
    private fun refined(outline: Outline): Outline {
        val middles = FloatArray(4)
        val slopes = FloatArray(4)
        for (side in 0 until 4) {
            val horizontal = side % 2 == 0
            val positions = if (horizontal) outline.x else outline.y
            val crossings = if (horizontal) outline.y else outline.x
            val next = (side + 1) % 4
            val start = positions[side]
            val run = positions[next] - start
            val slope = (crossings[next] - crossings[side]) / run
            val along = FloatArray(REFINE_SAMPLES)
            val offsets = FloatArray(REFINE_SAMPLES)
            var count = 0
            for (index in 0 until REFINE_SAMPLES) {
                val position = start + run * (0.06f + 0.88f * index / (REFINE_SAMPLES - 1))
                val crossing = crossings[side] + (position - start) * slope
                val offset = strongestOffset(horizontal, position.roundToInt(), crossing)
                if (offset.isNaN()) continue
                along[count] = position
                offsets[count++] = offset
            }
            var middle = crossings[side] - start * slope
            var lean = slope
            if (count >= REFINE_SAMPLES / 2) {
                val median = offsets.copyOf(count).apply { sort() }[count / 2]
                var n = 0
                var sumP = 0f
                var sumO = 0f
                var sumPP = 0f
                var sumPO = 0f
                val origin = start + run / 2f
                for (index in 0 until count) {
                    if (abs(offsets[index] - median) > REFINE_AGREEMENT) continue
                    val position = along[index] - origin
                    n++
                    sumP += position
                    sumO += offsets[index]
                    sumPP += position * position
                    sumPO += position * offsets[index]
                }
                val spread = n * sumPP - sumP * sumP
                if (n >= REFINE_SAMPLES / 2 && spread > 1f) {
                    val turn = (n * sumPO - sumP * sumO) / spread
                    val shift = (sumO - turn * sumP) / n
                    lean += turn
                    middle += shift - turn * origin
                }
            }
            middles[side] = middle
            slopes[side] = lean
        }
        val result = Outline()
        for (corner in 0 until 4) {
            // Corner n lies on sides n - 1 and n; one of them is a row (y = m + x s), the other a column.
            val first = (corner + 3) % 4
            val row = if (corner % 2 == 0) corner else first
            val column = if (corner % 2 == 0) first else corner
            val y = (middles[row] + middles[column] * slopes[row]) / (1f - slopes[row] * slopes[column])
            result.y[corner] = y
            result.x[corner] = middles[column] + y * slopes[column]
        }
        return if (result.isInside(width, height)) result else outline
    }

    /** Signed distance from [crossing] to the centre of the strongest edge near it, or NaN. */
    private fun strongestOffset(horizontal: Boolean, position: Int, crossing: Float): Float {
        val across = if (horizontal) height else width
        val limit = if (horizontal) width else height
        val base = crossing.roundToInt()
        if (position !in 0 until limit || base < REFINE_REACH + 2 || base >= across - REFINE_REACH - 2) return Float.NaN
        var peak = 0f
        var peakAt = 0
        val around = FloatArray(REFINE_REACH * 2 + 1)
        for (offset in -REFINE_REACH..REFINE_REACH) {
            val value = stepAcross(horizontal, position, base + offset)
            around[offset + REFINE_REACH] = value
            if (value > peak) {
                peak = value
                peakAt = offset
            }
        }
        if (peak < MIN_EDGE) return Float.NaN
        // Parabola through the peak and its neighbours.
        val before = if (peakAt > -REFINE_REACH) around[peakAt + REFINE_REACH - 1] else peak
        val after = if (peakAt < REFINE_REACH) around[peakAt + REFINE_REACH + 1] else peak
        val bend = before - 2f * peak + after
        val part = if (bend < -0.01f) ((before - after) / (2f * bend)).coerceIn(-0.5f, 0.5f) else 0f
        return base + peakAt + part - crossing
    }

    private fun stepAcross(horizontal: Boolean, position: Int, crossing: Int): Float {
        val stride = if (horizontal) width else 1
        val index = if (horizontal) crossing * width + position else position * width + crossing
        var most = 0f
        for (channel in channels) {
            val step = abs(channel[index + stride] - channel[index - stride])
            if (step > most) most = step
        }
        return most
    }

    private fun combined(score: Float, outline: Outline): Float = score * 0.7f + borderScore(outline) * 0.3f

    /** Card proportions, symmetry and position, or -1 for a shape that cannot be a card. */
    private fun shapeScore(outline: Outline, maxCentreOffset: Float): Float {
        val top = outline.side(0)
        val right = outline.side(1)
        val bottom = outline.side(2)
        val left = outline.side(3)
        if (min(min(top, bottom), min(left, right)) < MIN_SIDE) return -1f
        val across = (top + bottom) / 2f
        val down = (left + right) / 2f
        val area = across * down / (width * height)
        if (area <= MIN_AREA || area >= MAX_AREA) return -1f
        val ratio = max(across, down) / min(across, down)
        val ratioFit = DocumentQuadPolicy.cardRatioScore(ratio)
        if (ratioFit <= 0f) return -1f
        val balance = min(top, bottom) / max(top, bottom) * (min(left, right) / max(left, right))
        if (balance < MIN_BALANCE) return -1f
        val centre = outline.centreOffset(width, height)
        if (centre > maxCentreOffset) return -1f
        return ratioFit * 0.27f +
            ((balance - 0.70f) / 0.25f).coerceIn(0f, 1f) * 0.15f +
            (1f - centre / MAX_CENTRE_OFFSET).coerceAtLeast(0f) * 0.08f
    }

    /**
     * Edge support along the sides minus support that carries on past the corners, or
     * [NO_SUPPORT] when a side has too little. [coverage] gives the supported share of a side's line between two
     * positions (x for the top and bottom, y for the left and right), or a negative value outside
     * the photo.
     */
    private fun edgeScore(outline: Outline, coverage: Coverage): Float {
        var weakest = 1f
        var total = 0f
        var beyond = 0f
        for (side in 0 until 4) {
            val positions = if (side % 2 == 0) outline.x else outline.y
            val first = min(positions[side], positions[(side + 1) % 4])
            val last = max(positions[side], positions[(side + 1) % 4])
            val support = coverage.of(side, first + CORNER_GAP, last - CORNER_GAP)
            if (support < MIN_SIDE_SUPPORT) return NO_SUPPORT
            weakest = min(weakest, support)
            total += support
            val reach = max(MIN_REACH, outline.side(side) * REACH_SHARE)
            for (extension in 0 until 2) {
                val value = if (extension == 0) {
                    coverage.of(side, first - EXTENSION_GAP - reach, first - EXTENSION_GAP)
                } else {
                    coverage.of(side, last + EXTENSION_GAP, last + EXTENSION_GAP + reach)
                }
                beyond += if (value < 0f) 0.5f else ((value - 0.35f) / 0.5f).coerceIn(0f, 1f)
            }
        }
        return weakest * 0.30f + total / 4f * 0.20f - beyond / 8f * 0.60f
    }

    /** Share of samples just inside each side that have that side's usual colour. */
    private fun borderScore(outline: Outline): Float {
        val centreX = outline.x.sum() / 4f
        val centreY = outline.y.sum() / 4f
        val values = FloatArray(BORDER_SAMPLES)
        val sorted = FloatArray(BORDER_SAMPLES)
        var total = 0f
        var weakest = 1f
        for (side in 0 until 4) {
            val startX = outline.x[side]
            val startY = outline.y[side]
            val deltaX = outline.x[(side + 1) % 4] - startX
            val deltaY = outline.y[(side + 1) % 4] - startY
            val length = hypot(deltaX, deltaY)
            var normalX = -deltaY / length
            var normalY = deltaX / length
            val inward = sign((centreX - startX) * normalX + (centreY - startY) * normalY)
            normalX *= inward
            normalY *= inward
            val plain = BooleanArray(BORDER_SAMPLES) { true }
            for (depth in BORDER_DEPTHS) for (channel in channels) {
                for (index in 0 until BORDER_SAMPLES) {
                    val t = 0.07f + 0.86f * index / (BORDER_SAMPLES - 1)
                    val x = (startX + deltaX * t + normalX * depth).roundToInt().coerceIn(0, width - 1)
                    val y = (startY + deltaY * t + normalY * depth).roundToInt().coerceIn(0, height - 1)
                    values[index] = channel[y * width + x]
                }
                values.copyInto(sorted)
                sorted.sort()
                val median = (sorted[BORDER_SAMPLES / 2 - 1] + sorted[BORDER_SAMPLES / 2]) / 2f
                for (index in 0 until BORDER_SAMPLES) {
                    if (abs(values[index] - median) > BORDER_TOLERANCE) plain[index] = false
                }
            }
            val share = plain.count { it }.toFloat() / BORDER_SAMPLES
            total += share
            weakest = min(weakest, share)
        }
        return total / 4f * 0.6f + weakest * 0.4f
    }

    private fun interface Coverage {
        fun of(side: Int, from: Float, to: Float): Float
    }

    private fun sampledCoverage(outline: Outline, side: Int, from: Float, to: Float): Float {
        val horizontal = side % 2 == 0
        val next = (side + 1) % 4
        val positions = if (horizontal) outline.x else outline.y
        val crossings = if (horizontal) outline.y else outline.x
        val run = positions[next] - positions[side]
        if (abs(run) < 1f || to <= from) return -1f
        val slope = (crossings[next] - crossings[side]) / run
        val strength = if (horizontal) rows else columns
        val along = if (horizontal) width else height
        val across = if (horizontal) height else width
        val count = max(3, ((to - from) / STEP).toInt())
        var inside = 0
        var hits = 0
        for (index in 0 until count) {
            val position = from + (to - from) * index / (count - 1)
            val a = position.roundToInt()
            val c = (crossings[side] + (position - positions[side]) * slope).roundToInt()
            if (a < 2 || a >= along - 2 || c < 2 || c >= across - 2) continue
            inside++
            if (strength[c * along + a] >= MIN_EDGE) hits++
        }
        return if (inside < count * 0.9f) -1f else hits.toFloat() / count
    }

    /** A long edge: `middle + (position - along / 2) * slope` across, with its supported samples. */
    private class EdgeLine(val middle: Float, val slope: Float, private val supported: IntArray) {
        fun coverage(from: Float, to: Float): Float {
            val last = supported.size - 1
            val outside = max(0f, -from) + max(0f, to - last * STEP)
            if (outside > (to - from) * 0.1f) return -1f
            val start = (from / STEP).roundToInt().coerceIn(0, last)
            val end = (to / STEP).roundToInt().coerceIn(0, last)
            return if (end - start < 3) -1f else (supported[end] - supported[start]).toFloat() / (end - start)
        }
    }

    /**
     * The strongest long edges in [strength] (rows of [along] cells, [across] of them), in order.
     * An accepted line uses up its edge cells, so one ruled line cannot fill the list at a dozen
     * slightly different angles and crowd out a faint card edge.
     */
    private fun edgeLines(strength: FloatArray, along: Int, across: Int): List<EdgeLine> {
        val samples = (along + STEP - 1) / STEP
        val windows = WINDOW_SHARES.map { (samples * it).toInt() }
        if (windows.first() < 4) return emptyList()
        val slopes = FloatArray(ANGLES) { tan(Math.toRadians((it - ANGLES / 2).toDouble())).toFloat() }
        val offsets = Array(ANGLES) { angle -> IntArray(samples) { ((it * STEP - along / 2f) * slopes[angle]).roundToInt() } }
        val supported = IntArray(samples + 1)

        val scores = ArrayList<Candidate>()
        for (angle in 0 until ANGLES) {
            val offset = offsets[angle]
            for (middle in 0 until across) {
                // A quick look at every fourth sample skips lines with too little edge to qualify.
                var glimpse = 0
                var probe = 0
                while (probe < samples) {
                    val c = middle + offset[probe]
                    if (c >= 2 && c < across - 2 && strength[c * along + probe * STEP] >= MIN_EDGE) glimpse++
                    probe += GLIMPSE_STEP
                }
                if (glimpse * GLIMPSE_STEP < windows[0] * MIN_GLIMPSE) continue
                var strengthTotal = 0f
                var count = 0
                for (index in 0 until samples) {
                    val c = middle + offset[index]
                    if (c >= 2 && c < across - 2) {
                        val value = strength[c * along + index * STEP]
                        if (value >= MIN_EDGE) count++
                        strengthTotal += if (value < 40f) value else 40f
                    }
                    supported[index + 1] = count
                }
                if (supported[samples] < windows.first() * WINDOW_SUPPORT) continue
                var best = 0f
                for (window in windows) {
                    val share = longestShare(supported, window)
                    if (share >= WINDOW_SUPPORT) best = max(best, window.toFloat() / samples + 0.2f * share)
                }
                if (best > 0f) scores += Candidate(best + 0.3f * strengthTotal / samples / 40f, angle, middle)
            }
        }
        scores.sortByDescending { it.score }

        val used = BooleanArray(along * across)
        val lines = ArrayList<EdgeLine>(MAX_LINES)
        val fresh = IntArray(samples + 1)
        for (candidate in scores.take(MAX_CANDIDATES)) {
            val offset = offsets[candidate.angle]
            for (index in 0 until samples) {
                val c = candidate.middle + offset[index]
                val hit = c in 2 until across - 2 && strength[c * along + index * STEP] >= MIN_EDGE
                supported[index + 1] = supported[index] + if (hit) 1 else 0
                fresh[index + 1] = fresh[index] + if (hit && !used[c * along + index * STEP]) 1 else 0
            }
            if (longestShare(fresh, windows.first()) < MIN_FRESH_SUPPORT) continue
            lines += EdgeLine(candidate.middle.toFloat(), slopes[candidate.angle], supported.copyOf())
            for (index in 0 until samples) {
                if (supported[index + 1] == supported[index]) continue
                val c = candidate.middle + offset[index]
                for (near in max(0, c - USED_RADIUS)..min(across - 1, c + USED_RADIUS)) used[near * along + index * STEP] = true
            }
            if (lines.size >= MAX_LINES) break
        }
        return lines.sortedBy { it.middle }
    }

    private class Candidate(val score: Float, val angle: Int, val middle: Int)

    private fun longestShare(supported: IntArray, window: Int): Float {
        var most = 0
        for (end in window until supported.size) {
            val count = supported[end] - supported[end - window]
            if (count > most) most = count
        }
        return most.toFloat() / window
    }

    private fun smoothedChannels(grid: PixelGrid): Array<FloatArray> {
        val size = width * height
        val luma = FloatArray(size)
        val warm = FloatArray(size)
        val cool = FloatArray(size)
        val pixels = grid.pixels
        for (index in 0 until size) {
            val color = pixels[index]
            val red = ((color shr 16) and 0xFF).toFloat()
            val green = ((color shr 8) and 0xFF).toFloat()
            val blue = (color and 0xFF).toFloat()
            val value = 0.299f * red + 0.587f * green + 0.114f * blue
            luma[index] = value
            warm[index] = red - value
            cool[index] = (blue - value) * 0.8f
        }
        val scratch = FloatArray(size)
        boxBlur(luma, scratch)
        boxBlur(warm, scratch)
        boxBlur(cool, scratch)
        return arrayOf(luma, warm, cool)
    }

    /** 3 x 3 mean in place, one direction at a time; border cells repeat. Plain loops: this runs on live frames. */
    private fun boxBlur(values: FloatArray, scratch: FloatArray) {
        val w = width
        val h = height
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val left = if (x > 0) values[row + x - 1] else values[row]
                val right = if (x < w - 1) values[row + x + 1] else values[row + w - 1]
                scratch[row + x] = left + values[row + x] + right
            }
        }
        for (y in 0 until h) {
            val row = y * w
            val above = if (y > 0) row - w else row
            val below = if (y < h - 1) row + w else row
            for (x in 0 until w) values[row + x] = (scratch[above + x] + scratch[row + x] + scratch[below + x]) / 9f
        }
    }

    /** Laid out with the line direction as the fast axis: `[across * along + position]`. */
    private fun edgeStrength(horizontal: Boolean): FloatArray {
        val along = if (horizontal) width else height
        val across = if (horizontal) height else width
        // Distance in the source between neighbours along the line, and across it.
        val alongStride = if (horizontal) 1 else width
        val acrossStride = if (horizontal) width else 1
        val raw = FloatArray(along * across)
        for (channel in channels) {
            for (c in 2 until across - 2) {
                var source = c * acrossStride
                var index = c * along
                for (a in 0 until along) {
                    var step = (
                        channel[source + acrossStride] + channel[source + 2 * acrossStride] -
                            channel[source - acrossStride] - channel[source - 2 * acrossStride]
                        ) / 2f
                    if (step < 0f) step = -step
                    if (step > raw[index]) raw[index] = step
                    source += alongStride
                    index++
                }
            }
        }
        // Maximum within one cell across, in place: only the row above needs its old values kept.
        val above = FloatArray(along)
        for (c in 1 until across - 1) {
            val row = c * along
            for (a in 0 until along) {
                val value = raw[row + a]
                var most = value
                if (above[a] > most) most = above[a]
                if (raw[row + along + a] > most) most = raw[row + along + a]
                raw[row + a] = most
                above[a] = value
            }
        }
        return raw
    }

    /** Corners in pixels: top left, top right, bottom right, bottom left. */
    private class Outline(
        val x: FloatArray = FloatArray(4),
        val y: FloatArray = FloatArray(4),
        val score: Float = 0f,
    ) {
        fun set(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            x[0] = x0; y[0] = y0
            x[1] = x1; y[1] = y1
            x[2] = x2; y[2] = y2
            x[3] = x3; y[3] = y3
        }

        fun copy(score: Float) = Outline(x.copyOf(), y.copyOf(), score)

        fun side(index: Int): Float {
            val next = (index + 1) % 4
            return hypot(x[next] - x[index], y[next] - y[index])
        }

        fun area(): Float = (side(0) + side(2)) / 2f * ((side(1) + side(3)) / 2f)

        fun orientation(): CardOrientation =
            if (side(0) + side(2) >= side(1) + side(3)) CardOrientation.LANDSCAPE else CardOrientation.PORTRAIT

        fun centreOffset(width: Int, height: Int): Float = max(
            abs((x[0] + x[1] + x[2] + x[3]) / 4f / width - 0.5f),
            abs((y[0] + y[1] + y[2] + y[3]) / 4f / height - 0.5f),
        )

        fun isInside(width: Int, height: Int): Boolean {
            for (index in 0 until 4) {
                if (x[index] <= 2f || x[index] >= width - 3f || y[index] <= 2f || y[index] >= height - 3f) return false
            }
            return x[1] > x[0] && x[2] > x[3] && y[3] > y[0] && y[2] > y[1]
        }

        fun toQuad(width: Int, height: Int): DocumentCornerQuad {
            // A cell index means the cell's centre.
            fun point(index: Int) = NormalizedPoint(
                ((x[index] + 0.5f) / width).coerceIn(0f, 1f),
                ((y[index] + 0.5f) / height).coerceIn(0f, 1f),
            )
            return DocumentCornerQuad(point(0), point(1), point(2), point(3))
        }

        companion object {
            /** [quad] in cells, turned so that the first side is the one nearest to level. */
            fun of(quad: DocumentCornerQuad, width: Int, height: Int): Outline {
                val corners = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
                val x = FloatArray(4) { corners[it].x * width - 0.5f }
                val y = FloatArray(4) { corners[it].y * height - 0.5f }
                val start = (0 until 4).maxBy { index ->
                    val next = (index + 1) % 4
                    (x[next] - x[index]) / max(1f, hypot(x[next] - x[index], y[next] - y[index]))
                }
                return Outline(FloatArray(4) { x[(start + it) % 4] }, FloatArray(4) { y[(start + it) % 4] })
            }
        }
    }

    companion object {
        /** Long side of the grid the distances below are tuned for. */
        const val LONG_SIDE = 400

        /** Below this the edges could be a lined or printed sheet rather than a card. */
        const val MIN_CARD_SCORE = 0.70f
        /** An outline this good needs no second opinion. */
        const val CLEAR_CARD_SCORE = 0.85f
        private const val SAME_CARD_DISTANCE = 0.015f
        /** What a card covers of the sheet it lies on; less is a panel on it, more its border. */
        private const val MIN_NESTED_SHARE = 0.20f
        private const val MAX_NESTED_SHARE = 0.70f
        /** Share of the guide's area below which an outline counts as small. */
        private const val SMALL_SHARE = 0.45f
        private const val NESTED_ALLOWANCE = 0.08f

        private const val STEP = 2
        /** Degrees either side of level: -14..14. */
        private const val ANGLES = 29
        private const val MIN_EDGE = 6f
        private const val MAX_LINES = 44
        private const val MAX_CANDIDATES = 6_000
        private const val SHORTLIST = 200
        private const val BAND_ALLOWANCE = 0.06f
        private const val BAND_SUPPORT = 0.9f
        /** Cells: narrowest band, and how far apart the shared corners of two outlines may be. */
        private const val MIN_BAND = 8f
        private const val SAME_CORNER = 4f
        private const val USED_RADIUS = 2
        private val WINDOW_SHARES = floatArrayOf(0.22f, 0.35f, 0.50f)
        private const val WINDOW_SUPPORT = 0.80f
        private const val MIN_FRESH_SUPPORT = 0.70f
        private const val GLIMPSE_STEP = 4
        private const val MIN_GLIMPSE = 0.60f

        private const val MIN_SIDE = 20f
        private const val MIN_SIDE_GAP = 0.12f
        private const val MIN_AREA = 0.07f
        private const val MAX_AREA = 0.80f
        /** Between the middles of the lines, so wider than the corner-to-corner range. */
        private const val MIN_ROUGH_RATIO = 1.08f
        private const val MAX_ROUGH_RATIO = 2.25f
        private const val MIN_BALANCE = 0.68f
        private const val MAX_CENTRE_OFFSET = 0.20f
        private const val MAX_SCORED_CENTRE_OFFSET = 0.25f
        private const val MIN_SIDE_SUPPORT = 0.60f
        /** Returned for "not enough edge"; real scores are above -1. */
        private const val NO_SUPPORT = -10f
        private const val ID1_RATIO_TOLERANCE = 0.11f
        private const val REFINE_SAMPLES = 40
        private const val REFINE_REACH = 3
        private const val REFINE_AGREEMENT = 1.25f
        private const val CORNER_GAP = 3f
        private const val EXTENSION_GAP = 5f
        private const val MIN_REACH = 12f
        private const val REACH_SHARE = 0.16f

        private const val BORDER_SAMPLES = 28
        private val BORDER_DEPTHS = floatArrayOf(4f, 7f)
        private const val BORDER_TOLERANCE = 11f
    }
}
