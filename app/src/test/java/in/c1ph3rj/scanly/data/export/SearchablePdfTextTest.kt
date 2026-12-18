package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.PageTextBlock
import `in`.c1ph3rj.scanly.domain.model.PageTextLine
import `in`.c1ph3rj.scanly.domain.model.TextBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchablePdfTextTest {

    // ─── SearchableTextPlanner ──────────────────────────────────────────────────

    @Test
    fun recognizedLinesKeepTheirBoxesAndDropBlankOrEmptyLines() {
        val text = SearchableTextPlanner.plan(
            blocks = listOf(
                block(
                    line(" Invoice\t42 ", 0.1f, 0.1f, 0.5f, 0.15f),
                    line("   ", 0.1f, 0.2f, 0.5f, 0.25f),
                    line("No height", 0.1f, 0.3f, 0.5f, 0.3f),
                ),
                block(line("Total", -0.2f, 0.8f, 1.4f, 0.85f)),
            ),
            userText = null,
            imageWidth = 1_000,
            imageHeight = 2_000,
        )!!

        assertEquals(listOf("Invoice 42", "Total"), text.lines.map { it.text })
        assertEquals(TextBox(0.1f, 0.1f, 0.5f, 0.15f), text.lines[0].box)
        // Boxes that spill off the image are clamped to it.
        assertEquals(TextBox(0f, 0.8f, 1f, 0.85f), text.lines[1].box)
        assertEquals(0.5f, text.imageAspect!!, 0.0001f)
    }

    @Test
    fun pageWithoutTextHasNoLayer() {
        assertNull(SearchableTextPlanner.plan(emptyList(), userText = null, imageWidth = 10, imageHeight = 10))
        // The user cleared the text on purpose: nothing is written.
        assertNull(SearchableTextPlanner.plan(listOf(block(line("Hello", 0f, 0f, 1f, 0.1f))), "  \n ", 10, 10))
    }

    @Test
    fun correctedTextWithTheSameLineCountReplacesLineByLine() {
        val text = SearchableTextPlanner.plan(
            blocks = listOf(block(line("lnvoice", 0.1f, 0.1f, 0.4f, 0.15f), line("T0tal 10", 0.1f, 0.2f, 0.4f, 0.25f))),
            userText = "Invoice\nTotal 10",
            imageWidth = 0,
            imageHeight = 0,
        )!!

        assertEquals(listOf("Invoice", "Total 10"), text.lines.map { it.text })
        assertEquals(TextBox(0.1f, 0.2f, 0.4f, 0.25f), text.lines[1].box)
        assertNull(text.imageAspect)
    }

    @Test
    fun correctedProseIsSpreadOverEachBlocksLinesInOrder() {
        // Page text reflows prose, so a corrected paragraph has fewer lines than the page.
        val first = block(
            line("The quick brown", 0.1f, 0.10f, 0.9f, 0.12f),
            line("fox jumps over", 0.1f, 0.13f, 0.9f, 0.15f),
        )
        val second = block(line("Signed", 0.1f, 0.5f, 0.4f, 0.52f))
        val text = SearchableTextPlanner.plan(
            blocks = listOf(first, second),
            userText = "The quick brown fox jumps over the lazy dog\n\nSigned today",
            imageWidth = 100,
            imageHeight = 100,
        )!!

        assertEquals(
            listOf("The quick brown", "fox jumps over the lazy dog", "Signed today"),
            text.lines.map { it.text },
        )
        assertEquals(second.lines[0].box, text.lines[2].box)
    }

    @Test
    fun correctedTextThatMatchesNoStructureKeepsEveryWordInOrder() {
        val lines = listOf(
            line("alpha beta", 0f, 0.1f, 1f, 0.2f),
            line("gamma", 0f, 0.3f, 1f, 0.4f),
            line("delta epsilon zeta", 0f, 0.5f, 1f, 0.6f),
        )
        val text = SearchableTextPlanner.plan(
            blocks = listOf(block(*lines.toTypedArray())),
            userText = "alpha beta gamma\ndelta epsilon zeta eta theta\niota\nkappa",
            imageWidth = 100,
            imageHeight = 100,
        )!!

        assertEquals(
            "alpha beta gamma delta epsilon zeta eta theta iota kappa",
            text.lines.joinToString(" ") { it.text },
        )
        assertTrue(text.lines.all { placed -> lines.any { it.box == placed.box } })
    }

    @Test
    fun linesWhoseWordsTheUserDeletedGetNoText() {
        val header = line("Header", 0f, 0.1f, 1f, 0.2f)
        val body = line("Body text", 0f, 0.5f, 1f, 0.6f)
        val text = SearchableTextPlanner.plan(
            blocks = listOf(block(header, line("Junk ##", 0f, 0.3f, 1f, 0.4f), body)),
            userText = "Header\nBody text",
            imageWidth = 100,
            imageHeight = 100,
        )!!

        assertEquals(listOf(header, body), text.lines)
    }

    @Test
    fun correctedTextOnAPageWithNoRecognizedLinesIsStackedDownThePage() {
        val text = SearchableTextPlanner.plan(emptyList(), userText = "Typed by hand\nSecond line", 100, 100)!!

        assertEquals(listOf("Typed by hand", "Second line"), text.lines.map { it.text })
        val (top, bottom) = text.lines
        assertTrue(top.box.bottom <= bottom.box.top)
        assertTrue(text.lines.all { it.box.left >= 0f && it.box.right <= 1f && it.box.bottom <= 1f })
    }

    @Test
    fun boxesAreIgnoredWhenTheDrawnImageHasAnotherShape() {
        val read = SearchablePageText(listOf(line("Rotated since", 0.6f, 0.1f, 0.9f, 0.2f)), imageAspect = 0.75f)

        assertEquals(read.lines, read.linesFor(drawnAspect = 0.76f))
        val turned = read.linesFor(drawnAspect = 1.333f)
        assertEquals(listOf("Rotated since"), turned.map { it.text })
        assertEquals(SearchableTextPlanner.stacked(listOf("Rotated since")), turned)
    }

    @Test
    fun placeMapsNormalizedBoxesIntoTheDrawnImageRectangle() {
        val placed = SearchableTextPlanner.place(
            lines = listOf(line("Hi", 0.25f, 0.5f, 0.75f, 0.6f)),
            target = PointRect(left = 20f, top = 40f, width = 200f, height = 100f),
        ).single()

        assertEquals("Hi", placed.text)
        assertEquals(70f, placed.left, 0.001f)
        assertEquals(90f, placed.top, 0.001f)
        assertEquals(100f, placed.width, 0.001f)
        assertEquals(10f, placed.height, 0.001f)
    }

    // ─── TextLayerBidi ──────────────────────────────────────────────────────────

    @Test
    fun leftToRightTextIsWrittenAsIs() {
        assertEquals("Total: 1,250 (paid)", TextLayerBidi.visualOrder("Total: 1,250 (paid)"))
        assertEquals("नमस्ते दुनिया", TextLayerBidi.visualOrder("नमस्ते दुनिया"))
        assertEquals("", TextLayerBidi.visualOrder(""))
    }

    @Test
    fun rightToLeftTextIsWrittenInVisualOrderWithNumbersAndBracketsKeptReadable() {
        val logical = "مرحبا (عالم) 2026"
        val visual = TextLayerBidi.visualOrder(logical)

        // Same characters (brackets mirrored), numbers still read left to right.
        assertEquals(logical.length, visual.length)
        assertTrue(visual, visual.startsWith("2026 "))
        assertEquals("2026 (ملاع) ابحرم", visual)
    }

    // ─── PdfTextLayerContent ────────────────────────────────────────────────────

    @Test
    fun linesBecomeInvisibleTextStretchedOverTheirBoxes() {
        val content = PdfTextLayerContent.build(
            lines = listOf(PlacedTextLine("Hi", left = 10f, top = 20f, width = 40f, height = 10f)),
            pageLeft = 0f,
            pageTop = 800f,
            fontResourceName = "ScanlyOcr",
        )

        // Two code units at 0.5 em are 10 pt wide at 10 pt; 40 pt wide needs 400 % scaling.
        // The baseline sits on the box's bottom edge: 800 - 20 - 10.
        assertEquals(
            "BT\n3 Tr\n/ScanlyOcr 10 Tf\n400 Tz\n1 0 0 1 10 770 Tm\n<00480069> Tj\nET\n",
            content,
        )
    }

    @Test
    fun textIsWrittenAsUtf16CodeUnitsInNfc() {
        val content = PdfTextLayerContent.build(
            // "é" typed as e + combining acute, and an emoji outside the BMP.
            lines = listOf(PlacedTextLine("Café 😀", 0f, 0f, 100f, 10f)),
            pageLeft = 0f,
            pageTop = 100f,
            fontResourceName = "F",
        )!!

        assertTrue(content, content.contains("<00430061006600E90020D83DDE00> Tj"))
    }

    @Test
    fun pageBoxOffsetIsApplied() {
        val content = PdfTextLayerContent.build(
            lines = listOf(PlacedTextLine("A", left = 5f, top = 5f, width = 5f, height = 10f)),
            pageLeft = 100f,
            pageTop = 300f,
            fontResourceName = "F",
        )!!

        assertTrue(content, content.contains("1 0 0 1 105 285 Tm"))
    }

    @Test
    fun nothingToWriteGivesNoContent() {
        assertNull(PdfTextLayerContent.build(emptyList(), 0f, 100f, "F"))
        assertNull(
            PdfTextLayerContent.build(
                lines = listOf(PlacedTextLine("Tiny", 0f, 0f, width = 10f, height = 0.1f)),
                pageLeft = 0f,
                pageTop = 100f,
                fontResourceName = "F",
            ),
        )
    }

    @Test
    fun numbersHaveNoExponentAndAtMostThreeDecimals() {
        assertEquals("0", PdfTextLayerContent.number(0f))
        assertEquals("0", PdfTextLayerContent.number(-0.0001f))
        assertEquals("12.5", PdfTextLayerContent.number(12.5f))
        assertEquals("0.333", PdfTextLayerContent.number(1f / 3f))
        assertEquals("12000000", PdfTextLayerContent.number(1.2e7f))
        assertEquals("-3.25", PdfTextLayerContent.number(-3.25f))
    }

    private fun block(vararg lines: PageTextLine) = PageTextBlock(
        text = lines.joinToString(" ") { it.text },
        box = TextBox(0f, 0f, 1f, 1f),
        lines = lines.toList(),
    )

    private fun line(text: String, left: Float, top: Float, right: Float, bottom: Float) =
        PageTextLine(text, TextBox(left, top, right, bottom))
}
