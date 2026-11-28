package `in`.c1ph3rj.scanly.data.export

import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSObject
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Builds PDFs with a text layer through PDFBox and checks what was written. The files are also
 * kept under `build/searchable-pdf-samples/` so other PDF engines can be pointed at them.
 */
class PdfTextLayerWriterTest {

    @Test
    fun textLayerIsWrappedAfterThePagesOwnContentAndSharesOneFont() {
        val file = writeSample("layout.pdf") { document ->
            val writer = PdfTextLayerWriter(document)
            val shared = PDResources()
            val first = flippedPage(document, shared)
            val second = flippedPage(document, shared)
            assertTrue(writer.addTextLayer(first, listOf(PlacedTextLine("Hello world", 50f, 50f, 100f, 20f))))
            assertTrue(writer.addTextLayer(second, listOf(PlacedTextLine("Second page", 50f, 700f, 200f, 30f))))
            assertFalse(writer.addTextLayer(second, emptyList()))
        }

        PDDocument.load(file).use { document ->
            val page = document.getPage(0)
            val streams = page.contentStreams.asSequence().map { String(it.toByteArray(), Charsets.US_ASCII) }.toList()
            assertEquals(3, streams.size)
            assertEquals("q\n", streams[0])
            assertTrue(streams[1].startsWith("1 0 0 -1 0 842 cm"))
            assertTrue(streams[2], streams[2].startsWith("Q\nq\nBT\n3 Tr\n/ScanlyOcr 20 Tf\n"))
            assertTrue(streams[2].endsWith("ET\nQ\n"))

            val fontReferences = (0 until document.numberOfPages).map { index ->
                fonts(document.getPage(index)).getItem(COSName.getPDFName("ScanlyOcr")) as COSObject
            }
            assertEquals(fontReferences[0].objectNumber, fontReferences[1].objectNumber)
        }
    }

    @Test
    fun fontIsAGlyphlessType0FontWithAnIdentityToUnicodeMap() {
        val file = writeSample("font.pdf") { document ->
            PdfTextLayerWriter(document).addTextLayer(
                flippedPage(document, PDResources()),
                listOf(PlacedTextLine("Font check", 10f, 10f, 100f, 12f)),
            )
        }

        PDDocument.load(file).use { document ->
            val font = fonts(document.getPage(0)).getDictionaryObject(COSName.getPDFName("ScanlyOcr")) as COSDictionary
            assertEquals(COSName.TYPE0, font.getCOSName(COSName.SUBTYPE))
            assertEquals(COSName.IDENTITY_H, font.getCOSName(COSName.ENCODING))
            assertEquals(GlyphlessFont.NAME, font.getCOSName(COSName.BASE_FONT).name)

            val descendant = (font.getDictionaryObject(COSName.DESCENDANT_FONTS) as COSArray).getObject(0) as COSDictionary
            assertEquals(COSName.CID_FONT_TYPE2, descendant.getCOSName(COSName.SUBTYPE))
            assertEquals(GlyphlessFont.ADVANCE_WIDTH, descendant.getInt(COSName.DW))
            val cidToGid = PDStream(descendant.getDictionaryObject(COSName.CID_TO_GID_MAP) as COSStream).toByteArray()
            assertEquals(0x2_0000, cidToGid.size)
            assertTrue(cidToGid.indices.all { index -> cidToGid[index] == (if (index % 2 == 1) 1.toByte() else 0.toByte()) })

            val descriptor = descendant.getDictionaryObject(COSName.FONT_DESC) as COSDictionary
            val fontFile = descriptor.getDictionaryObject(COSName.FONT_FILE2) as COSStream
            assertEquals(GlyphlessFont.bytes.size, fontFile.getInt(COSName.LENGTH1))
            assertArrayEquals(GlyphlessFont.bytes, PDStream(fontFile).toByteArray())

            val toUnicode = String(PDStream(font.getDictionaryObject(COSName.TO_UNICODE) as COSStream).toByteArray(), Charsets.US_ASCII)
            assertEquals(PdfTextLayerWriter.identityToUnicodeCMap(), toUnicode)
        }
    }

    @Test
    fun anExistingFontWithOurNameIsLeftAlone() {
        val file = writeSample("name-clash.pdf") { document ->
            val resources = PDResources()
            val theirs = COSDictionary().apply { setItem(COSName.TYPE, COSName.FONT) }
            resources.cosObject.setItem(COSName.FONT, COSDictionary().apply { setItem(COSName.getPDFName("ScanlyOcr"), theirs) })
            val page = flippedPage(document, resources)
            PdfTextLayerWriter(document).addTextLayer(page, listOf(PlacedTextLine("Clash", 10f, 10f, 50f, 10f)))
            val fonts = fonts(page)
            assertSame(theirs, fonts.getDictionaryObject(COSName.getPDFName("ScanlyOcr")))
            assertNotNull(fonts.getDictionaryObject(COSName.getPDFName("ScanlyOcr2")))
        }
        PDDocument.load(file).use { document ->
            val layer = document.getPage(0).contentStreams.asSequence().last()
            assertTrue(String(layer.toByteArray(), Charsets.US_ASCII).contains("/ScanlyOcr2 10 Tf"))
        }
    }

    @Test
    fun toUnicodeMapCoversEveryTwoByteCodeInValidSections() {
        val cmap = PdfTextLayerWriter.identityToUnicodeCMap()
        val sections = Regex("(\\d+) beginbfrange\\n((?:<[0-9A-F]{4}> <[0-9A-F]{4}> <[0-9A-F]{4}>\\n)+)endbfrange")
            .findAll(cmap).toList()

        assertEquals(listOf(100, 100, 56), sections.map { it.groupValues[1].toInt() })
        val ranges = sections.flatMap { it.groupValues[2].trim().lines() }
        assertEquals(256, ranges.size)
        assertEquals("<0000> <00FF> <0000>", ranges.first())
        assertEquals("<D800> <D8FF> <D800>", ranges[0xD8])
        assertEquals("<FF00> <FFFF> <FF00>", ranges.last())
        assertTrue(cmap.contains("1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange"))
    }

    /** Text in many scripts plus a visible box, for checking extraction with other engines. */
    @Test
    fun writesAMultiScriptSample() {
        val lines = listOf(
            "Invoice 2026-11-28 Total ₹1,250.00",
            "नमस्ते दुनिया — हिन्दी",
            "வணக்கம் உலகம்",
            "مرحبا بالعالم 2026",
            "你好，世界 こんにちは 안녕하세요",
            "สวัสดีชาวโลก",
            "Grüße · Ça va? Привет",
        )
        writeSample("multi-script.pdf") { document ->
            val page = flippedPage(document, PDResources())
            PdfTextLayerWriter(document).addTextLayer(
                page,
                lines.mapIndexed { index, text -> PlacedTextLine(text, 40f, 60f + index * 40f, 400f, 24f) },
            )
        }
    }

    private fun writeSample(name: String, build: (PDDocument) -> Unit): File {
        val file = File(SAMPLE_DIRECTORY, name)
        file.parentFile?.mkdirs()
        PDDocument().use { document ->
            build(document)
            document.save(file)
        }
        return file
    }

    /**
     * An A4 page whose content flips the y axis and never restores it, like Android's PDF
     * writer, then draws a box at (50, 50) from the top left.
     */
    private fun flippedPage(document: PDDocument, resources: PDResources): PDPage {
        val page = PDPage(PDRectangle.A4)
        page.resources = resources
        val content = document.document.createCOSStream()
        content.createOutputStream(COSName.FLATE_DECODE).use {
            it.write("1 0 0 -1 0 842 cm\n0.2 0.4 0.9 rg\n50 50 100 20 re f\n".toByteArray(Charsets.US_ASCII))
        }
        page.cosObject.setItem(COSName.CONTENTS, content)
        document.addPage(page)
        return page
    }

    private fun fonts(page: PDPage): COSDictionary =
        page.resources.cosObject.getDictionaryObject(COSName.FONT) as COSDictionary

    private companion object {
        val SAMPLE_DIRECTORY = File("build/searchable-pdf-samples")
    }
}
