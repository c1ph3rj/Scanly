package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.BookExportLayout
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize

/** Fit each scan without stretching it. An odd last book page keeps its usual slot. */
internal object PairedScanLayout {
    fun place(sizes: List<Pair<Int, Int>>, options: PdfExportOptions, book: Boolean): IdCardCopyPlacement {
        require(sizes.isNotEmpty())
        val horizontal = if (book) options.bookLayout == BookExportLayout.SIDE_BY_SIDE
            else sizes.size > 1 && sizes.first().second > sizes.first().first
        val count = if (book) 2 else sizes.size
        val sheet = PdfPageLayoutResolver.resolve(
            if (horizontal) 2 else 1, if (horizontal) 1 else 2,
            if (options.pageSize == PdfPageSize.FIT) options.copy(pageSize = PdfPageSize.A4) else options,
        )
        val inset = if (book) 0f else (18 - sheet.marginPoints).coerceAtLeast(0).toFloat()
        val gap = if (book) 10f else 18f
        val width = sheet.contentWidthPoints - 2 * inset
        val height = sheet.contentHeightPoints - 2 * inset
        val w = if (horizontal) (width - gap * (count - 1)) / count else width
        val h = if (horizontal) height else (height - gap * (count - 1)) / count
        val rects = sizes.mapIndexed { index, (x, y) ->
            val scale = minOf(w / x, h / y)
            val left = sheet.marginPoints + inset + (w - x * scale) / 2
            val top = sheet.marginPoints + inset + (h - y * scale) / 2
            PointRect(
                left + if (horizontal) index * (w + gap) else 0f,
                top + if (horizontal) 0f else index * (h + gap),
                x * scale, y * scale,
            )
        }
        return IdCardCopyPlacement(sheet.pageWidthPoints, sheet.pageHeightPoints, rects)
    }
}
