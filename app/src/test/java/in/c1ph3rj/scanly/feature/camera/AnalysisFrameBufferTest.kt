package `in`.c1ph3rj.scanly.feature.camera

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AnalysisFrameBufferTest {
    private val storage = AnalysisFrameBuffer()

    @Test
    fun reusesPixelsAndReplacesEveryByte() {
        val first = storage.pack(ByteBuffer.allocate(16), 2, 2, 8, 4)
        val next = ByteArray(16) { it.toByte() }
        assertSame(first, storage.pack(ByteBuffer.wrap(next), 2, 2, 8, 4))
        assertArrayEquals(next, first)
        assertNotSame(first, storage.pack(ByteBuffer.allocate(8), 2, 1, 8, 4))
    }

    @Test
    fun skipsPaddingAndRejectsTruncatedFrames() {
        for (stride in listOf(4, 6)) {
            val buffer = ByteBuffer.allocateDirect(12 + stride + 4)
            val expected = ByteArray(16) { it.toByte() }
            for (i in expected.indices) buffer.put(i / 8 * 12 + i / 4 % 2 * stride + i % 4, expected[i])
            assertArrayEquals(expected, storage.pack(buffer, 2, 2, 12, stride))
            buffer.limit(buffer.limit() - 1)
            assertNull(storage.pack(buffer, 2, 2, 12, stride))
        }
    }
}
