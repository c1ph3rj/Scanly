package `in`.c1ph3rj.scanly.core.ui

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomableImageStateTest {
    private val state = ZoomableImageState().apply {
        updateGeometry(ZoomGeometry.fit(Size(1000f, 2000f), imageWidth = 500, imageHeight = 700))
    }

    /** Frames 16 ms apart without waiting; [onFrame] runs after each one. */
    private class TestFrameClock(val onFrame: () -> Unit = {}) : MonotonicFrameClock {
        private var nanos = 0L

        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            yield()
            nanos += 16_000_000L
            return onFrame(nanos).also { this.onFrame() }
        }
    }

    private fun runWithFrames(onFrame: () -> Unit = {}, block: suspend CoroutineScope.() -> Unit) =
        runBlocking(TestFrameClock(onFrame), block)

    @Test
    fun `double tap zooms in on the tapped point in steps then returns to fit`() {
        val scales = mutableListOf<Float>()

        runWithFrames(onFrame = { scales += state.transform.scale }) {
            state.animateDoubleTapZoom(Offset(300f, 900f))
        }

        assertTrue(state.isZoomActive)
        assertEquals(ZoomTransform(3f, Offset(400f, 200f)), state.transform)
        assertTrue("zoom must not jump", scales.count { it > 1f && it < 3f } >= 5)
        assertEquals(scales.sorted(), scales)

        runWithFrames { state.animateDoubleTapZoom(Offset(50f, 50f)) }

        assertFalse(state.isZoomActive)
        assertEquals(ZoomTransform.Fitted, state.transform)
    }

    @Test
    fun `a pinch takes over from a running zoom`() {
        var frames = 0
        val afterPinch = mutableListOf<ZoomTransform>()

        runWithFrames(onFrame = {
            if (++frames == 4) {
                state.transformBy(Offset(500f, 1000f), Offset.Zero, zoom = 1.1f)
                afterPinch += state.transform
            }
        }) {
            launch { state.animateDoubleTapZoom(Offset(300f, 900f)) }
        }

        assertEquals(afterPinch.single(), state.transform)
        assertTrue(state.transform.scale < 3f)
    }

    @Test
    fun `pinch is limited and reset returns to fit`() {
        state.transformBy(Offset(500f, 1000f), Offset.Zero, zoom = 100f)
        assertEquals(6f, state.transform.scale)

        state.reset()
        assertEquals(ZoomTransform.Fitted, state.transform)
        assertFalse(state.isZoomActive)
    }

    @Test
    fun `a smaller viewer pulls the image back inside`() {
        state.transformBy(Offset.Zero, Offset.Zero, zoom = 3f)
        assertEquals(Offset(1000f, 1100f), state.transform.offset)

        state.updateGeometry(ZoomGeometry.fit(Size(500f, 1000f), imageWidth = 500, imageHeight = 700))

        assertEquals(Offset(500f, 550f), state.transform.offset)
    }
}
