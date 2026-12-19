package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageMargin
import `in`.c1ph3rj.scanly.domain.model.PdfPageNumber
import `in`.c1ph3rj.scanly.domain.model.PdfPageOrientation
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import `in`.c1ph3rj.scanly.domain.model.BookExportLayout

class IdCardCopyLayoutTest {
    @Test
    fun largeCopyUsesMostOfA4WithoutStretching() {
        val sheet = PairedScanLayout.place(listOf(856 to 540, 856 to 540), PdfExportOptions(), false)
        val (front, back) = sheet.cards
        assertEquals(595, sheet.pageWidthPoints)
        assertEquals(842, sheet.pageHeightPoints)
        assertTrue(front.width > 2 * IdCardCopyLayout.CARD_LONG_SIDE_POINTS)
        assertEquals(856f / 540, front.width / front.height, 0.001f)
        assertTrue(front.top + front.height < back.top)
        assertTrue(back.top + back.height < sheet.pageHeightPoints)
    }

    @Test
    fun bookPairsStopAtOtherModesAndDocumentBoundaries() {
        fun book(id: String, doc: String = "x") = ExportPageSource(id, bookDocumentId = doc)
        val pages = listOf(book("a"), book("b"), book("c"), doc("d"), book("e"), book("f", "y"))
        assertEquals(
            listOf(listOf("a", "b"), listOf("c"), listOf("d"), listOf("e"), listOf("f")),
            plan(pages, PdfExportOptions(bookLayout = BookExportLayout.SIDE_BY_SIDE)),
        )
    }

    @Test
    fun combinedLayoutsRespectMarginsFootersAndOddLastPage() {
        for (layout in listOf(BookExportLayout.SIDE_BY_SIDE, BookExportLayout.STACKED)) {
            for (size in PdfPageSize.entries) for (orientation in PdfPageOrientation.entries) {
                val options = PdfExportOptions(
                    bookLayout = layout, pageSize = size, orientation = orientation,
                    margin = `in`.c1ph3rj.scanly.domain.model.PdfPageMargin.LARGE,
                    pageNumber = `in`.c1ph3rj.scanly.domain.model.PdfPageNumber.BOTTOM_CENTER,
                )
                val sizes = listOf(600 to 810, 1400 to 900)
                val sheet = PairedScanLayout.place(sizes, options, true)
                val (a, b) = sheet.cards
                assertEquals(a, PairedScanLayout.place(sizes.take(1), options, true).cards.single())
                if (layout == BookExportLayout.SIDE_BY_SIDE) assertTrue(a.left + a.width < b.left)
                else assertTrue(a.top + a.height < b.top)
                sheet.cards.forEach {
                    assertTrue(it.width > 0 && it.height > 0)
                    assertTrue(it.left >= 47.99f && it.top >= 47.99f)
                    assertTrue(it.left + it.width <= sheet.pageWidthPoints - 47.99f)
                    assertTrue(it.top + it.height <= sheet.pageHeightPoints - 75.99f)
                }
            }
        }
    }

    @Test
    fun ordinaryPagesCanBeArrangedAsOneCardOrABook() {
        val two = listOf(doc("a"), doc("b"))
        val three = two + doc("c")
        val separate = three.map { listOf(it.imagePath) }
        for (layout in listOf(IdCardExportLayout.LARGE_COPY, IdCardExportLayout.ID_COPY)) {
            val card = PdfExportOptions(idCardLayout = layout, arrangePagesAs = ScanMode.ID_CARD)
            assertEquals(listOf(listOf("a", "b")), plan(two, card))
            // A card has two sides; and scanned cards keep following their own pairs.
            assertEquals(separate, plan(three, card))
            assertEquals(listOf(listOf("f"), listOf("a")), plan(listOf(front("f", "x"), doc("a")), card))
        }
        val book = PdfExportOptions(bookLayout = BookExportLayout.STACKED, arrangePagesAs = ScanMode.BOOK)
        assertEquals(listOf(listOf("a", "b"), listOf("c")), plan(three, book))
        // The layouts alone change nothing for ordinary pages.
        assertEquals(separate, plan(three, book.copy(arrangePagesAs = ScanMode.DOCUMENT)))
    }

    // ── Sheet planning ──────────────────────────────────────────────────────────

    @Test
    fun separatePagesKeepsEveryPageOnItsOwnSheet() {
        val pages = listOf(doc("d1"), front("f", "p1"), back("b", "p1"))
        assertEquals(listOf(listOf("d1"), listOf("f"), listOf("b")), plan(pages, PdfExportOptions()))
    }

    @Test
    fun idCopyJoinsBothSidesWhereTheCardStartsFrontFirst() {
        // Back captured (or moved) before the front still prints front first.
        val pages = listOf(doc("d1"), back("b1", "p1"), doc("d2"), front("f1", "p1"))
        for (layout in listOf(IdCardExportLayout.ID_COPY, IdCardExportLayout.LARGE_COPY)) {
            assertEquals(
                listOf(listOf("d1"), listOf("f1", "b1"), listOf("d2")),
                plan(pages, PdfExportOptions(idCardLayout = layout, pageSize = PdfPageSize.A4)),
            )
        }
    }

    @Test
    fun autoFitAndLargeCopyGiveEveryCardItsOwnSheet() {
        val pages = listOf(front("f1", "p1"), front("f2", "p2"), back("b2", "p2"))
        for (layout in listOf(IdCardExportLayout.ID_COPY, IdCardExportLayout.LARGE_COPY)) {
            assertEquals(
                listOf(listOf("f1"), listOf("f2", "b2")),
                plan(pages, PdfExportOptions(idCardLayout = layout)),
            )
        }
    }

    @Test
    fun consecutiveCardsShareAPaperSheetAndOtherPagesKeepTheirPlace() {
        val pages = listOf(
            front("f1", "p1"), back("b1", "p1"), front("f2", "p2"), back("b2", "p2"),
            doc("d"), front("f3", "p3"), back("b3", "p3"),
        )
        assertEquals(
            listOf(listOf("f1", "b1", "f2", "b2"), listOf("d"), listOf("f3", "b3")),
            plan(pages, PdfExportOptions(idCardLayout = IdCardExportLayout.ID_COPY, pageSize = PdfPageSize.A4)),
        )
    }

    // ── Real-size placement: auto fit ───────────────────────────────────────────

    @Test
    fun autoFitSheetHugsTheStackedSidesAtRealSize() {
        val sheet = place(listOf(LEVEL, LEVEL), PdfExportOptions())
        val (front, back) = sheet.cards
        for (card in sheet.cards) {
            assertEquals(242.65f, card.width, 0.2f)
            assertEquals(153.01f, card.height, 0.2f)
        }
        assertEquals(IdCardCopyLayout.SIDE_GAP_POINTS, back.top - front.bottom(), 0.01f)
        assertEquals(279f, sheet.pageWidthPoints.toFloat(), 1f)
        assertEquals(354f, sheet.pageHeightPoints.toFloat(), 1f)
        // Most of the sheet is card; on A4 it was 15%.
        val covered = sheet.cards.sumOf { (it.width * it.height).toDouble() }
        assertTrue(covered / (sheet.pageWidthPoints * sheet.pageHeightPoints) > 0.7)
    }

    @Test
    fun autoFitPutsUprightSidesNextToEachOther() {
        val (front, back) = place(listOf(UPRIGHT, UPRIGHT), PdfExportOptions()).cards
        assertEquals(front.top, back.top, 0.01f)
        assertTrue(back.left >= front.right())
    }

    @Test
    fun autoFitHonoursAForcedOrientationMarginsAndFooter() {
        for (sides in listOf(listOf(LEVEL), listOf(LEVEL, LEVEL), listOf(UPRIGHT), listOf(UPRIGHT, UPRIGHT), listOf(LEVEL, UPRIGHT))) {
            val portrait = place(sides, options(PdfPageSize.FIT, PdfPageOrientation.PORTRAIT))
            assertTrue(portrait.pageHeightPoints > portrait.pageWidthPoints)
            val landscape = place(sides, options(PdfPageSize.FIT, PdfPageOrientation.LANDSCAPE))
            assertTrue(landscape.pageWidthPoints > landscape.pageHeightPoints)
            for (sheet in listOf(portrait, landscape)) assertInside(sheet, margin = 48f, footer = 28f)
        }
    }

    // ── Real-size placement: paper ──────────────────────────────────────────────

    @Test
    fun paperSheetStartsAtTheTopWithTheSidesNextToEachOther() {
        for (margin in PdfPageMargin.entries) {
            val sheet = place(listOf(LEVEL, LEVEL), PdfExportOptions(pageSize = PdfPageSize.A4, margin = margin))
            val (front, back) = sheet.cards
            assertEquals(595, sheet.pageWidthPoints)
            assertEquals(842, sheet.pageHeightPoints)
            assertEquals(242.65f, front.width, 0.2f)
            assertEquals(front.top, back.top, 0.01f)
            assertTrue(back.left > front.right())
            assertEquals(if (margin == PdfPageMargin.LARGE) 48f else if (margin == PdfPageMargin.SMALL) 24f else 18f, front.top, 0.01f)
            // The pair is centred across the paper.
            assertEquals(front.left, 595f - back.right(), 0.01f)
        }
    }

    @Test
    fun narrowPaperStacksTheSides() {
        val (front, back) = place(listOf(LEVEL, LEVEL), PdfExportOptions(pageSize = PdfPageSize.A5)).cards
        assertEquals(242.65f, front.width, 0.2f)
        assertEquals(front.left, back.left, 0.01f)
        assertTrue(back.top > front.bottom())
    }

    @Test
    fun severalCardsFillASheetBeforeTheNextOneStartsAndNeverSplit() {
        val cards = List(9) { listOf(LEVEL, LEVEL) }
        val sheets = IdCardCopyLayout.sheets(cards, PdfExportOptions(pageSize = PdfPageSize.A4))
        assertEquals(listOf(4, 4, 1), sheets.map { it.cardCount })
        sheets.forEach { sheet ->
            assertEquals(sheet.cardCount * 2, sheet.placement.cards.size)
            assertInside(sheet.placement, margin = 18f, footer = 0f)
            assertEquals(18f, sheet.placement.cards.first().top, 0.01f)
        }
        // Front-only cards go two in a row.
        val fronts = IdCardCopyLayout.sheets(List(8) { listOf(LEVEL) }, PdfExportOptions(pageSize = PdfPageSize.A4))
        assertEquals(listOf(8), fronts.map { it.cardCount })
    }

    @Test
    fun everyPaperOrientationMarginAndCardShapeStaysInsideWithoutOverlapOrStretching() {
        val shapes = listOf(LEVEL, UPRIGHT, 1250 to 1000, 1000 to 1250, 1470 to 1000, 1900 to 1000, 1000 to 1900, 4000 to 900)
        for (size in PdfPageSize.entries) for (orientation in PdfPageOrientation.entries) for (margin in PdfPageMargin.entries) {
            val options = PdfExportOptions(
                pageSize = size, orientation = orientation, margin = margin, pageNumber = PdfPageNumber.BOTTOM_CENTER,
            )
            val cards = shapes.map { listOf(it, it) } + shapes.map { listOf(it) } + listOf(listOf(LEVEL, UPRIGHT))
            val sheets = IdCardCopyLayout.sheets(cards, options)
            assertEquals(cards.size, sheets.sumOf { it.cardCount })
            val sides = cards.flatten()
            sheets.flatMap { it.placement.cards }.zip(sides).forEach { (rect, side) ->
                assertEquals("$size", side.first.toFloat() / side.second, rect.width / rect.height, 0.01f)
            }
            sheets.forEach { sheet ->
                val inset = when (margin) { PdfPageMargin.NONE -> 18f; PdfPageMargin.SMALL -> 24f; PdfPageMargin.LARGE -> 48f }
                assertInside(sheet.placement, inset, footer = 28f)
                val rects = sheet.placement.cards
                for (a in rects.indices) for (b in a + 1 until rects.size) {
                    val apart = rects[a].right() <= rects[b].left + 0.01f || rects[b].right() <= rects[a].left + 0.01f ||
                        rects[a].bottom() <= rects[b].top + 0.01f || rects[b].bottom() <= rects[a].top + 0.01f
                    assertTrue("$size $orientation $margin: ${rects[a]} ${rects[b]}", apart)
                }
            }
        }
    }

    @Test
    fun cardsOfOtherFormatsCoverAnId1CardInTheirOwnShape() {
        // CR100 and ID-2 style shapes: never smaller than ID-1 in either direction, never stretched.
        for (shape in listOf(985 to 670, 1050 to 740, 1250 to 1000, 1900 to 1000, 670 to 985)) {
            val card = place(listOf(shape), PdfExportOptions()).cards.single()
            assertEquals(shape.first.toFloat() / shape.second, card.width / card.height, 0.005f)
            assertTrue(maxOf(card.width, card.height) >= IdCardCopyLayout.CARD_LONG_SIDE_POINTS - 0.01f)
            assertTrue(minOf(card.width, card.height) >= IdCardCopyLayout.CARD_SHORT_SIDE_POINTS - 0.01f)
            assertTrue(maxOf(card.width, card.height) <= IdCardCopyLayout.MAX_CARD_SIDE_POINTS + 0.01f)
        }
    }

    @Test
    fun cardsShrinkOnlyWhenThePaperIsTooSmall() {
        val sheet = place(
            listOf(LEVEL, LEVEL),
            PdfExportOptions(pageSize = PdfPageSize.POSTCARD, margin = PdfPageMargin.LARGE),
        )
        assertTrue(sheet.cards.first().width < 242f)
        assertInside(sheet, margin = 48f, footer = 0f)
    }

    private fun place(sides: List<Pair<Int, Int>>, options: PdfExportOptions) =
        IdCardCopyLayout.sheets(listOf(sides), options).single().placement

    private fun options(size: PdfPageSize, orientation: PdfPageOrientation) = PdfExportOptions(
        pageSize = size, orientation = orientation, margin = PdfPageMargin.LARGE, pageNumber = PdfPageNumber.BOTTOM_RIGHT,
    )

    private fun assertInside(sheet: IdCardCopyPlacement, margin: Float, footer: Float) = sheet.cards.forEach { card ->
        assertTrue("$card in $sheet", card.width > 0 && card.height > 0 && card.left >= margin - 0.01f && card.top >= margin - 0.01f)
        assertTrue("$card in $sheet", card.right() <= sheet.pageWidthPoints - margin + 0.01f)
        assertTrue("$card in $sheet", card.bottom() <= sheet.pageHeightPoints - margin - footer + 0.01f)
    }

    private fun PointRect.right() = left + width
    private fun PointRect.bottom() = top + height

    private fun plan(pages: List<ExportPageSource>, options: PdfExportOptions) =
        PdfSheetPlanner.plan(pages, options) { LEVEL }.map { it.imagePaths }

    private fun doc(path: String) = ExportPageSource(path)
    private fun front(path: String, pair: String) = ExportPageSource(path, pair, IdCardSide.FRONT)
    private fun back(path: String, pair: String) = ExportPageSource(path, pair, IdCardSide.BACK)

    private companion object {
        val LEVEL = 1600 to 1009
        val UPRIGHT = 1009 to 1600
    }
}
