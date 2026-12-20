package `in`.c1ph3rj.scanly.feature.tools.pdf

import `in`.c1ph3rj.scanly.core.ui.ZoomableImageState
import `in`.c1ph3rj.scanly.domain.model.PdfToolSource
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

fun clampPdfReaderPageIndex(index: Int, pageCount: Int): Int {
    if (pageCount <= 0) return 0
    return index.coerceIn(0, pageCount - 1)
}

/** "3 / 12" — the one page counter on the reader chrome. */
fun formatPdfReaderPageCounter(currentIndex: Int, pageCount: Int): String {
    if (pageCount <= 0) return "0 / 0"
    val current = clampPdfReaderPageIndex(currentIndex, pageCount) + 1
    return "$current / $pageCount"
}

/** The Layout action is labelled with the mode it will switch to. */
fun pdfReaderLayoutActionLabel(current: PdfReaderLayout): String =
    if (current == PdfReaderLayout.Paged) appString(R.string.pdf_reader_presentation_continuous) else appString(R.string.pdf_reader_presentation_paged)

/** Library documents live inside Scanly, so there is no file to hand to another app. */
fun pdfReaderCanShare(source: PdfToolSource?): Boolean =
    source is PdfToolSource.AppFile || source is PdfToolSource.DeviceUri

fun togglePdfReaderLayout(current: PdfReaderLayout): PdfReaderLayout =
    if (current == PdfReaderLayout.Paged) {
        PdfReaderLayout.Continuous
    } else {
        PdfReaderLayout.Paged
    }

fun togglePdfReaderChrome(visible: Boolean): Boolean = !visible

fun formatPdfReaderPageLabel(currentIndex: Int, pageCount: Int): String {
    if (pageCount <= 0) return appString(R.string.pdf_reader_presentation_0_of_0)
    val current = clampPdfReaderPageIndex(currentIndex, pageCount) + 1
    return appString(R.string.common_current_of_total, current, pageCount)
}

/**
 * A page at fit leaves one-finger swipes to the pager. A zoomed page pans instead, and leaves a
 * swipe to the pager only when it starts at the page's edge.
 */
fun pdfReaderAllowParentScrollGestures(): Boolean = true

fun resetPdfReaderZoom(zoomStates: Map<Int, ZoomableImageState>) {
    zoomStates.values.forEach { it.reset() }
}
