package `in`.c1ph3rj.scanly.core.ui

/** Index rows without materialising the entire collection when a lazy list is rebuilt. */
internal fun rowCount(size: Int, columns: Int): Int =
    if (size == 0) 0 else 1 + (size - 1) / columns

internal fun <T> List<T>.visibleRow(index: Int, columns: Int): List<T> {
    val start = index * columns
    return subList(start, start + minOf(columns, size - start))
}
