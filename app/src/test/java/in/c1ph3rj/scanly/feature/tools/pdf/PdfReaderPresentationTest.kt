package `in`.c1ph3rj.scanly.feature.tools.pdf

import androidx.compose.ui.geometry.Offset
import `in`.c1ph3rj.scanly.core.ui.ZoomableImageState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfReaderPresentationTest {

    @Test
    fun goToPageClampsToValidRange() {
        assertEquals(0, clampPdfReaderPageIndex(-4, 12))
        assertEquals(0, clampPdfReaderPageIndex(0, 12))
        assertEquals(5, clampPdfReaderPageIndex(5, 12))
        assertEquals(11, clampPdfReaderPageIndex(11, 12))
        assertEquals(11, clampPdfReaderPageIndex(99, 12))
        assertEquals(0, clampPdfReaderPageIndex(3, 0))
        assertEquals(0, clampPdfReaderPageIndex(-1, 1))
    }

    @Test
    fun layoutToggleSwitchesPagedAndContinuous() {
        assertEquals(PdfReaderLayout.Continuous, togglePdfReaderLayout(PdfReaderLayout.Paged))
        assertEquals(PdfReaderLayout.Paged, togglePdfReaderLayout(PdfReaderLayout.Continuous))
    }

    @Test
    fun chromeToggleFlipsVisibility() {
        assertFalse(togglePdfReaderChrome(true))
        assertTrue(togglePdfReaderChrome(false))
    }

    @Test
    fun pageLabelIsCurrentOfTotal() {
        assertEquals("1 of 12", formatPdfReaderPageLabel(0, 12))
        assertEquals("3 of 12", formatPdfReaderPageLabel(2, 12))
        assertEquals("12 of 12", formatPdfReaderPageLabel(11, 12))
        assertEquals("12 of 12", formatPdfReaderPageLabel(40, 12))
        assertEquals("0 of 0", formatPdfReaderPageLabel(0, 0))
    }

    @Test
    fun pagedReaderLeavesSwipesToThePager() {
        assertTrue(pdfReaderAllowParentScrollGestures())
    }

    @Test
    fun resetReturnsEveryZoomedPageToFit() {
        val states = List(3) { it to ZoomableImageState() }.toMap()
        states.getValue(1).transformBy(Offset.Zero, Offset.Zero, zoom = 2f)
        states.getValue(2).transformBy(Offset.Zero, Offset.Zero, zoom = 3f)
        assertTrue(states.getValue(1).isZoomActive)
        assertTrue(states.getValue(2).isZoomActive)

        resetPdfReaderZoom(states)

        assertTrue(states.values.none { it.isZoomActive })
    }
}
