package `in`.c1ph3rj.scanly.feature.camera

import java.nio.ByteBuffer

/** One analyzer owns this storage. The returned RGBA pixels are valid until the next pack. */
internal class AnalysisFrameBuffer {
    private var pixels = ByteArray(0)

    fun pack(source: ByteBuffer, width: Int, height: Int, rowStride: Int, pixelStride: Int): ByteArray? {
        if (width <= 0 || height <= 0 || pixelStride < 4) return null
        val rowBytes = (width - 1L) * pixelStride + 4
        if (rowStride < rowBytes || (height - 1L) * rowStride + rowBytes > source.limit()) return null

        val packedStride = width * 4
        val size = packedStride * height
        if (pixels.size != size) pixels = ByteArray(size)
        val buffer = source.duplicate().apply { rewind() }
        if (pixelStride == 4 && rowStride == packedStride) {
            buffer.get(pixels)
        } else {
            for (row in 0 until height) {
                if (pixelStride == 4) {
                    buffer.position(row * rowStride)
                    buffer.get(pixels, row * packedStride, packedStride)
                } else {
                    for (column in 0 until width) {
                        buffer.position(row * rowStride + column * pixelStride)
                        buffer.get(pixels, row * packedStride + column * 4, 4)
                    }
                }
            }
        }
        return pixels
    }
}
