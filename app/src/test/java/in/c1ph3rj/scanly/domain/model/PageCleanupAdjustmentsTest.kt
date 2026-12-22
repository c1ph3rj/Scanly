package `in`.c1ph3rj.scanly.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageCleanupAdjustmentsTest {
    @Test
    fun straighteningDoesNotMakeANewPageLookAdjusted() {
        assertTrue(PageFilterAdjustments(straighten = true).isDefault)
        assertFalse(PageFilterAdjustments(removeShowThrough = true).isDefault)
    }

    @Test
    fun resetKeepsStraighteningAndClearsTheRest() {
        val adjusted = PageFilterAdjustments(brightness = .4f, aiSharpen = true, removeShowThrough = true, straighten = true)
        assertEquals(PageFilterAdjustments(straighten = true), adjusted.reset())
        assertEquals(PageFilterAdjustments.Default, adjusted.copy(straighten = false).reset())
    }
}
