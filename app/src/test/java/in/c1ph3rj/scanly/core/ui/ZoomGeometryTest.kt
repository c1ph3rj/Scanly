package `in`.c1ph3rj.scanly.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomGeometryTest {
    /** A 1000 x 1400 page fills the width of a 1000 x 2000 screen, with bars above and below. */
    private val page = ZoomGeometry.fit(Size(1000f, 2000f), imageWidth = 500, imageHeight = 700)

    /** Where the content that was under [point] at fit is drawn after [transform]. */
    private fun ZoomGeometry.screenPosition(point: Offset, transform: ZoomTransform) =
        container.center + (point - container.center) * transform.scale + transform.offset

    private fun assertClose(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, 0.01f)
        assertEquals(expected.y, actual.y, 0.01f)
    }

    @Test
    fun `fit keeps the aspect ratio inside the container`() {
        assertEquals(Size(1000f, 1400f), page.fitted)
        assertEquals(ZoomGeometry.Empty, ZoomGeometry.fit(Size.Zero, 500, 700))
        assertEquals(ZoomGeometry.Empty, ZoomGeometry.fit(Size(1000f, 2000f), 0, 700))
    }

    @Test
    fun `zooming keeps the tapped point under the finger`() {
        val tap = Offset(300f, 900f)

        val zoomed = page.zoomAround(ZoomTransform.Fitted, tap, targetScale = 3f)

        assertEquals(3f, zoomed.scale)
        assertClose(tap, page.screenPosition(tap, zoomed))
    }

    @Test
    fun `the tapped point stays still on every frame of the zoom`() {
        val tap = Offset(300f, 900f)
        val zoomed = page.zoomAround(ZoomTransform.Fitted, tap, targetScale = 3f)

        for (step in 0..10) {
            val frame = lerp(ZoomTransform.Fitted, zoomed, step / 10f)
            assertClose(tap, page.screenPosition(tap, frame))
        }
    }

    @Test
    fun `zooming at a corner stops at the edge of the image`() {
        val zoomed = page.zoomAround(ZoomTransform.Fitted, Offset.Zero, targetScale = 3f)

        // 3000 x 4200 in 1000 x 2000: at most 1000 sideways and 1100 up or down.
        assertEquals(Offset(1000f, 1100f), zoomed.offset)
    }

    @Test
    fun `panning is clamped to the image and not to the container`() {
        val pan = Offset(0f, 5_000f)

        // At 1.2x the page is 1680 tall in a 2000 tall screen: no vertical room at all.
        val zoomed = page.zoomAround(ZoomTransform.Fitted, page.container.center, 1.2f, pan)

        assertEquals(0f, zoomed.offset.y)
    }

    @Test
    fun `pinching back to fit recentres the image`() {
        val zoomed = ZoomTransform(3f, Offset(1000f, -700f))

        assertClose(Offset.Zero, page.zoomAround(zoomed, Offset(10f, 10f), 1f).offset)
    }

    @Test
    fun `a swipe turns the page only from the edge it pulls on`() {
        val leftEdge = ZoomTransform(3f, Offset(1000f, 0f))
        val middle = ZoomTransform(3f, Offset.Zero)
        val rightEdge = ZoomTransform(3f, Offset(-1000f, 0f))
        val toPrevious = Offset(30f, 5f)
        val toNext = Offset(-30f, 5f)

        assertTrue(page.isDragPastEdge(leftEdge, toPrevious))
        assertFalse(page.isDragPastEdge(leftEdge, toNext))
        assertFalse(page.isDragPastEdge(middle, toPrevious))
        assertFalse(page.isDragPastEdge(middle, toNext))
        assertTrue(page.isDragPastEdge(rightEdge, toNext))
        assertFalse(page.isDragPastEdge(rightEdge, toPrevious))
    }

    @Test
    fun `a mostly vertical drag at the edge pans`() {
        assertFalse(page.isDragPastEdge(ZoomTransform(3f, Offset(1000f, 0f)), Offset(20f, 30f)))
    }
}
