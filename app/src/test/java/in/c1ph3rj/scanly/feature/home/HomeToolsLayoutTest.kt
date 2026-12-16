package `in`.c1ph3rj.scanly.feature.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeToolsLayoutTest {
    @Test
    fun phone_showsThreeAcross_andRowsForLargeText() {
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(371.dp, 1f))
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(371.dp, 1.3f))
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(320.dp, 0.85f))
        assertEquals(HomeToolsLayout.Rows, homeToolsLayout(371.dp, 2f))
    }

    @Test
    fun startPane_keepsThreeAcross() {
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(300.dp, 1f))
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(400.dp, 1f))
    }

    @Test
    fun tablet_putsTheTitleBesideThePicture() {
        assertEquals(HomeToolsLayout.WideColumns, homeToolsLayout(609.dp, 1f))
        assertEquals(HomeToolsLayout.Columns, homeToolsLayout(656.dp, 1.5f))
    }
}
