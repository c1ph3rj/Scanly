package `in`.c1ph3rj.scanly.core.ml

import `in`.c1ph3rj.scanly.testing.CardBackground
import `in`.c1ph3rj.scanly.testing.CardDesign
import `in`.c1ph3rj.scanly.testing.CardPhoto
import `in`.c1ph3rj.scanly.testing.CardScene
import `in`.c1ph3rj.scanly.testing.CardScenes
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.floor
import kotlin.math.roundToInt

/** The edge search on freshly drawn photos of cards of many formats, level and upright. */
class CardShapesDetectionTest {
    @Test
    fun cardsOfEveryFormatAreFoundAtTheirOwnEdges() {
        for ((width, height) in listOf(480 to 640, 640 to 480)) {
            val found = sortedMapOf<String, Int>()
            val all = sortedMapOf<String, Int>()
            for (scene in CardScenes.all(width, height)) {
                val photo = scene.render()
                val match = photo.finder().find()
                val good = match != null && match.score >= CardEdgeFinder.MIN_CARD_SCORE && photo.error(match.quad) < GOOD_CROP
                for (group in listOf("all", "ratio ${scene.ratio}", if (scene.upright) "upright" else "level")) {
                    all.merge(group, 1, Int::plus)
                    if (good) found.merge(group, 1, Int::plus)
                }
            }
            println("$width x $height: $found of $all")
            for ((group, count) in all) {
                val needed = when (group) {
                    "all" -> 0.90f
                    "ratio 1.586" -> 0.95f
                    else -> 0.80f
                }
                assertTrue("$width x $height $group: ${found[group]} of $count", (found[group] ?: 0) >= count * needed)
            }
        }
    }

    /** A whole sheet is as card-shaped as an ID-2 card, and its edges are just as clear. */
    @Test
    fun theCardIsTakenNotTheSheetItLiesOn() {
        val scenes = CardScenes.all().filter { it.background == CardBackground.WOOD }
            .map { it.copy(background = CardBackground.WHOLE_SHEET, fill = it.fill * 0.85f) }
        for (scene in scenes) {
            val photo = scene.render()
            val match = checkNotNull(photo.finder().find())
            assertTrue("$scene error ${photo.error(match.quad)}", photo.error(match.quad) < GOOD_CROP)
        }
    }

    /** A coloured band across the top must not become the card's top edge just because the rest looks more like ID-1. */
    @Test
    fun aHeaderBandIsPartOfTheCard() {
        for (ratio in listOf(1.25f, 1.35f, 1.42f)) for (upright in listOf(false, true)) {
            val photo = scene(ratio, upright, CardBackground.DARK_DESK).render()
            val match = checkNotNull(photo.finder().find())
            assertTrue("$ratio upright=$upright error ${photo.error(match.quad)}", photo.error(match.quad) < GOOD_CROP)
        }
    }

    @Test
    fun aModelOutlineThatCutsACardIsReplacedByTheCardsEdges() {
        for (ratio in CardScenes.RATIOS) for (upright in listOf(false, true)) {
            val photo = scene(ratio, upright, CardBackground.WOOD).render()
            val cut = photo.quad.inset(0.15f)
            val match = photo.finder().improve(cut, live = true)
            assertNotNull("$ratio upright=$upright", match)
            assertTrue(photo.error(match!!.quad) < GOOD_CROP)
        }
    }

    @Test
    fun aGoodModelOutlineStaysWhateverTheFormat() {
        for (ratio in CardScenes.RATIOS) for (upright in listOf(false, true)) for (live in listOf(false, true)) {
            val photo = scene(ratio, upright, CardBackground.DARK_DESK).render()
            val better = photo.finder().improve(photo.quad, live)
            assertTrue("$ratio upright=$upright", better == null || photo.error(better.quad) < GOOD_CROP)
        }
    }

    @Test
    fun withoutACardTheModelsResultStands() {
        val empty = IntArray(300 * 400) { 0x3B3430 }
        val finder = CardEdgeFinder(PixelGrid(300, 400, empty))
        assertNull(finder.improve(null, live = false))
        assertNull(finder.improve(scene(1.42f, false, CardBackground.DARK_DESK).quad, live = false))
    }

    private fun scene(ratio: Float, upright: Boolean, background: CardBackground) = CardScene(
        ratio, upright, background, CardDesign.HEADER_BAND, fill = 0.92f, degrees = 2f, keystone = 0.04f, seed = 3,
    )

    private fun DocumentCornerQuad.inset(share: Float): DocumentCornerQuad {
        fun between(from: NormalizedPoint, to: NormalizedPoint) =
            NormalizedPoint(from.x + (to.x - from.x) * share, from.y + (to.y - from.y) * share)
        return copy(topLeft = between(topLeft, bottomLeft), topRight = between(topRight, bottomRight))
    }

    private companion object {
        const val GOOD_CROP = 0.04f
    }
}

/** The grid the app builds from a frame: a bilinear reduction to [CardEdgeFinder.LONG_SIDE] cells. */
private fun CardPhoto.finder(): CardEdgeFinder {
    val scale = CardEdgeFinder.LONG_SIDE.toFloat() / maxOf(width, height)
    val gridWidth = (width * scale).roundToInt()
    val gridHeight = (height * scale).roundToInt()
    val cells = IntArray(gridWidth * gridHeight) { index ->
        val x = ((index % gridWidth + 0.5f) / scale - 0.5f).coerceIn(0f, width - 1.001f)
        val y = ((index / gridWidth + 0.5f) / scale - 0.5f).coerceIn(0f, height - 1.001f)
        val left = floor(x).toInt()
        val top = floor(y).toInt()
        fun channel(shift: Int): Int {
            fun at(column: Int, row: Int) = ((pixels[row * width + column] shr shift) and 0xFF).toFloat()
            val upper = at(left, top) + (at(left + 1, top) - at(left, top)) * (x - left)
            val lower = at(left, top + 1) + (at(left + 1, top + 1) - at(left, top + 1)) * (x - left)
            return (upper + (lower - upper) * (y - top)).toInt()
        }
        PixelGrid.packRgb(channel(16), channel(8), channel(0))
    }
    return CardEdgeFinder(PixelGrid(gridWidth, gridHeight, cells))
}
