package `in`.c1ph3rj.scanly.core.ml

import `in`.c1ph3rj.scanly.testing.CardBackground
import `in`.c1ph3rj.scanly.testing.CardDesign
import `in`.c1ph3rj.scanly.testing.CardScene
import `in`.c1ph3rj.scanly.testing.CardScenes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardOrientationTest {
    private val frames = listOf(480 to 640, 640 to 480)

    @Test
    fun everyCardShapeIsReadTheRightWayRoundInBothFrameShapesWhicheverCornerComesFirst() {
        for ((width, height) in frames) for (scene in CardScenes.all(width, height)) {
            val quad = scene.quad
            val expected = if (scene.upright) CardOrientation.PORTRAIT else CardOrientation.LANDSCAPE
            val sideways = DocumentCornerQuad(quad.topRight, quad.bottomRight, quad.bottomLeft, quad.topLeft)
            assertEquals("$scene", expected, CardOrientation.of(quad, width.toFloat() / height))
            assertEquals("$scene", expected, CardOrientation.of(sideways, width.toFloat() / height))
        }
    }

    @Test
    fun squaresAndDiagonalCardsAreNotClear() {
        assertNull(CardOrientation.of(scene(ratio = 1.05f, degrees = 0f).quad, 0.75f))
        assertNull(CardOrientation.of(scene(ratio = 1.586f, degrees = 40f).quad, 0.75f))
    }

    @Test
    fun theGuideIsAnId1CardInEitherDirectionAndStaysInTheFrame() {
        for (aspect in listOf(0.5f, 0.75f, 1f, 4f / 3f, 2f)) for (orientation in CardOrientation.entries) {
            val guide = ScanGuide.card(aspect, orientation)
            assertEquals(ScanGuide.cardRatio(orientation), guide.width * aspect / guide.height, 0.001f)
            assertTrue(guide.width <= 0.8201f && guide.height <= 0.7001f)
        }
        assertEquals(ScanGuide.card(0.75f), ScanGuide.card(0.75f, CardOrientation.LANDSCAPE))
    }

    @Test
    fun cardsOfEveryFormatAreAcceptedInIdModeAndOtherShapesAreNot() {
        for ((width, height) in frames) for (scene in CardScenes.all(width, height)) {
            assertTrue("$scene", DocumentQuadPolicy.isCardShape(scene.quad, width.toFloat() / height))
        }
        assertFalse(DocumentQuadPolicy.isCardShape(scene(ratio = 1.02f).quad, 0.75f))
        assertFalse(DocumentQuadPolicy.isCardShape(scene(ratio = 2.6f).quad, 0.75f))
    }

    @Test
    fun ratioIsOnlyAMildPreference() {
        assertEquals(1f, DocumentQuadPolicy.cardRatioScore(DocumentQuadPolicy.ID_CARD_ASPECT_RATIO), 0.001f)
        for (ratio in CardScenes.RATIOS) assertTrue("$ratio", DocumentQuadPolicy.cardRatioScore(ratio) >= 0.79f)
        assertEquals(0f, DocumentQuadPolicy.cardRatioScore(1.1f), 0f)
        assertEquals(0f, DocumentQuadPolicy.cardRatioScore(2.2f), 0f)
    }

    private fun scene(ratio: Float, degrees: Float = 0f) =
        CardScene(ratio, upright = false, CardBackground.DARK_DESK, CardDesign.HEADER_BAND, degrees = degrees)
}
