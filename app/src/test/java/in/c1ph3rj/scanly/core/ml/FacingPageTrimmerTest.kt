package `in`.c1ph3rj.scanly.core.ml

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp
import kotlin.random.Random

class FacingPageTrimmerTest {
    @Test
    fun facingPageStripOnTheLeftIsCutAtTheGutter() {
        val photo = book(paper = 0..440) { gutterShadow(x = 96f) }

        val page = FacingPageTrimmer.trim(photo, outline(left = 0f, right = 440f))

        assertOutline(outline(left = 96f, right = 440f), page)
    }

    @Test
    fun facingPageStripOnTheRightIsCutAtTheGutter() {
        val photo = book(paper = 40..479) { gutterShadow(x = 384f) }

        val page = FacingPageTrimmer.trim(photo, outline(left = 40f, right = 480f))

        assertOutline(outline(left = 40f, right = 384f), page)
    }

    @Test
    fun followsLeaningSpineOnEitherPage() {
        for (lean in listOf(-52f, 52f)) {
            val left = book(paper = 40..479) { gutterShadow(x = 384f, lean = lean) }
            val right = book(paper = 0..440) { gutterShadow(x = 96f, lean = -lean) }
            val expectedLeft = outline(left = 40f, right = 384f - lean / 2).copy(
                bottomRight = NormalizedPoint((384f + lean / 2) / WIDTH, PAGE_BOTTOM / HEIGHT),
            )
            assertOutline(expectedLeft, FacingPageTrimmer.trim(left, outline(40f, 480f)))
            assertOutline(
                outline(96f + lean / 2, 440f, bottomLeft = 96f - lean / 2),
                FacingPageTrimmer.trim(right, outline(0f, 440f)),
            )
        }
    }

    @Test
    fun slightlyTiltedGutterIsFollowed() {
        val photo = book(paper = 0..440) { gutterShadow(x = 96f, lean = 18f) }

        val page = FacingPageTrimmer.trim(photo, outline(left = 0f, right = 440f))

        assertOutline(outline(left = 87f, right = 440f, bottomLeft = 105f), page)
    }

    @Test
    fun singlePageAwayFromThePhotoEdgeIsKept() {
        // A fold shadow as deep as a gutter: only the distance to the photo edge tells it apart.
        val photo = book(paper = 80..400) { gutterShadow(x = 170f) }

        assertNull(FacingPageTrimmer.trim(photo, outline(left = 80f, right = 400f)))
    }

    @Test
    fun thinColumnRuleIsNotAGutter() {
        // The outline reaches the photo edge, so only the width of the rule tells it apart.
        for (width in 1..5) {
            val photo = book(paper = 0..440) { columnRule(x = 96, width = width) }

            assertNull("rule of $width px", FacingPageTrimmer.trim(photo, outline(left = 0f, right = 440f)))
        }
    }

    @Test
    fun darkSidebarOnAPageBesideThePhotoEdgeIsKept() {
        // Wide enough for a gutter, but there is desk, not a facing page, at the photo edge.
        val photo = book(paper = 30..440) { columnRule(x = 90, width = 24) }

        assertNull(FacingPageTrimmer.trim(photo, outline(left = 30f, right = 440f)))
    }

    @Test
    fun centredSpreadIsNotCutInHalf() {
        val photo = book(paper = 0..479) { gutterShadow(x = 240f) }

        assertNull(FacingPageTrimmer.trim(photo, outline(left = 0f, right = 480f)))
    }

    private fun assertOutline(expected: DocumentCornerQuad, actual: DocumentCornerQuad?) {
        assertNotNull("nothing was trimmed", actual)
        val distance = actual!!.maxCornerDistance(expected)
        assertTrue("corner off by $distance: $actual", distance <= CORNER_TOLERANCE)
    }

    private fun outline(left: Float, right: Float, bottomLeft: Float = left) = DocumentCornerQuad(
        topLeft = NormalizedPoint(left / WIDTH, PAGE_TOP / HEIGHT),
        topRight = NormalizedPoint(right / WIDTH, PAGE_TOP / HEIGHT),
        bottomRight = NormalizedPoint(right / WIDTH, PAGE_BOTTOM / HEIGHT),
        bottomLeft = NormalizedPoint(bottomLeft / WIDTH, PAGE_BOTTOM / HEIGHT),
    )

    /** Printed paper between two columns of the photo, on a dark desk. */
    private fun book(paper: IntRange, details: Page.() -> Unit): LumaGrid {
        val page = Page(paper).apply {
            textLines()
            details()
        }
        val random = Random(11)
        return lumaGrid(WIDTH.toInt(), HEIGHT.toInt()) { x, y ->
            (page.luma[y * WIDTH.toInt() + x] + random.nextInt(-4, 5)).coerceIn(0f, 255f)
        }
    }

    private class Page(private val columns: IntRange) {
        val luma = FloatArray(WIDTH.toInt() * HEIGHT.toInt()) { DESK }

        init {
            paint { _, _, _ -> PAPER }
        }

        /** Lines of dark dashes, 3 px high every 12 px. */
        fun textLines() = paint { x, y, value ->
            val inMargins = x in columns.first + 24..columns.last - 24 && y in 70..570
            if (inMargins && y % 12 < 3 && (x + y * 5) % 17 < 13) INK else value
        }

        /** A soft shadow down the page; [lean] is how far it moves to the right from top to bottom. */
        fun gutterShadow(x: Float, lean: Float = 0f) = paint { column, y, value ->
            val centre = x + lean * ((y - PAGE_TOP) / (PAGE_BOTTOM - PAGE_TOP) - 0.5f)
            val distance = (column - centre) / SHADOW_SIGMA
            value * (1f - SHADOW_DEPTH * exp(-distance * distance / 2f))
        }

        fun columnRule(x: Int, width: Int) = paint { column, _, value -> if (column in x until x + width) RULE else value }

        private fun paint(color: (x: Int, y: Int, value: Float) -> Float) {
            for (y in PAGE_TOP.toInt()..PAGE_BOTTOM.toInt()) for (x in columns) {
                val index = y * WIDTH.toInt() + x
                luma[index] = color(x, y, luma[index])
            }
        }
    }

    private companion object {
        const val WIDTH = 480f
        const val HEIGHT = 640f
        const val PAGE_TOP = 40f
        const val PAGE_BOTTOM = 600f
        const val CORNER_TOLERANCE = 0.02f

        const val DESK = 80f
        const val PAPER = 215f
        const val INK = 45f
        const val RULE = 60f
        const val SHADOW_SIGMA = 10f
        /** Share of the paper's brightness lost at the middle of the gutter: about 75 grey levels. */
        const val SHADOW_DEPTH = 0.35f
    }
}
