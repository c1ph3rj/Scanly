package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.core.processing.PageBox
import `in`.c1ph3rj.scanly.core.processing.PageContent
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMarginMatcherTest {
    private fun content(left: Float, top: Float, right: Float, bottom: Float, ink: PageBox? = null): PageContent {
        val body = PageBox(left, top, right, bottom)
        return PageContent(ink ?: body, body, PAPER)
    }

    private fun page(path: String, content: PageContent?, width: Int = 1000, height: Int = 1400, facing: Int = 0, group: String = "doc") =
        MarginPage(path, width, height, content, group, facing)

    /** Where the text ends up, in fractions of the frame. */
    private fun MatchedPage.place(box: PageBox) = PageBox(
        image.left + image.width * box.left,
        image.top + image.height * box.top,
        image.left + image.width * box.right,
        image.top + image.height * box.bottom,
    )

    @Test
    fun shiftedPagesEndUpWithTheSameMargins() {
        val pages = listOf(
            page("a", content(.10f, .10f, .90f, .90f)),
            page("b", content(.14f, .13f, .94f, .93f)),
            page("c", content(.08f, .08f, .88f, .88f)),
        )
        val matched = PageMarginMatcher.match(pages)
        pages.forEach { page ->
            val placed = matched.getValue(page.path).place(checkNotNull(page.content).body)
            assertEquals(.10f, placed.left, .002f)
            assertEquals(.10f, placed.top, .002f)
            assertEquals(.90f, placed.right, .002f)
        }
    }

    @Test
    fun pagesWithSlightlyDifferentCropsGetOneShapeWithoutBeingStretched() {
        val pages = listOf(
            page("a", content(.1f, .1f, .9f, .9f)),
            page("b", content(.12f, .1f, .88f, .9f), width = 1050, height = 1430),
            page("c", content(.1f, .1f, .9f, .9f), width = 1000, height = 1420),
        )
        val matched = PageMarginMatcher.match(pages)
        assertEquals(1, matched.values.map { it.frameWidth to it.frameHeight }.toSet().size)
        pages.forEach { page ->
            val match = matched.getValue(page.path)
            val drawnRatio = match.image.height * match.frameHeight / (match.image.width * match.frameWidth)
            assertEquals(page.height.toFloat() / page.width, drawnRatio, .005f)
        }
    }

    @Test
    fun aShortLastPageAndALowChapterOpeningKeepTheirOwnHeight() {
        val full = content(.1f, .1f, .9f, .9f)
        val last = content(.12f, .1f, .5f, .2f)
        val chapter = content(.1f, .4f, .9f, .9f)
        val matched = PageMarginMatcher.match(
            listOf(page("a", full), page("b", full), page("c", full), page("last", last), page("chapter", chapter)),
        )
        val lastPlaced = matched.getValue("last").place(last.body)
        assertEquals(.1f, lastPlaced.left, .002f)
        assertEquals(.38f, lastPlaced.width, .002f)
        assertEquals(.4f, matched.getValue("chapter").place(chapter.body).top, .002f)
    }

    @Test
    fun inkOutsideTheTextBlockNeverLeavesThePage() {
        val body = content(.1f, .1f, .9f, .9f)
        val noted = content(.17f, .1f, .97f, .9f, ink = PageBox(.02f, .1f, .98f, .97f))
        val matched = PageMarginMatcher.match(listOf(page("a", body), page("b", body), page("c", noted)))
        val ink = matched.getValue("c").place(noted.ink)
        assertTrue(ink.left >= -.0001f && ink.right <= 1.0001f && ink.top >= -.0001f && ink.bottom <= 1.0001f)
    }

    @Test
    fun facingBookPagesKeepTheirMirroredSideMargins() {
        val left = content(.08f, .1f, .80f, .9f)
        val right = content(.20f, .1f, .92f, .9f)
        val matched = PageMarginMatcher.match(
            listOf(page("1", left, facing = 0), page("2", right, facing = 1), page("3", left, facing = 0), page("4", right, facing = 1)),
        )
        assertEquals(.08f, matched.getValue("3").place(left.body).left, .002f)
        assertEquals(.20f, matched.getValue("4").place(right.body).left, .002f)
    }

    @Test
    fun onlySimilarPagesOfTheSameDocumentAreMatched() {
        val text = content(.1f, .1f, .9f, .9f)
        val matched = PageMarginMatcher.match(
            listOf(page("a", text), page("wide", text, width = 1400, height = 1000), page("other", text, group = "other")),
        )
        assertTrue(matched.isEmpty())
    }

    @Test
    fun aPageWithoutTextIsCentredInTheSharedShape() {
        val text = content(.1f, .1f, .9f, .9f)
        val matched = PageMarginMatcher.match(listOf(page("a", text), page("b", text), page("photo", null, height = 1450)))
        val image = matched.getValue("photo").image
        assertEquals(1f - image.left, image.left + image.width, .001f)
        assertTrue(image.height <= 1.001f)
    }

    @Test
    fun plannerGivesMatchedPagesTheSameSheetAndPlacesTheWholeImage() {
        val contents = mapOf("a" to content(.1f, .1f, .9f, .9f), "b" to content(.14f, .1f, .94f, .9f))
        val sizes = mapOf("a" to (1000 to 1400), "b" to (1020 to 1400))
        val sources = listOf("a", "b").map { ExportPageSource(it, documentId = "doc") }
        val sheets = PdfSheetPlanner.plan(
            sources, PdfExportOptions(pageSize = PdfPageSize.FIT, matchMargins = true), contents::get, sizes::getValue,
        ).map { it as PdfSheet.Combined }
        assertEquals(1, sheets.map { it.placement }.toSet().size)
        val lefts = sheets.map { sheet ->
            val image = sheet.imageRect(0)
            image.left + image.width * checkNotNull(contents[sheet.imagePaths.single()]).body.left
        }
        assertEquals(lefts[0], lefts[1], .5f)
    }

    @Test
    fun plannerLeavesPagesAloneWhenTheOptionIsOff() {
        val sheets = PdfSheetPlanner.plan(listOf(ExportPageSource("a"), ExportPageSource("b")), PdfExportOptions(), { error("Content must not be read") }) { 1 to 1 }
        assertEquals(listOf(PdfSheet.Single("a"), PdfSheet.Single("b")), sheets)
    }

    private companion object {
        const val PAPER = -1
    }
}
