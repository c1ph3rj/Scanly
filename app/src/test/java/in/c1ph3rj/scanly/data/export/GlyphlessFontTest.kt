package `in`.c1ph3rj.scanly.data.export

import com.tom_roush.fontbox.ttf.TTFParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class GlyphlessFontTest {
    private val font = GlyphlessFont.bytes
    private val buffer = ByteBuffer.wrap(font)

    @Test
    fun tableDirectoryIsSortedAlignedAndChecksummed() {
        assertEquals(0x0001_0000, buffer.getInt(0))
        val tableCount = buffer.getShort(4).toInt()
        assertEquals(6, tableCount)
        assertEquals(64, buffer.getShort(6).toInt()) // searchRange
        assertEquals(2, buffer.getShort(8).toInt()) // entrySelector
        assertEquals(32, buffer.getShort(10).toInt()) // rangeShift

        val tags = (0 until tableCount).map { index -> tag(12 + 16 * index) }
        assertEquals(listOf("glyf", "head", "hhea", "hmtx", "loca", "maxp"), tags)
        tables().forEach { (tag, table) ->
            val (offset, length) = table
            assertEquals("$tag offset is 4-byte aligned", 0, offset % 4)
            val data = font.copyOfRange(offset, offset + length).let { bytes ->
                // head's checksum is defined with checkSumAdjustment zeroed.
                if (tag == "head") bytes.also { ByteBuffer.wrap(it).putInt(8, 0) } else bytes
            }
            assertEquals("$tag checksum", GlyphlessFont.checksum(data), checksumOf(tag))
        }
        assertEquals("whole-font checksum", 0xB1B0AFBA.toInt(), GlyphlessFont.checksum(font))
    }

    @Test
    fun glyphsHaveNoAreaAndTheTextGlyphSpansTheEmBox() {
        val tables = tables()
        val (headOffset) = tables.getValue("head")
        assertEquals(0x5F0F3CF5, buffer.getInt(headOffset + 12))
        assertEquals(GlyphlessFont.UNITS_PER_EM, buffer.getShort(headOffset + 18).toInt())
        assertEquals(listOf(0, 0, 500, 1000), (0..3).map { buffer.getShort(headOffset + 36 + it * 2).toInt() })

        val (maxpOffset) = tables.getValue("maxp")
        assertEquals(GlyphlessFont.GLYPH_COUNT, buffer.getShort(maxpOffset + 4).toInt())

        // Glyph 0: a single point at the origin. Glyph 1: a line from (0, 0) to (500, 1000).
        val (locaOffset) = tables.getValue("loca")
        assertEquals(listOf(0, 8, 18), (0..2).map { buffer.getShort(locaOffset + it * 2).toInt() })
        val (glyfOffset, glyfLength) = tables.getValue("glyf")
        assertEquals(36, glyfLength)
        assertArrayEquals(
            byteArrayOf(
                0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0x31, 0,
                0, 1, 0, 0, 0, 0, 0x01, 0xF4.toByte(), 0x03, 0xE8.toByte(), 0, 1, 0, 0, 0x31, 0x01,
                0x01, 0xF4.toByte(), 0x03, 0xE8.toByte(),
            ),
            font.copyOfRange(glyfOffset, glyfOffset + glyfLength),
        )
    }

    @Test
    fun pdfBoxReadsTheFontAsAnEmbeddedTrueTypeFont() {
        val parsed = TTFParser(true).parse(font.inputStream())

        assertEquals(GlyphlessFont.GLYPH_COUNT, parsed.numberOfGlyphs)
        assertEquals(GlyphlessFont.UNITS_PER_EM, parsed.unitsPerEm)
        assertEquals(GlyphlessFont.ADVANCE_WIDTH, parsed.getAdvanceWidth(1))
        assertEquals(GlyphlessFont.ADVANCE_WIDTH, parsed.horizontalHeader.advanceWidthMax)
        // The text glyph's box is the whole em, which readers use for character boxes.
        val bounds = parsed.glyph.getGlyph(1).boundingBox
        assertEquals(listOf(0f, 0f, 500f, 1000f), listOf(bounds.lowerLeftX, bounds.lowerLeftY, bounds.upperRightX, bounds.upperRightY))
        assertEquals(2, parsed.glyph.getGlyph(1).description.pointCount)
    }

    private fun tag(offset: Int) = String(font, offset, 4, Charsets.US_ASCII)

    private fun checksumOf(tag: String): Int {
        val index = (0 until buffer.getShort(4)).first { tag(12 + 16 * it) == tag }
        return buffer.getInt(12 + 16 * index + 4)
    }

    /** Tag → (offset, length). */
    private fun tables(): Map<String, Pair<Int, Int>> =
        (0 until buffer.getShort(4)).associate { index ->
            val record = 12 + 16 * index
            tag(record) to (buffer.getInt(record + 8) to buffer.getInt(record + 12))
        }
}
