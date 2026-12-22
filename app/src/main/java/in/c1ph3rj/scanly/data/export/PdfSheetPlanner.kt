package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.core.processing.PageContent
import `in`.c1ph3rj.scanly.core.processing.PageContentFinder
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
    /** Pages line up their margins only with pages of the same document. */
    val documentId: String? = null,
)

/** The image and layout data the export itself uses for this page; null when it has no image. */
internal fun ScanPage.toExportPageSource(): ExportPageSource? {
    val isIdCard = scanMode == ScanMode.ID_CARD
    return ExportPageSource(
        imagePath = processedImagePath ?: rawImagePath ?: return null,
        idCardPairId = idCardPairId?.takeIf { isIdCard },
        idCardSide = idCardSide?.takeIf { isIdCard },
        bookDocumentId = documentId.takeIf { scanMode == ScanMode.BOOK },
        documentId = documentId,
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
        /** Per image, how it sits inside its slot when margins are matched; null fills the slot. */
        val matches: List<MatchedPage?> = imagePaths.map { null },
    ) : PdfSheet {
        /** Where the whole image goes on the sheet. With matched margins it can reach past its slot. */
        fun imageRect(index: Int): PointRect {
            val slot = placement.cards[index]
            val image = matches[index]?.image ?: return slot
            return PointRect(
                slot.left + image.left * slot.width,
                slot.top + image.top * slot.height,
                image.width * slot.width,
                image.height * slot.height,
            )
        }
    }
}

/** Decides what goes on each sheet. The export and its on-screen preview both use this plan. */
internal object PdfSheetPlanner {
    /**
     * @param imageSize width x height in pixels of an image; only asked for combined sheets and
     *   matched margins.
     * @param content where a page's text is; only asked when margins are matched.
     */
    fun plan(
        sources: List<ExportPageSource>,
        options: PdfExportOptions,
        content: (path: String) -> PageContent? = PageContentFinder::find,
        imageSize: (path: String) -> Pair<Int, Int>,
    ): List<PdfSheet> {
        val pages = sources.arrangedAs(options.arrangePagesAs)
        val matched = if (options.matchMargins) matchMargins(pages, imageSize, content) else emptyMap()
        /** Matched pages are laid out by the shape they share instead of their own. */
        fun layoutSize(path: String) = matched[path]?.let { it.frameWidth to it.frameHeight } ?: imageSize(path)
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
            sheets += PdfSheet.Combined(
                paths, sizes, PairedScanLayout.place(paths.map(::layoutSize), options, book), paths.map(matched::get),
            )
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
                sheets += matched[page.imagePath]?.let { matchedSheet(page.imagePath, imageSize(page.imagePath), it, options) }
                    ?: PdfSheet.Single(page.imagePath)
            }
        }
        flushCards()
        return sheets
    }

    private fun matchMargins(
        pages: List<ExportPageSource>,
        imageSize: (path: String) -> Pair<Int, Int>,
        content: (path: String) -> PageContent?,
    ): Map<String, MatchedPage> {
        val bookPages = mutableMapOf<String, Int>()
        return PageMarginMatcher.match(
            pages.filter { it.idCardPairId == null }.map { page ->
                val (width, height) = imageSize(page.imagePath)
                val facing = page.bookDocumentId?.let { book ->
                    val index = bookPages[book] ?: 0
                    bookPages[book] = index + 1
                    index % 2
                } ?: 0
                MarginPage(page.imagePath, width, height, content(page.imagePath), page.documentId ?: page.bookDocumentId, facing)
            },
        )
    }

    /** One page on its own sheet, placed the way an unmatched page of the shared shape would be. */
    private fun matchedSheet(path: String, size: Pair<Int, Int>, match: MatchedPage, options: PdfExportOptions): PdfSheet {
        val sheet = PdfPageLayoutResolver.resolve(match.frameWidth, match.frameHeight, options)
        val scale = minOf(
            sheet.contentWidthPoints.toFloat() / match.frameWidth,
            sheet.contentHeightPoints.toFloat() / match.frameHeight,
        )
        val width = match.frameWidth * scale
        val height = match.frameHeight * scale
        val slot = PointRect(
            sheet.marginPoints + (sheet.contentWidthPoints - width) / 2,
            sheet.marginPoints + (sheet.contentHeightPoints - height) / 2,
            width,
            height,
        )
        return PdfSheet.Combined(
            listOf(path), listOf(size), IdCardCopyPlacement(sheet.pageWidthPoints, sheet.pageHeightPoints, listOf(slot)), listOf(match),
        )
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
