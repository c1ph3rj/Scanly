package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.c1ph3rj.scanly.core.ml.BookAwareCornerResolver
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.CornerDetectionResult
import `in`.c1ph3rj.scanly.core.ml.DetectionFrame
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.DocumentGateClass
import `in`.c1ph3rj.scanly.core.ml.DocumentGateDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentGateResult
import `in`.c1ph3rj.scanly.core.ml.DocumentGateTiming
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The choices [PageLocator] makes around the models. Uses fake detectors, no assets. */
class PageLocatorTest {
    @Test
    fun onlyIdCardModeTakesASecondLook() {
        for (mode in listOf(ScanMode.DOCUMENT, ScanMode.BOOK)) {
            val whole = gateResult(physical = 0.3f, neither = 0.6f)
            val gate = FakeGate(whole)

            assertSame(whole, gate.classifyFrame(mode))
            assertEquals(1, gate.looks.size)
        }
    }

    @Test
    fun anAcceptedCardNeedsNoSecondLook() {
        val whole = gateResult(physical = ACCEPT_AT)
        val gate = FakeGate(whole)

        assertSame(whole, gate.classifyFrame(ScanMode.ID_CARD))
        assertEquals(1, gate.looks.size)
    }

    @Test
    fun aScreenGetsNoSecondLook() {
        val whole = gateResult(physical = 0.4f, screen = 0.5f)
        val gate = FakeGate(whole)

        assertSame(whole, gate.classifyFrame(ScanMode.ID_CARD))
        assertEquals(1, gate.looks.size)
    }

    @Test
    fun idCardModeKeepsTheBetterOfBothLooks() {
        val whole = gateResult(physical = 0.5f, neither = 0.4f)
        val betterCard = gateResult(physical = 0.7f)
        val sameCard = gateResult(physical = 0.5f, neither = 0.3f)
        val worseCard = gateResult(physical = 0.3f, neither = 0.6f)

        assertSame(betterCard, FakeGate(whole, betterCard).classifyFrame(ScanMode.ID_CARD))
        assertSame(whole, FakeGate(whole, sameCard).classifyFrame(ScanMode.ID_CARD))
        assertSame(whole, FakeGate(whole, worseCard).classifyFrame(ScanMode.ID_CARD))
    }

    @Test
    fun theSecondLookIsTheInsideOfTheCardGuide() {
        for (orientation in CardOrientation.entries) {
            val gate = FakeGate(gateResult(physical = 0.5f), gateResult(physical = 0.7f))

            gate.classifyFrame(ScanMode.ID_CARD, orientation)

            val (frame, card) = gate.looks
            assertEquals(WIDTH to HEIGHT, frame.width to frame.height)
            assertTrue(card.width < WIDTH && card.height < HEIGHT)
            assertEquals(orientation == CardOrientation.LANDSCAPE, card.width > card.height)
            assertFalse("Live frames favour speed", gate.looks.any { it.reproducible })
            assertTrue("The crop is released", card.bitmap.isRecycled)
        }
    }

    @Test
    fun theCropIsReleasedWhenTheSecondLookFails() {
        val gate = FakeGate(gateResult(physical = 0.5f))

        val error = runCatching { gate.classifyFrame(ScanMode.ID_CARD) }.exceptionOrNull()

        assertTrue(error is ModelFailure)
        assertEquals(2, gate.looks.size)
        assertTrue(gate.looks.last().bitmap.isRecycled)
    }

    @Test
    fun aPhotoShowsAScreenFromSixtyPercent() {
        val sure = FakeGate(gateResult(physical = 0.2f, screen = 0.6f))

        assertTrue(sure.showsScreen())
        assertTrue("Saved photos must give the same answer every time", sure.looks.single().reproducible)
        assertFalse(FakeGate(gateResult(physical = 0.2f, screen = 0.59f)).showsScreen())
    }

    @Test
    fun aPhysicalDocumentIsNotAScreen() {
        assertFalse(FakeGate(gateResult(physical = 0.9f, screen = 0.1f)).showsScreen())
        assertFalse("The likelier class decides", FakeGate(gateResult(physical = 0.7f, screen = 0.6f)).showsScreen())
    }

    @Test
    fun aFailingGateDoesNotReportAScreen() {
        assertFalse(FakeGate().showsScreen())
    }

    @Test
    fun runningOutOfMemoryCountsAsAFailure() {
        assertFalse(FakeGate(failure = OutOfMemoryError()).showsScreen())
        assertEquals(
            PAGE,
            FakeCorners { call -> if (call <= 2) throw OutOfMemoryError() else PAGE }.findInPhoto(ScanMode.DOCUMENT),
        )
    }

    @Test
    fun aModelLibraryThatCannotLoadCountsAsAFailure() {
        val missing = UnsatisfiedLinkError("no model library on this device")

        assertFalse(FakeGate(failure = missing).showsScreen())
        assertNull(FakeCorners { throw missing }.findInPhoto(ScanMode.DOCUMENT))
    }

    @Test
    fun cancellationIsNotMistakenForAFailure() {
        val cancelled = CancellationException("left the screen")
        val gate = FakeGate(failure = cancelled)
        val corners = FakeCorners { throw cancelled }

        assertTrue(runCatching { gate.showsScreen() }.exceptionOrNull() is CancellationException)
        assertTrue(runCatching { corners.findInPhoto(ScanMode.DOCUMENT) }.exceptionOrNull() is CancellationException)
    }

    @Test
    fun aDocumentPhotoGivesTheDetectedPage() {
        val corners = FakeCorners { PAGE }

        assertEquals(PAGE, corners.findInPhoto(ScanMode.DOCUMENT))
        assertEquals(listOf(DocumentCornerModel.HIGH), corners.models)
        assertTrue(corners.alwaysReproducible)
    }

    @Test
    fun theRawDetectorIsAskedWhenTheResolverFails() {
        for (mode in ScanMode.entries) {
            // The resolver tries High, then Standard; the third call is the raw detector.
            val corners = FakeCorners { call -> if (call <= 2) throw ModelFailure() else PAGE }

            assertEquals(PAGE, corners.findInPhoto(mode))
            assertEquals(
                listOf(DocumentCornerModel.HIGH, DocumentCornerModel.STANDARD, DocumentCornerModel.HIGH),
                corners.models,
            )
            assertTrue(corners.alwaysReproducible)
        }
    }

    @Test
    fun aSliverIsNotAPage() {
        val sliver = quad(left = 0.1f, top = 0.50f, right = 0.9f, bottom = 0.52f)

        assertNull(FakeCorners { sliver }.findInPhoto(ScanMode.DOCUMENT))
    }

    @Test
    fun noPageIsNull() {
        assertNull(FakeCorners { null }.findInPhoto(ScanMode.DOCUMENT))
        assertNull(FakeCorners { throw ModelFailure() }.findInPhoto(ScanMode.DOCUMENT))
    }

    @Test
    fun aDocumentThatFillsThePhotoGivesTheFullFrame() {
        assertEquals(
            DocumentCornerQuad.FullFrame,
            FakeCorners { PAGE }.findInPhoto(ScanMode.DOCUMENT, ::letterhead),
        )
    }

    @Test
    fun cardsAndBooksKeepTheirOutlineOnAFlatPage() {
        for (mode in listOf(ScanMode.ID_CARD, ScanMode.BOOK)) {
            // Failing the resolver leaves the raw outline, so only the full-frame rule is under test.
            val corners = FakeCorners { call -> if (call <= 2) throw ModelFailure() else PAGE }

            assertEquals(PAGE, corners.findInPhoto(mode, ::letterhead))
        }
    }

    private fun FakeGate.classifyFrame(
        mode: ScanMode,
        orientation: CardOrientation = CardOrientation.LANDSCAPE,
    ): DocumentGateResult = onPhoto(::desk) { frame ->
        locator(gate = this).classifyFrame(frame, mode, orientation, ACCEPT_AT)
    }

    private fun FakeGate.showsScreen(): Boolean = onPhoto(::desk) { photo -> locator(gate = this).showsScreen(photo) }

    private fun FakeCorners.findInPhoto(
        mode: ScanMode,
        photo: () -> Bitmap = ::desk,
    ): DocumentCornerQuad? = onPhoto(photo) {
        locator(corners = this).findInPhoto(it, DocumentCornerModel.HIGH, mode, CardOrientation.LANDSCAPE)
    }

    /** Also checks that the locator leaves the caller's bitmap alone. */
    private fun <T> onPhoto(photo: () -> Bitmap, block: suspend (Bitmap) -> T): T {
        val bitmap = photo()
        return try {
            runBlocking { block(bitmap) }.also { assertFalse(bitmap.isRecycled) }
        } finally {
            bitmap.recycle()
        }
    }

    private fun locator(
        gate: DocumentGateDetector = FakeGate(),
        corners: DocumentCornerDetector = FakeCorners { null },
    ) = PageLocator(gate, corners, BookAwareCornerResolver(corners))

    /** Dark all round, so the page does not fill the photo. */
    private fun desk(): Bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).apply {
        eraseColor(Color.rgb(58, 62, 66))
    }

    /** A flat page: white margins and a coloured band printed along the top edge. */
    private fun letterhead(): Bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).apply {
        eraseColor(Color.WHITE)
        Canvas(this).drawRect(0f, 0f, WIDTH.toFloat(), 20f, Paint().apply { color = Color.rgb(30, 60, 140) })
    }

    private class Look(val bitmap: Bitmap, val reproducible: Boolean) {
        val width = bitmap.width
        val height = bitmap.height
    }

    /** Gives [results] in order, then throws [failure]. */
    private class FakeGate(
        private vararg val results: DocumentGateResult,
        private val failure: Throwable = ModelFailure(),
    ) : DocumentGateDetector {
        val looks = mutableListOf<Look>()

        override suspend fun classify(bitmap: Bitmap, reproducible: Boolean): DocumentGateResult {
            looks += Look(bitmap, reproducible)
            return results.getOrNull(looks.size - 1) ?: throw failure
        }
    }

    /** [answer] gets the number of the call, from 1. */
    private class FakeCorners(private val answer: (call: Int) -> DocumentCornerQuad?) : DocumentCornerDetector {
        val models = mutableListOf<DocumentCornerModel>()
        var alwaysReproducible = true
            private set

        override suspend fun detect(frame: DetectionFrame, model: DocumentCornerModel): CornerDetectionResult =
            error("The locator only passes bitmaps.")

        override suspend fun detect(
            bitmap: Bitmap,
            model: DocumentCornerModel,
            reproducible: Boolean,
        ): CornerDetectionResult {
            models += model
            alwaysReproducible = alwaysReproducible && reproducible
            return CornerDetectionResult(
                quad = answer(models.size),
                confidence = 0.99f,
                inferenceTimeMillis = 1L,
                modelName = "fake",
                model = model,
            )
        }
    }

    private class ModelFailure : Exception("model failed")

    private companion object {
        const val WIDTH = 120
        const val HEIGHT = 160
        const val ACCEPT_AT = 0.8f

        val PAGE = quad(left = 0.12f, top = 0.12f, right = 0.88f, bottom = 0.88f)

        fun quad(left: Float, top: Float, right: Float, bottom: Float) = DocumentCornerQuad(
            topLeft = NormalizedPoint(left, top),
            topRight = NormalizedPoint(right, top),
            bottomRight = NormalizedPoint(right, bottom),
            bottomLeft = NormalizedPoint(left, bottom),
        )

        fun gateResult(physical: Float, screen: Float = 0f, neither: Float = 0f) = DocumentGateResult(
            probabilities = mapOf(
                DocumentGateClass.PHYSICAL_DOCUMENT to physical,
                DocumentGateClass.DIGITAL_SCREEN to screen,
                DocumentGateClass.NEITHER to neither,
            ),
            timing = DocumentGateTiming(0L, 0L, 0L, 0L),
        )
    }
}
