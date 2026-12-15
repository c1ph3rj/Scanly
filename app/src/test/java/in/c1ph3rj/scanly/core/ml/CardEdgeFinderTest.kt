package `in`.c1ph3rj.scanly.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class CardEdgeFinderTest {
    @Test
    fun cardOnDeskIsFound() {
        val photo = Photo(DESK).apply { card(LEVEL_CARD, CARD_BLUE) }

        assertFinds(LEVEL_CARD, photo)
    }

    @Test
    fun cardOnWhiteSheetIsFoundInsteadOfTheSheet() {
        val photo = Photo(DESK).apply {
            fill(SHEET, PAPER)
            card(LEVEL_CARD, CARD_BLUE)
        }

        assertFinds(LEVEL_CARD, photo)
    }

    @Test
    fun cardOnLinedPaperIsFound() {
        val photo = Photo(DESK).apply {
            fill(SHEET, PAPER)
            ruledLines(SHEET)
            card(LEVEL_CARD, CARD_BLUE)
        }

        assertFinds(LEVEL_CARD, photo)
    }

    @Test
    fun cardAsBrightAsTheBackgroundIsFoundByItsColour() {
        assertEquals("the scene must have no brightness edge", luma(WOOD), luma(WOOD_BRIGHT_BLUE), 1f)
        val photo = Photo(WOOD).apply { card(LEVEL_CARD, WOOD_BRIGHT_BLUE) }

        assertFinds(LEVEL_CARD, photo)
    }

    @Test
    fun slightlyRotatedCardOnSheetIsFound() {
        val tilted = LEVEL_CARD.copy(degrees = 6f)
        val photo = Photo(DESK).apply {
            fill(SHEET, PAPER)
            card(tilted, CARD_BLUE)
        }

        assertFinds(tilted, photo)
    }

    @Test
    fun uprightCardIsFound() {
        val upright = Box(centreX = 150f, centreY = 200f, width = 126f, height = 200f)
        val photo = Photo(DESK).apply {
            fill(SHEET, PAPER)
            card(upright, CARD_BLUE)
        }

        assertFinds(upright, photo)
    }

    @Test
    fun plainDeskHasNoCard() {
        assertNoCard(Photo(DESK))
    }

    @Test
    fun linedPaperFillingThePhotoHasNoCard() {
        assertNoCard(Photo(PAPER).apply { ruledLines(Box(150f, 200f, 300f, 400f)) })
    }

    @Test
    fun sheetOfPaperIsNotCardShapedHoweverClearItsEdges() {
        val finder = Photo(DESK).apply { fill(SHEET, PAPER) }.finder()

        assertFalse(finder.isCardShaped(SHEET.quad()))
        assertTrue(finder.isCardShaped(LEVEL_CARD.quad()))
    }

    @Test
    fun cardAtThePhotoEdgeCannotBeJudged() {
        val closeUp = Box(centreX = 150f, centreY = 200f, width = 298f, height = 188f)
        val finder = Photo(DESK).apply { card(closeUp, CARD_BLUE) }.finder()

        assertNull(finder.score(closeUp.quad()))
    }

    @Test
    fun outlineLabelledSidewaysScoresTheSame() {
        val finder = Photo(DESK).apply { card(LEVEL_CARD, CARD_BLUE) }.finder()
        val quad = LEVEL_CARD.quad()
        val sideways = DocumentCornerQuad(quad.topRight, quad.bottomRight, quad.bottomLeft, quad.topLeft)

        assertEquals(checkNotNull(finder.score(quad)), checkNotNull(finder.score(sideways)), 0.001f)
    }

    @Test
    fun cardOutlineScoresHigherThanTheSheetAroundIt() {
        val photo = Photo(DESK).apply {
            fill(SHEET, PAPER)
            ruledLines(SHEET)
            card(LEVEL_CARD, CARD_BLUE)
        }
        val finder = photo.finder()

        val card = checkNotNull(finder.score(LEVEL_CARD.quad()))
        val sheet = checkNotNull(finder.score(SHEET.quad()))

        assertTrue("card $card", card >= ACCEPTED_SCORE)
        assertTrue("card $card, sheet $sheet", card > sheet)
    }

    private fun assertFinds(expected: Box, photo: Photo) {
        val match = photo.finder().find()
        assertNotNull("no card found", match)
        val distance = match!!.quad.maxCornerDistance(expected.quad())
        assertTrue("corner off by $distance: $match", distance <= CORNER_TOLERANCE)
        assertTrue("score ${match.score}", match.score >= ACCEPTED_SCORE)
    }

    private fun assertNoCard(photo: Photo) {
        val match = photo.finder().find()
        assertTrue("unexpected $match", match == null || match.score < ACCEPTED_SCORE)
    }

    /** A rectangle in pixels, turned clockwise around its centre. */
    private data class Box(
        val centreX: Float,
        val centreY: Float,
        val width: Float,
        val height: Float,
        val degrees: Float = 0f,
    ) {
        private val cosine = cos(Math.toRadians(degrees.toDouble())).toFloat()
        private val sine = sin(Math.toRadians(degrees.toDouble())).toFloat()

        /** Position along the width and height, each -0.5..0.5 inside the box. */
        fun across(x: Float, y: Float) = ((x - centreX) * cosine + (y - centreY) * sine) / width
        fun down(x: Float, y: Float) = ((y - centreY) * cosine - (x - centreX) * sine) / height

        fun quad() = DocumentCornerQuad(corner(-0.5f, -0.5f), corner(0.5f, -0.5f), corner(0.5f, 0.5f), corner(-0.5f, 0.5f))

        private fun corner(across: Float, down: Float): NormalizedPoint {
            val x = across * width
            val y = down * height
            return NormalizedPoint(
                (centreX + x * cosine - y * sine) / PHOTO_WIDTH,
                (centreY + x * sine + y * cosine) / PHOTO_HEIGHT,
            )
        }
    }

    private class Photo(background: Int) {
        private val pixels = IntArray(PHOTO_WIDTH * PHOTO_HEIGHT) { background }

        fun fill(box: Box, color: Int) = paint(box) { _, _ -> color }

        /** A plain face with a portrait, a heading and text lines, all clear of the border. */
        fun card(box: Box, color: Int) = paint(box) { across, down ->
            val textRow = down in -0.15f..0.35f && ((down + 0.15f) * 10f).toInt() % 2 == 0
            when {
                across in -0.38f..-0.16f && down in -0.15f..0.35f -> PORTRAIT
                across in -0.30f..0.30f && down in -0.34f..-0.26f -> INK
                across in -0.06f..0.36f && textRow && ((across + 0.06f) * 40f).toInt() % 4 != 3 -> INK
                else -> color
            }
        }

        fun ruledLines(box: Box) {
            val top = (box.centreY - box.height / 2f).toInt()
            for (y in top + 24 until top + box.height.toInt() - 8 step 14) {
                fill(Box(box.centreX, y + 0.5f, box.width, 1f), RULE_BLUE)
            }
        }

        fun finder(): CardEdgeFinder {
            val random = Random(7)
            val noisy = IntArray(pixels.size) { index ->
                val noise = random.nextInt(-3, 4)
                fun channel(shift: Int) = (((pixels[index] shr shift) and 0xFF) + noise).coerceIn(0, 255)
                PixelGrid.packRgb(channel(16), channel(8), channel(0))
            }
            return CardEdgeFinder(PixelGrid(PHOTO_WIDTH, PHOTO_HEIGHT, noisy))
        }

        private fun paint(box: Box, color: (across: Float, down: Float) -> Int) {
            for (y in 0 until PHOTO_HEIGHT) for (x in 0 until PHOTO_WIDTH) {
                val across = box.across(x + 0.5f, y + 0.5f)
                val down = box.down(x + 0.5f, y + 0.5f)
                if (abs(across) <= 0.5f && abs(down) <= 0.5f) pixels[y * PHOTO_WIDTH + x] = color(across, down)
            }
        }
    }

    private companion object {
        const val PHOTO_WIDTH = 300
        const val PHOTO_HEIGHT = CardEdgeFinder.LONG_SIDE
        const val CORNER_TOLERANCE = 0.008f
        /** The score below which the resolver keeps the models' outline. */
        const val ACCEPTED_SCORE = 0.70f

        const val DESK = 0x5A4636
        const val WOOD = 0x966946
        const val WOOD_BRIGHT_BLUE = 0x4678C8
        const val CARD_BLUE = 0x7FA6D8
        const val PAPER = 0xEBEBE6
        const val RULE_BLUE = 0x96AAD2
        const val PORTRAIT = 0x6E5A50
        const val INK = 0x282828

        /** 200 x 126 px: the 85.6 x 54 mm proportions of an ID-1 card. */
        val LEVEL_CARD = Box(centreX = 150f, centreY = 200f, width = 200f, height = 126f)
        val SHEET = Box(centreX = 150f, centreY = 200f, width = 224f, height = 316f)

        fun luma(color: Int) = 0.299f * PixelGrid.red(color) + 0.587f * PixelGrid.green(color) + 0.114f * PixelGrid.blue(color)
    }
}
