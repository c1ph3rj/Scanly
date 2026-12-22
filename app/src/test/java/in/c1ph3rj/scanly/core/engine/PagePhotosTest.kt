package `in`.c1ph3rj.scanly.core.engine

import org.junit.Assert.assertEquals
import org.junit.Test

/** The arithmetic behind reading photos; one step too small here blurs every saved page. */
class PagePhotosTest {
    @Test
    fun savingNeverDecodesBelowItsTarget() {
        val expected = mapOf(
            100 to 1, 2_800 to 1,
            5_599 to 1, 5_600 to 2,
            11_199 to 2, 11_200 to 4,
        )
        for ((edge, sample) in expected) {
            assertEquals("$edge px", sample, PagePhotos.sampleAtLeast(edge, target = 2_800))
        }
    }

    @Test
    fun previewsNeverDecodeAboveTheirTarget() {
        val expected = mapOf(
            100 to 1, 1_600 to 1,
            1_601 to 2, 3_200 to 2,
            // Decoding rounds down, so 3201 / 2 still fits.
            3_201 to 2, 3_202 to 4,
            6_400 to 4, 6_404 to 8,
        )
        for ((edge, sample) in expected) {
            assertEquals("$edge px", sample, PagePhotos.sampleAtMost(edge, target = 1_600))
        }
    }

    /** BitmapFactory reports -1 for a file it cannot read. */
    @Test
    fun anUnreadableSizeIsNotSampled() {
        assertEquals(1, PagePhotos.sampleAtLeast(-1, target = 2_800))
        assertEquals(1, PagePhotos.sampleAtMost(-1, target = 1_600))
    }

    @Test
    fun rotationIsAlwaysWithinOneTurn() {
        val expected = mapOf(0 to 0, 90 to 90, 270 to 270, 360 to 0, 450 to 90, -90 to 270, -360 to 0, -450 to 270)
        for ((degrees, normalized) in expected) {
            assertEquals("$degrees°", normalized, PagePhotos.normalizeRotation(degrees))
        }
    }
}
