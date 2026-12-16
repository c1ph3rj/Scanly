package `in`.c1ph3rj.scanly.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.min

/** How an image is drawn: scaled around the container's centre, then moved by [offset] pixels. */
internal data class ZoomTransform(
    val scale: Float,
    val offset: Offset,
) {
    companion object {
        val Fitted = ZoomTransform(scale = 1f, offset = Offset.Zero)
    }
}

/**
 * Scale and offset move together, so the point a zoom is anchored on stays still on every frame
 * between [start] and [stop], not only at the end.
 */
internal fun lerp(start: ZoomTransform, stop: ZoomTransform, fraction: Float) = ZoomTransform(
    scale = lerp(start.scale, stop.scale, fraction),
    offset = lerp(start.offset, stop.offset, fraction),
)

/** The viewport and the image's size in it at scale 1, both in pixels. */
internal data class ZoomGeometry(
    val container: Size,
    val fitted: Size,
) {
    /** How far the image may move from the centre before a blank gap would open at an edge. */
    fun maxOffset(scale: Float) = Offset(
        x = ((fitted.width * scale - container.width) / 2f).coerceAtLeast(0f),
        y = ((fitted.height * scale - container.height) / 2f).coerceAtLeast(0f),
    )

    fun clamp(transform: ZoomTransform): ZoomTransform {
        val max = maxOffset(transform.scale)
        return transform.copy(
            offset = Offset(
                x = transform.offset.x.coerceIn(-max.x, max.x),
                y = transform.offset.y.coerceIn(-max.y, max.y),
            ),
        )
    }

    /** Zooms to [targetScale] keeping the content under [position] there, then moves it by [pan]. */
    fun zoomAround(
        from: ZoomTransform,
        position: Offset,
        targetScale: Float,
        pan: Offset = Offset.Zero,
    ): ZoomTransform {
        val factor = targetScale / from.scale
        val focus = position - container.center
        return clamp(
            ZoomTransform(
                scale = targetScale,
                offset = from.offset * factor + focus * (1f - factor) + pan,
            ),
        )
    }

    /** True when a sideways [drag] starts with the image already at that edge: it turns the page. */
    fun isDragPastEdge(transform: ZoomTransform, drag: Offset): Boolean {
        if (abs(drag.x) <= abs(drag.y)) return false
        val max = maxOffset(transform.scale).x
        return if (drag.x > 0f) {
            transform.offset.x >= max - EDGE_TOLERANCE_PX
        } else {
            transform.offset.x <= -max + EDGE_TOLERANCE_PX
        }
    }

    companion object {
        private const val EDGE_TOLERANCE_PX = 1f

        val Empty = ZoomGeometry(container = Size.Zero, fitted = Size.Zero)

        /** Fits an image into [container], keeping its aspect ratio. */
        fun fit(container: Size, imageWidth: Int, imageHeight: Int): ZoomGeometry {
            if (container.isEmpty() || imageWidth <= 0 || imageHeight <= 0) return Empty
            val scale = min(container.width / imageWidth, container.height / imageHeight)
            return ZoomGeometry(
                container = container,
                fitted = Size(imageWidth * scale, imageHeight * scale),
            )
        }
    }
}
