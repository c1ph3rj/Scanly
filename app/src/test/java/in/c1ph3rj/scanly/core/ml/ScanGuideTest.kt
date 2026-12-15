package `in`.c1ph3rj.scanly.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScanGuideTest {
    private fun rect(l: Float, r: Float) = DocumentCornerQuad(
        NormalizedPoint(l, .1f), NormalizedPoint(r, .1f),
        NormalizedPoint(r, .9f), NormalizedPoint(l, .9f),
    )

    @Test
    fun portraitColumnAndBalancedSpreadAreNotCutArbitrarily() {
        val seam = BookPageVisualEvidence(.2f, .5f, .5f, .01f, 1f)
        val page = rect(.1f, .9f)
        assertEquals(page, BookPageQuadAnalyzer.refinementForEvidence(page, seam, .75f, true).quad)
        assertNull(BookPageQuadAnalyzer.refinementForEvidence(page, seam, 1.4f, true).quad)
    }

    @Test
    fun chooseCenteredPageWithVisibleNeighbor() {
        val seam = BookPageVisualEvidence(.2f, .25f, .5f, .01f, 1f)
        val chosen = BookPageQuadAnalyzer.refinementForEvidence(rect(.02f, .82f), seam, 1f, true)
        assertEquals(.22f, chosen.quad!!.topLeft.x, .001f)
        assertEquals(.82f, chosen.quad.topRight.x, .001f)
    }

    @Test
    fun mapFocusedCoordinatesIntoOriginalFrame() {
        val quad = ScanGuide.card(.75f).toFrame(rect(.1f, .9f), 500, 400, 600, 800)
        assertEquals(1f / 6, quad.topLeft.x, .001f)
        assertEquals(.3f, quad.topLeft.y, .001f)
        assertEquals(.7f, quad.bottomRight.y, .001f)
    }
}
