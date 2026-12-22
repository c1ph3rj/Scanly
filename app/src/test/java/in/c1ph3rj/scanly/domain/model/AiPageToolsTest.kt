package `in`.c1ph3rj.scanly.domain.model

import `in`.c1ph3rj.scanly.core.ml.restore.PageRestorer
import `in`.c1ph3rj.scanly.core.ml.restore.restorationLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPageToolsTest {
    @Test
    fun cleanupsAreStoredUnderStableValues() {
        assertEquals(listOf("off", "no_shadow", "clean", "black_and_white"), AiCleanup.entries.map { it.storageValue })
        AiCleanup.entries.forEach { assertEquals(it, AiCleanup.fromStorage(it.storageValue)) }
        assertEquals(AiCleanup.OFF, AiCleanup.fromStorage("from_a_newer_version"))
        assertEquals(AiCleanup.OFF, AiCleanup.fromStorage(null))
    }

    @Test
    fun everyCleanupButOffIsDrawnByTheModels() {
        assertEquals(
            listOf(null, PageRestorer.Look.SHADOW_FREE, PageRestorer.Look.CLEAN, PageRestorer.Look.BLACK_AND_WHITE),
            AiCleanup.entries.map { it.restorationLook },
        )
    }

    @Test
    fun aiToolsAreAChoiceOfTheirOwn() {
        val ai = AiPageTools(AiCleanup.CLEAN, flatten = true, sharpen = true)
        assertTrue(AiPageTools().isOff)
        assertFalse(ai.isOff)
        assertTrue("AI tools do not make a page look adjusted", PageFilterAdjustments(ai = ai).isDefault)
        assertEquals(PageFilterAdjustments(ai = ai), PageFilterAdjustments(brightness = .4f, ai = ai).reset())
        assertEquals(ai, PageFilterAdjustments(intensity = 9f, ai = ai).sanitized().ai)
    }

    /** Intensity belongs to the filter; it scales the cleanup only when no filter follows it. */
    @Test
    fun intensityScalesTheCleanupOnlyWithoutAFilter() {
        val adjustments = PageFilterAdjustments(intensity = .4f)
        assertEquals(.4f, adjustments.cleanupStrength(PageFilterPreset.ORIGINAL))
        assertEquals(1f, adjustments.cleanupStrength(PageFilterPreset.MAGIC_COLOR))
        assertEquals(1f, adjustments.cleanupStrength(PageFilterPreset.AUTO))
    }
}
