package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

enum class CornerResolutionIssue {
    TWO_PAGES_AMBIGUOUS,
    MODELS_DISAGREE,
}

/** When the open-book gutter analysis runs. */
enum class BookAnalysis {
    /** Never: ID cards and other small, high-contrast subjects that it would cut in half. */
    OFF,
    /** Live frames only; saved pages trust the model corners. The general document flow. */
    LIVE_ONLY,
    /** Live frames and saved pages alike, so a trimmed book page stays trimmed once saved. */
    ALWAYS,
}

data class CornerResolution(
    val result: CornerDetectionResult,
    val issue: CornerResolutionIssue? = null,
)

@Singleton
class BookAwareCornerResolver @Inject constructor(
    private val detector: DocumentCornerDetector,
) {
    suspend fun detect(
        bitmap: Bitmap,
        selectedModel: DocumentCornerModel,
        readiness: QuadReadiness = QuadReadiness.LIVE_CAPTURE,
        bookAnalysis: BookAnalysis = BookAnalysis.LIVE_ONLY,
        liveRules: LiveQuadRules = LiveQuadRules.Default,
    ): CornerResolution {
        val startNanos = System.nanoTime()
        val resolution = resolve(bitmap, selectedModel, Policy(readiness, bookAnalysis, liveRules))
        val totalNanos = System.nanoTime() - startNanos
        val previousTiming = resolution.result.timing
        val resolverOverhead = (totalNanos - previousTiming.totalNanos).coerceAtLeast(0L)
        return resolution.copy(
            result = resolution.result.copy(
                timing = previousTiming.copy(
                    postprocessingNanos = previousTiming.postprocessingNanos + resolverOverhead,
                    totalNanos = totalNanos,
                ),
            ),
        )
    }

    private suspend fun resolve(
        bitmap: Bitmap,
        selectedModel: DocumentCornerModel,
        policy: Policy,
    ): CornerResolution {
        val models = resolveWithModels(bitmap, selectedModel, policy)
        // Only ID cards have a known shape to look for.
        return if (policy.bookAnalysis == BookAnalysis.OFF) preferCardEdges(bitmap, models, policy) else models
    }

    /**
     * The models are trained on pages, so with a card on a sheet of paper they tend to return the
     * sheet. Rates their result against the card's own edges and keeps whichever the photo
     * supports better; with no clear card outline the models' result stands.
     */
    private fun preferCardEdges(bitmap: Bitmap, models: CornerResolution, policy: Policy): CornerResolution {
        val finder = CardEdgeFinder(bitmap.toPixelGrid(CardEdgeFinder.LONG_SIDE))
        val modelQuad = models.result.quad
        // Card-shaped but too close or too near the edge to judge: trust the models.
        val modelScore = if (modelQuad == null) 0f else finder.score(modelQuad) ?: return models
        // Live frames skip the search while the models already sit on the card.
        if (policy.readiness == QuadReadiness.LIVE_CAPTURE && modelQuad != null &&
            modelScore >= CLEAR_CARD_SCORE && finder.isCardShaped(modelQuad)
        ) {
            return models
        }
        val match = finder.find() ?: return models
        if (match.score < MIN_CARD_EDGE_SCORE || match.score <= modelScore) return models
        // Both on the same card: nothing to gain.
        if (modelQuad != null && modelQuad.maxCornerDistance(match.quad) < SAME_CARD_DISTANCE) return models
        if (!match.quad.isValid() || !match.quad.isConvex() ||
            !DocumentQuadPolicy.isReady(match.quad, policy.readiness, bitmap.frameAspectRatio, policy.liveRules)
        ) {
            return models
        }
        // Auto-capture compares confidence with a threshold per model, which an edge score is not
        // on the scale of: a clear card passes, anything less keeps what the model said.
        val confidence = if (match.score >= CLEAR_CARD_SCORE) 1f else models.result.confidence
        return CornerResolution(models.result.copy(quad = match.quad, confidence = confidence))
    }

    private suspend fun resolveWithModels(
        bitmap: Bitmap,
        selectedModel: DocumentCornerModel,
        policy: Policy,
    ): CornerResolution {
        val readiness = policy.readiness
        // Saved pages must come out the same on every import; live frames favour speed.
        val reproducible = readiness == QuadReadiness.STILL_PROCESS
        // One luma read per frame, shared by the gutter analysis and the tightener of both models.
        val frame = FrameContext(bitmap, policy.bookAnalysis == BookAnalysis.ALWAYS)
        // The card is often sitting on a bigger sheet. Give the model the same target as
        // the camera guide, then map its corners back before any geometry or tracking checks.
        val guide = when (policy.bookAnalysis.takeIf { policy.guided }) {
            BookAnalysis.OFF -> ScanGuide.card(frame.aspectRatio)
            BookAnalysis.ALWAYS -> ScanGuide.book(frame.aspectRatio)
            BookAnalysis.LIVE_ONLY, null -> null
        }
        val focused = guide?.crop(bitmap) ?: bitmap
        val primaryRaw = try {
            val result = detectPrimary(focused, selectedModel, reproducible)
            // A corner against an artificial crop boundary may be a cut-off subject.
            // Retry on the original rather than saving the guide itself as an edge.
            if (guide == null) result else result.copy(quad = result.quad?.takeIf { quad ->
                quad.orderedPoints().all { (_, p) ->
                    (focused.width == bitmap.width || p.x in 0.015f..0.985f) &&
                        (focused.height == bitmap.height || p.y in 0.015f..0.985f)
                }
            }?.let {
                guide.toFrame(it, focused.width, focused.height, bitmap.width, bitmap.height)
            })
        } finally {
            if (focused !== bitmap) focused.recycle()
        }
        val primary = prepareCandidate(frame, primaryRaw, policy)
        val needsVerification = primary.result.quad == null ||
            (guide != null && guide.fit(primary.result.quad) < 0.68f) ||
            primary.refinement?.kind?.let { it != BookPageRefinementKind.NONE } == true ||
            primary.refinement?.evidence?.hasPossibleGutter() == true ||
            CornerCandidatePolicy.needsAccurateVerification(primary.result, readiness, policy.liveRules)
        // The guide only helps a saved photo when the subject clearly sits in it. The shutter also
        // works on an off-centre or tilted card, a landscape book or a whole spread; those keep the
        // general full-photo path, so they are never saved uncropped.
        if (needsVerification && guide != null && readiness == QuadReadiness.STILL_PROCESS) {
            return resolveWithModels(bitmap, selectedModel, policy.copy(guided = false))
        }
        // A full-frame pass also recovers upright cards and pages outside the guide.
        if (!needsVerification || (guide == null && primaryRaw.model == DocumentCornerModel.HIGH)) {
            return primary.toResolution()
        }

        val highRaw = runCatching { detector.detect(bitmap, DocumentCornerModel.HIGH, reproducible) }
            .getOrNull() ?: return primary.toResolution()
        val high = prepareCandidate(frame, highRaw, policy)
        val combinedTiming = primaryRaw.timing + highRaw.timing
        val chosen = choose(primary, high, policy)
        return chosen.copy(
            result = chosen.result.copy(
                inferenceTimeMillis = combinedTiming.inferenceMillis.toLong(),
                timing = combinedTiming,
            ),
        )
    }

    private suspend fun detectPrimary(
        bitmap: Bitmap,
        selectedModel: DocumentCornerModel,
        reproducible: Boolean,
    ) = runCatching { detector.detect(bitmap, selectedModel, reproducible) }
            .recoverCatching { error ->
                // Fall back to Accurate (YOLO-pose) for maximum compatibility.
                if (selectedModel == DocumentCornerModel.ACCURATE) throw error
                detector.detect(bitmap, DocumentCornerModel.ACCURATE, reproducible)
            }
            .getOrThrow()

    private fun prepareCandidate(
        frame: FrameContext,
        detected: CornerDetectionResult,
        policy: Policy,
    ): Candidate {
        val readiness = policy.readiness
        val rules = policy.liveRules
        // The resolver owns the bitmap, so its aspect is authoritative for every copy below.
        val aspect = frame.aspectRatio
        val raw = detected.copy(frameAspectRatio = aspect)
        val readyQuad = raw.quad?.takeIf {
            when (policy.bookAnalysis.takeIf { policy.guided }) {
                // A spread may touch the edge. Check live margins after trimming it.
                BookAnalysis.ALWAYS -> DocumentQuadPolicy.isStillProcessReady(it, aspect)
                BookAnalysis.OFF -> DocumentQuadPolicy.isReady(it, readiness, aspect, rules) &&
                    DocumentQuadPolicy.isCardShape(it, aspect)
                BookAnalysis.LIVE_ONLY, null -> DocumentQuadPolicy.isReady(it, readiness, aspect, rules)
            }
        }
            ?: return Candidate(raw.copy(quad = null), null)

        // Offline import/capture finalize should match Model Benchmark: trust model corners.
        // Book-page gutter analysis is for open-book frames and often wrecks ID/RC cards, so it
        // only runs on saved pages when the scan mode asks for it (Book).
        val analyzeBook = when (policy.bookAnalysis) {
            BookAnalysis.OFF -> false
            BookAnalysis.LIVE_ONLY -> readiness == QuadReadiness.LIVE_CAPTURE
            BookAnalysis.ALWAYS -> true
        }
        if (!analyzeBook) {
            return Candidate(raw.copy(quad = readyQuad), refinement = null)
        }

        val refinement = BookPageQuadAnalyzer.analyze(
            frame.grid, readyQuad, aspect, singlePage = policy.guided && policy.bookAnalysis == BookAnalysis.ALWAYS,
        )
        if (policy.bookAnalysis == BookAnalysis.ALWAYS) {
            FacingPageTrimmer.trim(frame.grid, readyQuad)
                ?.takeIf { DocumentQuadPolicy.isReady(it, readiness, aspect, rules) }
                ?.let { page ->
                    return Candidate(
                        raw.copy(quad = page),
                        refinement.copy(kind = BookPageRefinementKind.DOMINANT_PAGE, quad = page),
                    )
                }
        }
        val refinedQuad = refinement.quad ?: return Candidate(raw.copy(quad = null), refinement)
        // Snap oversize model boxes inward onto stronger page edges (keyboard/desk overshoot).
        val tightened = DocumentQuadTightener.refine(
            grid = frame.grid,
            quad = refinedQuad,
            boundarySupport = refinement.evidence.boundarySupport,
        ).takeIf { DocumentQuadPolicy.isReady(it, readiness, aspect, rules) }
            ?: refinedQuad.takeIf { DocumentQuadPolicy.isReady(it, readiness, aspect, rules) }
        val selected = tightened?.takeIf {
            !policy.guided || policy.bookAnalysis != BookAnalysis.ALWAYS ||
                // A wide shape with a seam is a spread; without one it is a landscape page.
                (DocumentQuadPolicy.centreOffset(it) <= 0.20f &&
                    (it.estimatedAspectRatio(aspect) <= 1.22f ||
                        refinement.kind == BookPageRefinementKind.NONE))
        }
        return Candidate(
            result = raw.copy(quad = selected),
            refinement = refinement,
        )
    }

    private fun choose(
        primary: Candidate,
        accurate: Candidate,
        policy: Policy,
    ): CornerResolution {
        val readiness = policy.readiness
        val analysis = policy.bookAnalysis.takeIf { policy.guided }
        val primaryQuad = primary.result.quad
        val accurateQuad = accurate.result.quad
        if (primaryQuad == null && accurateQuad == null) {
            val issue = if (
                primary.refinement?.kind == BookPageRefinementKind.AMBIGUOUS_TWO_PAGES ||
                accurate.refinement?.kind == BookPageRefinementKind.AMBIGUOUS_TWO_PAGES
            ) {
                CornerResolutionIssue.TWO_PAGES_AMBIGUOUS
            } else {
                null
            }
            return CornerResolution(primary.result.copy(quad = null), issue)
        }
        if (primaryQuad == null) return CornerResolution(accurate.result)
        if (accurateQuad == null) return CornerResolution(primary.result)

        val primaryScore = candidateScore(primary, analysis)
        val accurateScore = candidateScore(accurate, analysis)
        val candidatesDisagree =
            primaryQuad.maxCornerDistance(accurateQuad) >= MODEL_DISAGREEMENT_DISTANCE
        if (candidatesDisagree && abs(primaryScore - accurateScore) < MODEL_DISAGREEMENT_SCORE_MARGIN) {
            // Live capture: suppress ambiguous overlays. Still process: keep the better warp
            // so imports never lose a good detection (benchmark-equivalent behaviour).
            return if (readiness == QuadReadiness.STILL_PROCESS) {
                CornerResolution(
                    if (accurateScore >= primaryScore) accurate.result else primary.result,
                )
            } else {
                CornerResolution(
                    primary.result.copy(quad = null),
                    CornerResolutionIssue.MODELS_DISAGREE,
                )
            }
        }
        return CornerResolution(
            if (accurateScore >= primaryScore + ACCURATE_REPLACEMENT_MARGIN) {
                accurate.result
            } else {
                primary.result
            },
        )
    }

    private fun candidateScore(candidate: Candidate, analysis: BookAnalysis?): Float {
        val quad = candidate.result.quad ?: return 0f
        val aspect = candidate.result.frameAspectRatio
        val geometry = DocumentQuadPolicy.selectionScore(candidate.result)
        if (analysis == BookAnalysis.OFF) {
            return geometry * 0.30f + DocumentQuadPolicy.idCardGuideFitScore(quad, aspect) * 0.40f +
                ScanGuide.card(aspect).fit(quad) * 0.30f
        }
        if (analysis == BookAnalysis.ALWAYS) {
            return geometry * 0.50f + ScanGuide.book(aspect).fit(quad) * 0.40f +
                (candidate.refinement?.evidence?.boundarySupport ?: 0f) * 0.10f
        }
        val edgeSupport = candidate.refinement?.evidence?.boundarySupport ?: 0f
        return (
            (DocumentQuadPolicy.selectionScore(candidate.result) * 0.78f) +
                (edgeSupport.coerceIn(0f, 1f) * 0.22f)
            ).coerceIn(0f, 1f)
    }

    private fun Candidate.toResolution(): CornerResolution {
        val issue = if (refinement?.kind == BookPageRefinementKind.AMBIGUOUS_TWO_PAGES) {
            CornerResolutionIssue.TWO_PAGES_AMBIGUOUS
        } else {
            null
        }
        return CornerResolution(result, issue)
    }

    private fun BookPageVisualEvidence.hasPossibleGutter(): Boolean =
        strongestInteriorSupport >= POSSIBLE_GUTTER_SUPPORT &&
            strongestInteriorSupport >= medianInteriorSupport + POSSIBLE_GUTTER_PROMINENCE

    /** Per-frame data; the luma grid is only read when the live path needs it. */
    private class FrameContext(bitmap: Bitmap, boundGrid: Boolean) {
        val aspectRatio: Float = bitmap.frameAspectRatio
        val grid: LumaGrid by lazy(LazyThreadSafetyMode.NONE) {
            // Bound scratch memory and keep the gutter search radius meaningful on 12 MP stills.
            val scale = 960f / maxOf(bitmap.width, bitmap.height)
            if (!boundGrid || scale >= 1f) bitmap.toLumaGrid() else {
                val small = Bitmap.createScaledBitmap(
                    bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1), true,
                )
                try { small.toLumaGrid() } finally { small.recycle() }
            }
        }
    }

    private data class Policy(
        val readiness: QuadReadiness,
        val bookAnalysis: BookAnalysis,
        val liveRules: LiveQuadRules,
        /** Look inside the camera guide of ID card and Book modes; false uses the whole photo. */
        val guided: Boolean = true,
    )

    private data class Candidate(
        val result: CornerDetectionResult,
        val refinement: BookPageRefinement?,
    )

    private companion object {
        const val MODEL_DISAGREEMENT_DISTANCE = 0.14f
        const val MODEL_DISAGREEMENT_SCORE_MARGIN = 0.035f
        const val ACCURATE_REPLACEMENT_MARGIN = 0.012f
        /** Below this the edges could be a lined or printed sheet rather than a card. */
        const val MIN_CARD_EDGE_SCORE = 0.70f
        const val CLEAR_CARD_SCORE = 0.85f
        const val SAME_CARD_DISTANCE = 0.015f
        const val POSSIBLE_GUTTER_SUPPORT = 0.085f
        const val POSSIBLE_GUTTER_PROMINENCE = 0.025f
    }
}
