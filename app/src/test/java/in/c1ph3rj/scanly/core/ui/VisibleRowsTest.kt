package `in`.c1ph3rj.scanly.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleRowsTest {
    @Test
    fun rowsMatchChunkedIncludingEmptyAndPartialRows() {
        for (size in 0..50) {
            val items = List(size) { it }
            for (columns in 1..8) {
                val rows = List(rowCount(size, columns)) { items.visibleRow(it, columns) }
                assertEquals(items.chunked(columns), rows)
            }
        }
    }

    @Test
    fun accessingLastRowDoesNotReadEarlierDocuments() {
        var reads = 0
        val documents = object : AbstractList<Int>() {
            override val size = 100_001
            override fun get(index: Int): Int {
                reads++
                return index
            }
        }
        val last = documents.visibleRow(rowCount(documents.size, 3) - 1, 3)
        assertEquals(listOf(99_999, 100_000), last)
        assertEquals(2, reads)
    }
}
