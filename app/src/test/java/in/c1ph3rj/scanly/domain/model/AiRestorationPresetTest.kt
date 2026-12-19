package `in`.c1ph3rj.scanly.domain.model

import `in`.c1ph3rj.scanly.core.ml.restore.PageRestorer
import `in`.c1ph3rj.scanly.core.ml.restore.restorationLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRestorationPresetTest {
    private val aiPresets = listOf(
        PageFilterPreset.AI_SHADOW_FREE,
        PageFilterPreset.AI_CLEAN,
        PageFilterPreset.AI_BLACK_AND_WHITE,
    )

    @Test
    fun aiPresetsAreStoredUnderStableValues() {
        assertEquals(
            listOf("ai_shadow_free", "ai_clean", "ai_black_and_white"),
            aiPresets.map { it.storageValue },
        )
        aiPresets.forEach { assertEquals(it, PageFilterPreset.fromStorage(it.storageValue)) }
    }

    @Test
    fun onlyTheThreeAiPresetsAreRestorationLooks() {
        assertEquals(aiPresets, PageFilterPreset.entries.filter { it.isAiRestoration })
        PageFilterPreset.entries.filterNot { it.isAiRestoration }.forEach { preset ->
            assertNull(preset.restorationLook)
            assertEquals(preset, preset.classicFallback)
        }
    }

    @Test
    fun everyAiPresetHasALookAndAClassicFallback() {
        assertEquals(PageRestorer.Look.SHADOW_FREE, PageFilterPreset.AI_SHADOW_FREE.restorationLook)
        assertEquals(PageRestorer.Look.CLEAN, PageFilterPreset.AI_CLEAN.restorationLook)
        assertEquals(PageRestorer.Look.BLACK_AND_WHITE, PageFilterPreset.AI_BLACK_AND_WHITE.restorationLook)
        assertEquals(PageFilterPreset.NATURAL_COLOR, PageFilterPreset.AI_SHADOW_FREE.classicFallback)
        assertEquals(PageFilterPreset.MAGIC_COLOR, PageFilterPreset.AI_CLEAN.classicFallback)
        assertEquals(PageFilterPreset.BLACK_AND_WHITE, PageFilterPreset.AI_BLACK_AND_WHITE.classicFallback)
        aiPresets.forEach { assertFalse(it.classicFallback.isAiRestoration) }
    }

    @Test
    fun aiSharpenCountsAsAnAdjustment() {
        assertTrue(PageFilterAdjustments.Default.isDefault)
        assertFalse(PageFilterAdjustments(aiSharpen = true).isDefault)
        assertTrue(PageFilterAdjustments(aiSharpen = true).sanitized().aiSharpen)
    }
}
