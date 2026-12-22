package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import `in`.c1ph3rj.scanly.core.ml.BookAnalysis
import `in`.c1ph3rj.scanly.core.ml.BookAwareCornerResolver
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.CornerResolution
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.DocumentGateClass
import `in`.c1ph3rj.scanly.core.ml.DocumentGateDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentGateResult
import `in`.c1ph3rj.scanly.core.ml.DocumentQuadPolicy
import `in`.c1ph3rj.scanly.core.ml.FlatPageQuadPolicy
import `in`.c1ph3rj.scanly.core.ml.LiveQuadRules
import `in`.c1ph3rj.scanly.core.ml.QuadReadiness
import `in`.c1ph3rj.scanly.core.ml.ScanGuide
import `in`.c1ph3rj.scanly.core.ml.toPixelGrid
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds the page in a picture: the outline the engine cuts out, and what kind of thing the picture
 * shows. Live camera frames favour speed and strict corners; saved photos favour accuracy and give
 * the same answer every time. Bitmaps are never changed or recycled.
 */
@Singleton
class PageLocator @Inject constructor(
    private val gate: DocumentGateDetector,
    private val corners: DocumentCornerDetector,
    private val resolver: BookAwareCornerResolver,
) {
    /**
     * What a live frame shows. A card can be too small in the whole frame to be recognized, so when
     * the frame alone is not accepted at [acceptAt] the inside of the card guide gets a second look.
     */
    suspend fun classifyFrame(
        frame: Bitmap,
        scanMode: ScanMode,
        cardOrientation: CardOrientation,
        acceptAt: Float,
    ): DocumentGateResult {
        val whole = gate.classify(frame)
        if (scanMode != ScanMode.ID_CARD ||
            whole.predictedClass == DocumentGateClass.DIGITAL_SCREEN ||
            whole.acceptsPhysicalDocument(acceptAt)
        ) {
            return whole
        }
        val focused = ScanGuide.card(frame.width.toFloat() / frame.height, cardOrientation).crop(frame)
        return try {
            val card = gate.classify(focused)
            if (card.physicalDocumentProbability > whole.physicalDocumentProbability) card else whole
        } finally {
            if (focused !== frame) focused.recycle()
        }
    }

    suspend fun findInFrame(
        frame: Bitmap,
        model: DocumentCornerModel,
        bookAnalysis: BookAnalysis,
        rules: LiveQuadRules,
        cardOrientation: CardOrientation,
    ): CornerResolution = resolver.detect(
        bitmap = frame,
        selectedModel = model,
        bookAnalysis = bookAnalysis,
        liveRules = rules,
        cardOrientation = cardOrientation,
    )

    /** True when the photo clearly shows a monitor or phone. */
    suspend fun showsScreen(photo: Bitmap): Boolean {
        val result = runCatchingImageWork { gate.classify(photo, reproducible = true) }.getOrNull() ?: return false
        return result.predictedClass == DocumentGateClass.DIGITAL_SCREEN &&
            (result.probabilities[DocumentGateClass.DIGITAL_SCREEN] ?: 0f) >= SCREEN_THRESHOLD
    }

    /**
     * The page's corners in a saved or imported photo, or null when no page is found. A Document
     * photo the page already fills (PDF render, screenshot, clean scan) gives the full frame.
     */
    suspend fun findInPhoto(
        photo: Bitmap,
        model: DocumentCornerModel,
        scanMode: ScanMode,
        cardOrientation: CardOrientation? = null,
    ): DocumentCornerQuad? {
        val outline = resolveInPhoto(photo, model, scanMode, cardOrientation) ?: return null
        if (scanMode != ScanMode.DOCUMENT) return outline
        return runCatchingImageWork { FlatPageQuadPolicy.resolve(outline, photo.toPixelGrid()) }.getOrDefault(outline)
    }

    private suspend fun resolveInPhoto(
        photo: Bitmap,
        model: DocumentCornerModel,
        scanMode: ScanMode,
        cardOrientation: CardOrientation?,
    ): DocumentCornerQuad? {
        val resolved = runCatchingImageWork {
            resolver.detect(
                bitmap = photo,
                selectedModel = model,
                readiness = QuadReadiness.STILL_PROCESS,
                bookAnalysis = scanMode.photoBookAnalysis,
                cardOrientation = cardOrientation,
            ).result.quad
        }.getOrNull()
        if (resolved != null) return resolved

        // The resolver can drop a usable outline. Still readiness already accepts corners that touch
        // the border, so anything it rejects here (slivers, tiny boxes) is not a page.
        val raw = runCatchingImageWork { corners.detect(photo, model, reproducible = true).quad }.getOrNull()
        return raw?.takeIf { DocumentQuadPolicy.isStillProcessReady(it, photo.width.toFloat() / photo.height) }
    }

    private companion object {
        const val SCREEN_THRESHOLD = 0.6f
    }
}

/** Saved book pages keep their gutter trim; cards never run it; documents only do while live. */
private val ScanMode.photoBookAnalysis: BookAnalysis
    get() = when (this) {
        ScanMode.DOCUMENT -> BookAnalysis.LIVE_ONLY
        ScanMode.ID_CARD -> BookAnalysis.OFF
        ScanMode.BOOK -> BookAnalysis.ALWAYS
    }
