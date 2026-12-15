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
