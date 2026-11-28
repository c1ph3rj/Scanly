package `in`.c1ph3rj.scanly.data.export

import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSInteger
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.cos.COSString
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import java.util.Locale

/**
 * Adds an invisible, searchable text layer to pages of [document], the way OCR tools make
 * scanned PDFs searchable: the page keeps looking exactly the same, while PDF apps can find,
 * select and copy its words.
 *
 * Works at the COS level with a [GlyphlessFont] Type 0 font (Identity-H, every code drawn with
 * the same empty glyph, an identity ToUnicode map), so text in any script is written exactly as
 * recognized, without needing a font that has its glyphs. One font object is shared by all pages.
 */
internal class PdfTextLayerWriter(private val document: PDDocument) {
    private val fontName: COSName = COSName.getPDFName(GlyphlessFont.NAME)
    private val font: COSDictionary by lazy(::createFont)

    /** Saves the page's graphics state before its own content, so the layer starts from a clean state. */
    private val saveState: COSStream by lazy { stream("q\n") }

    /**
     * Adds [lines] (in points from the top left of the page box) to [page].
     * @return false when none of the lines had anything to write.
     */
    fun addTextLayer(page: PDPage, lines: List<PlacedTextLine>): Boolean {
        val box = page.mediaBox
        val resources = page.resources ?: PDResources().also { page.resources = it }
        val fonts = resources.cosObject.getDictionaryObject(COSName.FONT) as? COSDictionary
            ?: COSDictionary().also { resources.cosObject.setItem(COSName.FONT, it) }
        val resourceName = resourceNameFor(fonts)
        val operators = PdfTextLayerContent.build(
            lines = lines,
            pageLeft = box.lowerLeftX,
            pageTop = box.upperRightY,
            fontResourceName = resourceName.name,
        ) ?: return false
        fonts.setItem(resourceName, font)

        // The page's own content may leave the graphics state changed (Android's PDF writer
        // starts with a y-flip transform), so wrap it in q … Q and draw the text after it.
        val contents = COSArray().apply {
            add(saveState)
            when (val existing = page.cosObject.getDictionaryObject(COSName.CONTENTS)) {
                is COSStream -> add(existing)
                is COSArray -> addAll(existing)
                else -> Unit
            }
            add(stream("Q\nq\n${operators}Q\n"))
        }
        page.cosObject.setItem(COSName.CONTENTS, contents)
        return true
    }

    /** Our font's name in [fonts], avoiding a name the page already uses for another font. */
    private fun resourceNameFor(fonts: COSDictionary): COSName {
        var candidate = COSName.getPDFName(FONT_RESOURCE_NAME)
        var suffix = 2
        while (true) {
            val existing = fonts.getDictionaryObject(candidate)
            if (existing == null || existing === font) return candidate
            candidate = COSName.getPDFName("$FONT_RESOURCE_NAME$suffix")
            suffix++
        }
    }

    private fun createFont(): COSDictionary {
        val fontFile = document.document.createCOSStream().apply {
            setInt(COSName.LENGTH1, GlyphlessFont.bytes.size)
            createOutputStream(COSName.FLATE_DECODE).use { it.write(GlyphlessFont.bytes) }
        }
        val descriptor = COSDictionary().apply {
            setItem(COSName.TYPE, COSName.FONT_DESC)
            setItem(COSName.FONT_NAME, fontName)
            setInt(COSName.FLAGS, FIXED_PITCH_AND_SYMBOLIC)
            setItem(COSName.FONT_BBOX, integers(0, 0, GlyphlessFont.ADVANCE_WIDTH, GlyphlessFont.UNITS_PER_EM))
            setInt(COSName.ITALIC_ANGLE, 0)
            setInt(COSName.ASCENT, GlyphlessFont.UNITS_PER_EM)
            setInt(COSName.DESCENT, -1)
            setInt(COSName.CAP_HEIGHT, GlyphlessFont.UNITS_PER_EM)
            setInt(COSName.STEM_V, 80)
            setItem(COSName.FONT_FILE2, fontFile)
        }
        val systemInfo = COSDictionary().apply {
            setItem(COSName.REGISTRY, COSString("Adobe"))
            setItem(COSName.ORDERING, COSString("Identity"))
            setInt(COSName.SUPPLEMENT, 0)
        }
        // Every CID (a UTF-16 code unit) draws glyph 1, the empty one.
        val cidToGidMap = document.document.createCOSStream().apply {
            createOutputStream(COSName.FLATE_DECODE).use { output ->
                output.write(ByteArray(CID_COUNT * 2) { index -> if (index % 2 == 1) 1 else 0 })
            }
        }
        val descendant = COSDictionary().apply {
            setItem(COSName.TYPE, COSName.FONT)
            setItem(COSName.SUBTYPE, COSName.CID_FONT_TYPE2)
            setItem(COSName.BASE_FONT, fontName)
            setItem(COSName.CIDSYSTEMINFO, systemInfo)
            setItem(COSName.FONT_DESC, descriptor)
            setInt(COSName.DW, GlyphlessFont.ADVANCE_WIDTH)
            setItem(COSName.CID_TO_GID_MAP, cidToGidMap)
        }
        return COSDictionary().apply {
            setItem(COSName.TYPE, COSName.FONT)
            setItem(COSName.SUBTYPE, COSName.TYPE0)
            setItem(COSName.BASE_FONT, fontName)
            setItem(COSName.ENCODING, COSName.IDENTITY_H)
            setItem(COSName.DESCENDANT_FONTS, COSArray().apply { add(descendant) })
            setItem(COSName.TO_UNICODE, stream(identityToUnicodeCMap()))
        }
    }

    private fun stream(text: String): COSStream = document.document.createCOSStream().apply {
        createOutputStream(COSName.FLATE_DECODE).use { it.write(text.toByteArray(Charsets.US_ASCII)) }
    }

    private fun integers(vararg values: Int): COSArray = COSArray().apply {
        values.forEach { add(COSInteger.get(it.toLong())) }
    }

    internal companion object {
        const val FONT_RESOURCE_NAME = "ScanlyOcr"

        /** One CID per UTF-16 code unit. */
        private const val CID_COUNT = 0x1_0000

        /** FontDescriptor flags: FixedPitch (1) + Symbolic (4). */
        private const val FIXED_PITCH_AND_SYMBOLIC = 5

        /** bfrange sections may hold at most 100 entries. */
        private const val MAX_RANGES_PER_SECTION = 100

        /**
         * Maps every 2-byte code to the same UTF-16 code unit. Ranges stay within one high byte,
         * as the CMap format requires, so 256 ranges cover 0000–FFFF.
         */
        fun identityToUnicodeCMap(): String = buildString {
            append("/CIDInit /ProcSet findresource begin\n")
            append("12 dict begin\n")
            append("begincmap\n")
            append("/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n")
            append("/CMapName /Adobe-Identity-UCS def\n")
            append("/CMapType 2 def\n")
            append("1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n")
            (0..0xFF).chunked(MAX_RANGES_PER_SECTION).forEach { highBytes ->
                append(highBytes.size).append(" beginbfrange\n")
                highBytes.forEach { high ->
                    val prefix = String.format(Locale.ROOT, "%02X", high)
                    append('<').append(prefix).append("00> <").append(prefix).append("FF> <")
                        .append(prefix).append("00>\n")
                }
                append("endbfrange\n")
            }
            append("endcmap\n")
            append("CMapName currentdict /CMap defineresource pop\n")
            append("end\nend\n")
        }
    }
}
