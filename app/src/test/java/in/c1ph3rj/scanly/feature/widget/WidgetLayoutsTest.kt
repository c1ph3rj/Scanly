package `in`.c1ph3rj.scanly.feature.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutsTest {
    private val actions = listOf(WidgetLayouts.Bar, WidgetLayouts.Compact, WidgetLayouts.Columns, WidgetLayouts.Grid)

    private fun actionsAt(width: Float, height: Float) = WidgetLayouts.bestFit(actions, width, height) { it }

    @Test
    fun quickActions_pickALayoutThatFits() {
        assertEquals(WidgetLayouts.Bar, actionsAt(320f, 64f))
        assertEquals(WidgetLayouts.Compact, actionsAt(200f, 64f))
        assertEquals(WidgetLayouts.Columns, actionsAt(330f, 110f))
        assertEquals(WidgetLayouts.Columns, actionsAt(330f, 300f))
        assertEquals(WidgetLayouts.Grid, actionsAt(180f, 220f))
    }

    @Test
    fun tooSmallForAnything_usesTheSmallest() {
        assertEquals(WidgetLayouts.Compact, actionsAt(60f, 30f))
    }

    private fun recentAt(documents: Int, height: Float) =
        WidgetLayouts.bestFit(WidgetLayouts.recentSizes(documents), 300f, height) { it.size }

    @Test
    fun recent_showsAsManyRowsAsFit() {
        assertFalse(recentAt(6, 80f).showHeader)
        assertEquals(1, recentAt(6, 80f).rows)
        assertEquals(1, recentAt(6, 120f).rows)
        assertTrue(recentAt(6, 120f).showHeader)
        assertEquals(3, recentAt(6, 240f).rows)
        assertEquals(6, recentAt(6, 900f).rows)
        assertEquals(2, recentAt(2, 900f).rows)
    }

    @Test
    fun recent_neverNeedsMoreHeightThanItHas_norMoreThanSixteenLayouts() {
        (116..600).forEach { height ->
            val layout = recentAt(50, height.toFloat())
            assertTrue(layout.size.heightDp <= height + 1)
        }
        // Android accepts at most 16 entries in a size map.
        assertTrue(WidgetLayouts.recentSizes(50).size <= 16)
        assertEquals(2, WidgetLayouts.recentSizes(0).size)
    }
}
