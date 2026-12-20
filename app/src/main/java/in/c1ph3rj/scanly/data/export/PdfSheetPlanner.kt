package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.BookExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.domain.model.pageArrangements

/** One page image to export, with what the PDF layout needs to know about ID card sides. */
internal data class ExportPageSource(
    val imagePath: String,
    val idCardPairId: String? = null,
    val idCardSide: IdCardSide? = null,
    /** Text for a searchable PDF; null when not wanted or the page has no up-to-date text. */
    val text: SearchablePageText? = null,
    val bookDocumentId: String? = null,
)

/** The image and layout data the export itself uses for this page; null when it has no image. */
internal fun ScanPage.toExportPageSource(): ExportPageSource? {
    val isIdCard = scanMode == ScanMode.ID_CARD
    return ExportPageSource(
        imagePath = processedImagePath ?: rawImagePath ?: return null,
        idCardPairId = idCardPairId?.takeIf { isIdCard },
        idCardSide = idCardSide?.takeIf { isIdCard },
        bookDocumentId = documentId.takeIf { scanMode == ScanMode.BOOK },
    )
}

/** One PDF sheet: a scan filling it, or several images at fixed places (cards, book spreads). */
internal sealed interface PdfSheet {
    val imagePaths: List<String>

    data class Single(val imagePath: String) : PdfSheet {
        override val imagePaths get() = listOf(imagePath)
    }

    data class Combined(
        override val imagePaths: List<String>,
        /** Width x height in pixels of each image. */
        val imageSizes: List<Pair<Int, Int>>,
        val placement: IdCardCopyPlacement,
    ) : PdfSheet
}

/** Decides what goes on each sheet. The export and its on-screen preview both use this plan. */
internal object PdfSheetPlanner {
    /** @param imageSize width x height in pixels of an image; only asked for combined sheets. */
    fun plan(
        sources: List<ExportPageSource>,
        options: PdfExportOptions,
        imageSize: (path: String) -> Pair<Int, Int>,
    ): List<PdfSheet> {
        val pages = sources.arrangedAs(options.arrangePagesAs)
        val byPair = pages.filter { it.idCardPairId != null }.groupBy { checkNotNull(it.idCardPairId) }
        val placedPairs = mutableSetOf<String>()
        val sheets = mutableListOf<PdfSheet>()
        // Cards that follow each other share ID copy sheets; any other page in between ends the run.
        val waitingCards = mutableListOf<List<String>>()
        fun flushCards() {
            val sizes = waitingCards.map { card -> card.map(imageSize) }
            var next = 0
            IdCardCopyLayout.sheets(sizes, options).forEach { sheet ->
                val range = next until next + sheet.cardCount
                sheets += PdfSheet.Combined(waitingCards.slice(range).flatten(), sizes.slice(range).flatten(), sheet.placement)
                next += sheet.cardCount
            }
            waitingCards.clear()
        }
        fun addPair(paths: List<String>, book: Boolean) {
            val sizes = paths.map(imageSize)
            sheets += PdfSheet.Combined(paths, sizes, PairedScanLayout.place(sizes, options, book))
        }

        var index = 0
        while (index < pages.size) {
            val page = pages[index++]
            val pairId = page.idCardPairId.takeIf { options.idCardLayout != IdCardExportLayout.SEPARATE_PAGES }
            if (pairId != null) {
                if (!placedPairs.add(pairId)) continue
                val card = checkNotNull(byPair[pairId]).sortedBy { side ->
                    when (side.idCardSide) {
                        IdCardSide.FRONT -> 0
                        IdCardSide.BACK -> 1
                        null -> 2
                    }
                }.map { it.imagePath }
                if (options.idCardLayout == IdCardExportLayout.ID_COPY) waitingCards += card else addPair(card, book = false)
                continue
            }
            flushCards()
            if (page.bookDocumentId != null && options.bookLayout != BookExportLayout.SEPARATE_PAGES) {
                val next = pages.getOrNull(index)?.takeIf { it.bookDocumentId == page.bookDocumentId }
                if (next != null) index++
                addPair(listOfNotNull(page.imagePath, next?.imagePath), book = true)
            } else {
                sheets += PdfSheet.Single(page.imagePath)
            }
        }
        flushCards()
        return sheets
    }

    /** Ordinary pages marked as one card or one book; unchanged when [mode] does not suit them. */
    private fun List<ExportPageSource>.arrangedAs(mode: ScanMode): List<ExportPageSource> {
        val ordinary = all { it.idCardPairId == null && it.bookDocumentId == null }
        if (!ordinary || mode !in pageArrangements(size)) return this
        return mapIndexed { index, page ->
            if (mode == ScanMode.ID_CARD) {
                page.copy(
                    idCardPairId = ARRANGED_PAGES_ID,
                    idCardSide = if (index == 0) IdCardSide.FRONT else IdCardSide.BACK,
                )
            } else {
                page.copy(bookDocumentId = ARRANGED_PAGES_ID)
            }
        }
    }

    private const val ARRANGED_PAGES_ID = "arranged-pages"
}
