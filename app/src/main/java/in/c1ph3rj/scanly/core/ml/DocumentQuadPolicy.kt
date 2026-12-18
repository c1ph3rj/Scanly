package `in`.c1ph3rj.scanly.core.ml

import kotlin.math.hypot

object DocumentQuadPolicy {
    /** Loose near-full-frame boxes usually overshoot the page onto desks/keyboards. */
    private const val MAX_AREA = 0.82f
    /**
     * Live width/height band, measured in pixel-proportional space. The old normalized band
     * 0.35..1.90 meant true 0.26..1.43 in a 3:4 frame and 0.47..2.53 in a 4:3 frame; this is
     * their union, so landscape ID cards (~1.59) now pass in portrait frames too.
     */
    private const val MIN_ASPECT_RATIO = 0.25f
    private const val MAX_ASPECT_RATIO = 2.6f
    private const val MIN_FRAME_MARGIN = 0.0125f
    /** Soft preference: mid-size pages score higher than huge loose overlays. */
    private const val PREFERRED_AREA_SOFT_MAX = 0.58f
    private const val AREA_PENALTY_START = 0.62f

    // Still-image / import processing: accept near-full-frame gallery scans, ID cards,
    // and other wide documents that live capture would reject. No frame margin: the decoders
    // clamp corners to [0, 1], so a page touching the image border has corners exactly on it.
    private const val STILL_MIN_AREA = 0.03f
    private const val STILL_MAX_AREA = 0.999f
    private const val STILL_MIN_GEOMETRY_QUALITY = 0.28f
    /**
     * Orientation-agnostic long/short limit in pixel space. The old normalized limit 3.2 meant
     * up to ~4.27 in 3:4 / 4:3 frames (cards under perspective, receipts); 4.3 keeps all of it.
     */
    private const val STILL_MAX_LONG_SHORT_RATIO = 4.3f

    /**
     * @param frameAspectRatio width / height of the image the quad is normalized against
     *   (e.g. 0.75 for a 480x640 portrait analysis frame). Defaults to 1 (square space).
     */
    fun isCaptureReady(
        quad: DocumentCornerQuad,
        frameAspectRatio: Float = 1f,
        rules: LiveQuadRules = LiveQuadRules.Default,
    ): Boolean {
        val area = quad.area()
        val aspectRatio = quad.estimatedAspectRatio(frameAspectRatio)
        return quad.isValid() &&
            quad.isConvex() &&
            hasFrameMargin(quad, MIN_FRAME_MARGIN) &&
            area in rules.minArea..rules.maxArea &&
            aspectRatio in MIN_ASPECT_RATIO..MAX_ASPECT_RATIO &&
            (rules.longShortRatio == null || normalizedAspectRatio(aspectRatio) in rules.longShortRatio) &&
            (rules.maxCentreOffset == null || centreOffset(quad) <= rules.maxCentreOffset) &&
            qualityScore(quad, frameAspectRatio) >= rules.minQuality
    }

    /**
     * How well [quad] matches an ID card centred in the frame: 1 for a centred ID-1 card
     * (85.6 x 54 mm), a little less for other card formats, falling towards 0 as it drifts off
     * centre or stops looking like a card.
     */
    fun idCardGuideFitScore(quad: DocumentCornerQuad, frameAspectRatio: Float = 1f): Float {
        if (!quad.isValid() || !quad.isConvex()) return 0f
        val centreScore = (1f - (centreOffset(quad) / ID_CARD_FIT_CENTRE_RANGE)).coerceIn(0f, 1f)
        val ratio = normalizedAspectRatio(quad.estimatedAspectRatio(frameAspectRatio))
        val ratioScore = cardRatioScore(ratio)
        val geometry = qualityScore(quad, frameAspectRatio)
        return ((centreScore * 0.42f) + (ratioScore * 0.34f) + (geometry * 0.24f)).coerceIn(0f, 1f)
    }

    internal fun isCardShape(quad: DocumentCornerQuad, aspect: Float): Boolean =
        normalizedAspectRatio(quad.estimatedAspectRatio(aspect)) in CARD_RATIOS &&
            centreOffset(quad) <= 0.18f

    /**
     * How usual a long/short side [ratio] is for a card: 1 for ID-1, [OTHER_CARD_RATIO_SCORE] at
     * the ends of the real formats (event badges at 1.25, long licences at 1.9), 0 outside
     * [CARD_RATIOS]. Only a tie-breaker: which outline is the card is for its edges to say.
     */
    internal fun cardRatioScore(ratio: Float): Float {
        val squarer = ratio < ID_CARD_ASPECT_RATIO
        val formatEnd = if (squarer) SQUAREST_CARD else LONGEST_CARD
        val bandEnd = if (squarer) CARD_RATIOS.start else CARD_RATIOS.endInclusive
        val toFormatEnd = (ratio - ID_CARD_ASPECT_RATIO) / (formatEnd - ID_CARD_ASPECT_RATIO)
        if (toFormatEnd <= 1f) return 1f - toFormatEnd * (1f - OTHER_CARD_RATIO_SCORE)
        return (OTHER_CARD_RATIO_SCORE * (bandEnd - ratio) / (bandEnd - formatEnd)).coerceAtLeast(0f)
    }

    /** Largest of the x / y distances between the quad's centroid and the frame centre. */
    internal fun centreOffset(quad: DocumentCornerQuad): Float {
        val points = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
        val centreX = points.sumOf { it.x.toDouble() }.toFloat() / points.size
        val centreY = points.sumOf { it.y.toDouble() }.toFloat() / points.size
        return maxOf(kotlin.math.abs(centreX - 0.5f), kotlin.math.abs(centreY - 0.5f))
    }

    /** ISO/IEC 7810 ID-1: 85.60 x 53.98 mm. */
    const val ID_CARD_ASPECT_RATIO = 85.60f / 53.98f
    private const val ID_CARD_FIT_CENTRE_RANGE = 0.25f

    /**
     * Long/short side ratios accepted for a card. Real ones run from about 1.25 (badges) over
     * 1.42 (ID-2) and 1.47 (CR100) to 1.9; the rest is room for a tilted camera. Squares stay out.
     */
    val CARD_RATIOS: ClosedFloatingPointRange<Float> = 1.14f..2.10f
    private const val SQUAREST_CARD = 1.25f
    private const val LONGEST_CARD = 1.90f
    private const val OTHER_CARD_RATIO_SCORE = 0.80f

    /**
     * Offline still-image readiness used for capture finalize and gallery import.
     * Mirrors what Model Benchmark shows (raw model quads) more closely than live
     * capture rules — wide ID/RC cards and border-touching photos stay usable.
     */
    fun isStillProcessReady(quad: DocumentCornerQuad, frameAspectRatio: Float = 1f): Boolean {
        val area = quad.area()
        // Normalize so landscape cards (~1.6) and tall pages (~0.6) share one band.
        val longShortRatio = normalizedAspectRatio(quad.estimatedAspectRatio(frameAspectRatio))
        return quad.isValid() &&
            quad.isConvex() &&
            area in STILL_MIN_AREA..STILL_MAX_AREA &&
            longShortRatio in 1f..STILL_MAX_LONG_SHORT_RATIO &&
            qualityScore(quad, frameAspectRatio) >= STILL_MIN_GEOMETRY_QUALITY
    }

    fun isReady(
        quad: DocumentCornerQuad,
        readiness: QuadReadiness,
        frameAspectRatio: Float = 1f,
        liveRules: LiveQuadRules = LiveQuadRules.Default,
    ): Boolean = when (readiness) {
        QuadReadiness.LIVE_CAPTURE -> isCaptureReady(quad, frameAspectRatio, liveRules)
        QuadReadiness.STILL_PROCESS -> isStillProcessReady(quad, frameAspectRatio)
    }

    /**
     * Rotation-independent quality estimate. A good document quad has similarly
     * sized opposite edges and diagonals, while still allowing normal perspective.
     * Lengths and angles are measured with x scaled by [frameAspectRatio] so a rotated
     * rectangle in a non-square frame is not mistaken for a parallelogram.
     */
    fun qualityScore(quad: DocumentCornerQuad, frameAspectRatio: Float = 1f): Float {
        if (!quad.isValid() || !quad.isConvex()) return 0f
        val xScale = sanitizeFrameAspectRatio(frameAspectRatio)
        val top = distance(quad.topLeft, quad.topRight, xScale)
        val right = distance(quad.topRight, quad.bottomRight, xScale)
        val bottom = distance(quad.bottomLeft, quad.bottomRight, xScale)
        val left = distance(quad.topLeft, quad.bottomLeft, xScale)
        val firstDiagonal = distance(quad.topLeft, quad.bottomRight, xScale)
        val secondDiagonal = distance(quad.topRight, quad.bottomLeft, xScale)
        val oppositeEdgeBalance = (balance(top, bottom) + balance(left, right)) / 2f
        val diagonalBalance = balance(firstDiagonal, secondDiagonal)
        val minimumCornerQuality = minimumCornerSine(quad, xScale)
        return (
            (oppositeEdgeBalance * 0.50f) +
                (diagonalBalance * 0.25f) +
                (minimumCornerQuality * 0.25f)
            ).coerceIn(0f, 1f)
    }

    fun selectionScore(result: CornerDetectionResult): Float {
        val quad = result.quad ?: return 0f
        val quality = qualityScore(quad, result.frameAspectRatio)
        val confidence = result.confidence.coerceIn(0f, 1f)
        // Prefer quads that still look like a page, not a loose grab of the whole desk.
        val areaFit = areaFitScore(quad.area())
        return (
            (quality * 0.68f) +
                (confidence * 0.18f) +
                (areaFit * 0.14f)
            ).coerceIn(0f, 1f)
    }

    /**
     * 1 for typical page sizes; soft falloff as the box fills most of the frame
     * (common failure mode when the detector includes keyboard/background).
     */
    internal fun areaFitScore(area: Float): Float = when {
        area <= PREFERRED_AREA_SOFT_MAX -> 1f
        area <= AREA_PENALTY_START -> 1f - ((area - PREFERRED_AREA_SOFT_MAX) /
            (AREA_PENALTY_START - PREFERRED_AREA_SOFT_MAX)) * 0.08f
        area <= MAX_AREA -> {
            val t = ((area - AREA_PENALTY_START) / (MAX_AREA - AREA_PENALTY_START)).coerceIn(0f, 1f)
            0.92f - t * 0.42f
        }
        else -> 0.35f
    }

    private fun hasFrameMargin(quad: DocumentCornerQuad, margin: Float): Boolean =
        quad.orderedPoints().all { (_, point) ->
            point.x in margin..(1f - margin) &&
                point.y in margin..(1f - margin)
        }

    private fun minimumCornerSine(quad: DocumentCornerQuad, xScale: Float): Float {
        val points = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
        return points.indices.minOf { index ->
            val previous = points[(index + points.size - 1) % points.size]
            val current = points[index]
            val next = points[(index + 1) % points.size]
            val firstX = (previous.x - current.x) * xScale
            val firstY = previous.y - current.y
            val secondX = (next.x - current.x) * xScale
            val secondY = next.y - current.y
            val denominator = hypot(firstX, firstY) * hypot(secondX, secondY)
            if (denominator <= 0f) 0f else kotlin.math.abs((firstX * secondY) - (firstY * secondX)) / denominator
        }.coerceIn(0f, 1f)
    }

    private fun balance(first: Float, second: Float): Float {
        val largest = maxOf(first, second)
        return if (largest <= 0f) 0f else minOf(first, second) / largest
    }

    private fun distance(first: NormalizedPoint, second: NormalizedPoint, xScale: Float): Float =
        hypot((first.x - second.x) * xScale, first.y - second.y)

    /** Treat portrait/landscape the same (width/height or height/width). */
    private fun normalizedAspectRatio(ratio: Float): Float {
        if (ratio <= 0f) return 0f
        return if (ratio >= 1f) ratio else 1f / ratio
    }
}

/**
 * Live-capture limits a scan mode can tighten or relax. [Default] is the general document flow.
 *
 * @property longShortRatio orientation-agnostic long/short side band (pixel space), or null for
 *   the general 0.25..2.6 width/height band only.
 * @property maxCentreOffset how far (normalized, per axis) the quad's centre may sit from the
 *   frame centre, or null for anywhere.
 */
data class LiveQuadRules(
    val minArea: Float = 0.12f,
    val maxArea: Float = 0.82f,
    val minQuality: Float = 0.58f,
    val longShortRatio: ClosedFloatingPointRange<Float>? = null,
    val maxCentreOffset: Float? = null,
) {
    companion object {
        val Default = LiveQuadRules()
    }
}

/** How strict document-quad acceptance is for a given detection path. */
enum class QuadReadiness {
    /** Live camera overlay / auto-capture — tighter geometry and frame margins. */
    LIVE_CAPTURE,
    /** Capture finalize + gallery import — keep usable near-full-frame warps. */
    STILL_PROCESS,
}
