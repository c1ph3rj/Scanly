package `in`.c1ph3rj.scanly.feature.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolArtDecodeWidthTest {
    @Test
    fun smallPicturesAreNotDecodedAtFullSize() {
        assertEquals(192, toolArtDecodeWidth(shownWidth = 129, sourceWidth = 512))
        assertEquals(128, toolArtDecodeWidth(shownWidth = 128, sourceWidth = 512))
    }

    @Test
    fun neverBelowTheShownSizeOrAboveTheSource() {
        for (shown in 1..512) assertTrue(toolArtDecodeWidth(shown, 512) in shown..512)
        assertEquals(512, toolArtDecodeWidth(shownWidth = 900, sourceWidth = 512))
        assertEquals(64, toolArtDecodeWidth(shownWidth = 1, sourceWidth = 512))
    }
}
