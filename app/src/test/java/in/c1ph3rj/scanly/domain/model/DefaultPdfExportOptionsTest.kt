package `in`.c1ph3rj.scanly.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultPdfExportOptionsTest {
    @Test
    fun plainDocumentsKeepTheStandardOptions() {
        assertEquals(PdfExportOptions(), defaultPdfExportOptions(listOf(page(ScanMode.DOCUMENT))))
    }

    @Test
    fun cardsAndBookPagesGetTheirCombinedLayouts() {
        val options = defaultPdfExportOptions(listOf(page(ScanMode.DOCUMENT), page(ScanMode.ID_CARD), page(ScanMode.BOOK)))

        assertEquals(IdCardExportLayout.LARGE_COPY, options.idCardLayout)
        assertEquals(BookExportLayout.SIDE_BY_SIDE, options.bookLayout)
    }

    @Test
    fun ordinaryDocumentsOfferCardAndBookLayoutsByPageCount() {
        fun pages(count: Int) = List(count) { page(ScanMode.DOCUMENT) }

        assertEquals(emptyList<ScanMode>(), pageArrangements(pages(1)))
        assertEquals(listOf(ScanMode.ID_CARD, ScanMode.BOOK), pageArrangements(pages(2)))
        assertEquals(listOf(ScanMode.BOOK), pageArrangements(pages(3)))
        assertEquals(emptyList<ScanMode>(), pageArrangements(listOf(page(ScanMode.ID_CARD), page(ScanMode.ID_CARD))))
        assertEquals(emptyList<ScanMode>(), pageArrangements(pages(1) + page(ScanMode.BOOK)))
    }

    @Test
    fun sheetCountFollowsTheArrangement() {
        val card = PdfExportOptions(idCardLayout = IdCardExportLayout.LARGE_COPY, arrangePagesAs = ScanMode.ID_CARD)
        val book = PdfExportOptions(bookLayout = BookExportLayout.STACKED, arrangePagesAs = ScanMode.BOOK)
        fun pages(count: Int) = List(count) { page(ScanMode.DOCUMENT) }

        assertEquals(1, card.sheetCount(pages(2)))
        assertEquals(3, card.sheetCount(pages(3)))
        assertEquals(2, book.sheetCount(pages(3)))
    }

    private fun page(mode: ScanMode) = ScanPage(
        id = mode.name,
        documentId = "document",
        pageIndex = 0,
        rawImagePath = null,
        processedImagePath = null,
        thumbnailPath = null,
        processingState = PageProcessingState.PROCESSED,
        cropQuad = null,
        filterPreset = PageFilterPreset.AUTO,
        rotationDegrees = 0,
        createdAtMillis = 0,
        updatedAtMillis = 0,
        scanMode = mode,
    )
}
