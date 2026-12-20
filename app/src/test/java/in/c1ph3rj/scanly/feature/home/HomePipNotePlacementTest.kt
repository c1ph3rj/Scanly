package `in`.c1ph3rj.scanly.feature.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePipNotePlacementTest {
    @Test
    fun `phone in landscape puts the note beside Pip`() {
        assertTrue(placesNoteBesidePip(compactHeight = true, headerWidth = 656.dp))
    }

    @Test
    fun `tall windows keep the note under the header`() {
        assertFalse(placesNoteBesidePip(compactHeight = false, headerWidth = 371.dp))
        assertFalse(placesNoteBesidePip(compactHeight = false, headerWidth = 656.dp))
    }

    @Test
    fun `short narrow windows have no room beside Pip`() {
        assertFalse(placesNoteBesidePip(compactHeight = true, headerWidth = 496.dp))
    }
}
