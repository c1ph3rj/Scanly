package `in`.c1ph3rj.scanly.data.export

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * A minimal TrueType font whose glyphs draw nothing, for the invisible text layer of a
 * searchable PDF (the approach Tesseract and OCRmyPDF use, under the same font name).
 *
 * The PDF maps every character code to glyph 1 and carries the real characters in a ToUnicode
 * map, so one tiny font covers every script without shipping glyph outlines. No glyph has any
 * area, so nothing could show even if a reader ignored the invisible render mode:
 * - glyph 1 is [ADVANCE_WIDTH] wide and its outline is a single line from the origin to the top
 *   of the em box. Readers that size characters from the glyph outline (PDFium: Chrome, Android)
 *   then get full-height character boxes, so selections highlight the whole line;
 * - glyph 0 (.notdef) is a single point, which keeps it well-formed.
 */
internal object GlyphlessFont {
    const val NAME = "GlyphLessFont"
    const val UNITS_PER_EM = 1_000

    /** Advance of glyph 1 in font units; text width is (code units × this / 1000) × font size. */
    const val ADVANCE_WIDTH = 500

    const val GLYPH_COUNT = 2

    /** The font program, built once; callers must not modify it. */
    val bytes: ByteArray by lazy(::build)

    private fun build(): ByteArray {
        // Sorted by tag, as the table directory requires.
        val tables = sortedMapOf(
            "glyf" to glyf(),
            "head" to head(),
            "hhea" to hhea(),
            "hmtx" to hmtx(),
            "loca" to loca(),
            "maxp" to maxp(),
        )
        val directorySize = 12 + 16 * tables.size
        val offsets = mutableMapOf<String, Int>()
        var offset = directorySize
        tables.forEach { (tag, data) ->
            offsets[tag] = offset
            offset += padded(data.size)
        }

        val font = ByteBuffer.allocate(offset).order(ByteOrder.BIG_ENDIAN)
        val entrySelector = Integer.numberOfTrailingZeros(Integer.highestOneBit(tables.size))
        val searchRange = Integer.highestOneBit(tables.size) * 16
        font.putInt(0x0001_0000) // sfnt version 1.0 (TrueType outlines)
        font.putShort(tables.size.toShort())
        font.putShort(searchRange.toShort())
        font.putShort(entrySelector.toShort())
        font.putShort((tables.size * 16 - searchRange).toShort())
        tables.forEach { (tag, data) ->
            font.put(tag.toByteArray(Charsets.US_ASCII))
            font.putInt(checksum(data))
            font.putInt(offsets.getValue(tag))
            font.putInt(data.size)
        }
        tables.forEach { (tag, data) ->
            font.position(offsets.getValue(tag))
            font.put(data)
        }
        val bytes = font.array()

        // head.checkSumAdjustment makes the whole file sum to 0xB1B0AFBA.
        val adjustment = (0xB1B0AFBAL - (checksum(bytes).toLong() and 0xFFFF_FFFFL)).toInt()
        ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            .putInt(offsets.getValue("head") + HEAD_CHECKSUM_ADJUSTMENT_OFFSET, adjustment)
        return bytes
    }

    private fun glyf(): ByteArray = table(NOTDEF_GLYPH_BYTES + TEXT_GLYPH_BYTES) {
        // Glyph 0 (.notdef): one contour of one on-curve point at the origin.
        putShort(1) // numberOfContours
        putShort(0); putShort(0); putShort(0); putShort(0) // xMin, yMin, xMax, yMax
        putShort(0) // endPtsOfContours[0]
        putShort(0) // instructionLength
        put(0x31) // ON_CURVE | X_IS_SAME | Y_IS_SAME: the point is (0, 0), no coordinate bytes
        put(0) // pad to an even length for the short loca format

        // Glyph 1: one contour of two on-curve points, (0, 0) and (width, em): a line, no area.
        putShort(1) // numberOfContours
        putShort(0); putShort(0) // xMin, yMin
        putShort(ADVANCE_WIDTH.toShort()); putShort(UNITS_PER_EM.toShort()) // xMax, yMax
        putShort(1) // endPtsOfContours[0]
        putShort(0) // instructionLength
        put(0x31) // first point: (0, 0)
        put(0x01) // second point: ON_CURVE, x and y as 16-bit deltas
        putShort(ADVANCE_WIDTH.toShort()) // x delta
        putShort(UNITS_PER_EM.toShort()) // y delta
    }

    private fun head(): ByteArray = table(54) {
        putShort(1); putShort(0) // version 1.0
        putInt(0x0001_0000) // fontRevision
        putInt(0) // checkSumAdjustment, patched once the whole font exists
        putInt(0x5F0F3CF5) // magicNumber
        putShort(0x000B) // flags: baseline at y=0, lsb at x=0, integer ppem
        putShort(UNITS_PER_EM.toShort())
        putLong(0) // created
        putLong(0) // modified
        putShort(0); putShort(0) // xMin, yMin of all glyphs
        putShort(ADVANCE_WIDTH.toShort()); putShort(UNITS_PER_EM.toShort()) // xMax, yMax
        putShort(0) // macStyle
        putShort(3) // lowestRecPPEM
        putShort(2) // fontDirectionHint
        putShort(0) // indexToLocFormat: short offsets
        putShort(0) // glyphDataFormat
    }

    private fun hhea(): ByteArray = table(36) {
        putShort(1); putShort(0) // version 1.0
        putShort(UNITS_PER_EM.toShort()) // ascender
        putShort(0) // descender
        putShort(0) // lineGap
        putShort(ADVANCE_WIDTH.toShort()) // advanceWidthMax
        putShort(0) // minLeftSideBearing
        putShort(0) // minRightSideBearing: glyph 1 spans its whole advance
        putShort(ADVANCE_WIDTH.toShort()) // xMaxExtent
        putShort(1); putShort(0); putShort(0) // caretSlopeRise, caretSlopeRun, caretOffset
        putShort(0); putShort(0); putShort(0); putShort(0) // reserved
        putShort(0) // metricDataFormat
        putShort(GLYPH_COUNT.toShort()) // numberOfHMetrics
    }

    private fun hmtx(): ByteArray = table(4 * GLYPH_COUNT) {
        repeat(GLYPH_COUNT) {
            putShort(ADVANCE_WIDTH.toShort())
            putShort(0) // left side bearing
        }
    }

    /** Short offsets (byte offset / 2) of glyph 0, glyph 1 and the end of the glyf table. */
    private fun loca(): ByteArray = table(2 * (GLYPH_COUNT + 1)) {
        putShort(0)
        putShort((NOTDEF_GLYPH_BYTES / 2).toShort())
        putShort(((NOTDEF_GLYPH_BYTES + TEXT_GLYPH_BYTES) / 2).toShort())
    }

    private fun maxp(): ByteArray = table(32) {
        putInt(0x0001_0000) // version 1.0
        putShort(GLYPH_COUNT.toShort())
        putShort(2) // maxPoints
        putShort(1) // maxContours
        putShort(0) // maxCompositePoints
        putShort(0) // maxCompositeContours
        putShort(2) // maxZones
        repeat(8) { putShort(0) } // twilight points … component depth: no hinting, no composites
    }

    private inline fun table(size: Int, write: ByteBuffer.() -> Unit): ByteArray {
        val buffer = ByteBuffer.allocate(size).order(ByteOrder.BIG_ENDIAN)
        buffer.write()
        check(buffer.position() == size) { "Font table size mismatch: wrote ${buffer.position()} of $size bytes." }
        return buffer.array()
    }

    private fun padded(size: Int): Int = (size + 3) and 3.inv()

    /** Sum of big-endian 32-bit words, the data zero-padded to a multiple of four bytes. */
    internal fun checksum(data: ByteArray): Int {
        val buffer = ByteBuffer.wrap(data.copyOf(padded(data.size))).order(ByteOrder.BIG_ENDIAN)
        var sum = 0
        while (buffer.hasRemaining()) sum += buffer.getInt()
        return sum
    }

    private const val NOTDEF_GLYPH_BYTES = 16
    private const val TEXT_GLYPH_BYTES = 20
    private const val HEAD_CHECKSUM_ADJUSTMENT_OFFSET = 8
}
