package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.PageTextBlock
import `in`.c1ph3rj.scanly.domain.model.PageTextLine
import `in`.c1ph3rj.scanly.domain.model.TextBox
import java.math.BigDecimal
import java.text.Bidi
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * The text of one page for a searchable PDF: lines with boxes normalized (0..1) to the page
 * image the text was read from.
 */
internal data class SearchablePageText(
    val lines: List<PageTextLine>,
    /** Width / height of the image the text was read from; null when unknown. */
    val imageAspect: Float?,
) {
    /**
     * [lines] for an image drawn with [drawnAspect] (width / height). When the drawn image has
     * another shape than the one that was read (for example a raw capture whose rotation lives
     * in EXIF), the boxes cannot be trusted, so the same text is stacked down the page instead:
     * still searchable, just not over its words.
     */
    fun linesFor(drawnAspect: Float): List<PageTextLine> {
        val aspect = imageAspect ?: return lines
        if (drawnAspect <= 0f || abs(aspect - drawnAspect) / drawnAspect <= ASPECT_TOLERANCE) return lines
        return SearchableTextPlanner.stacked(lines.map { it.text })
    }

    private companion object {
        /** Rounding from downsampled decodes stays far below this; a 90° turn is far above it. */
        const val ASPECT_TOLERANCE = 0.03f
    }
}

/** A line of invisible text in PDF points, measured from the page's top left. */
internal data class PlacedTextLine(
    val text: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * Decides which text goes where on a page. Recognized lines keep their boxes. When the user
 * corrected the text, their words are what a PDF app should find, so the corrected words are
 * laid over the recognized lines: a word-level diff against the recognized words keeps every
 * unchanged word on its line, and puts each corrected or added word where the words it replaces
 * (or follows) were.
 */
internal object SearchableTextPlanner {
    private val separators = Regex("[\\p{Cc}\\p{Z}]+")

    fun plan(
        blocks: List<PageTextBlock>,
        userText: String?,
        imageWidth: Int,
        imageHeight: Int,
    ): SearchablePageText? {
        val recognized = blocks
            .map { block -> block.lines.mapNotNull(::cleaned) }
            .filter { it.isNotEmpty() }
        val lines = if (userText == null) recognized.flatten() else edited(userText, recognized)
        if (lines.isEmpty()) return null
        val aspect = if (imageWidth > 0 && imageHeight > 0) imageWidth.toFloat() / imageHeight else null
        return SearchablePageText(lines, aspect)
    }

    /** [texts] as lines stacked from the top of the page, for text that has no boxes. */
    fun stacked(texts: List<String>): List<PageTextLine> {
        if (texts.isEmpty()) return emptyList()
        val lineHeight = min(STACKED_LINE_HEIGHT, (1f - 2 * STACKED_MARGIN) / texts.size)
        return texts.mapIndexed { index, text ->
            val top = STACKED_MARGIN + index * lineHeight
            PageTextLine(text, TextBox(STACKED_MARGIN, top, 1f - STACKED_MARGIN, top + lineHeight))
        }
    }

    /** Maps normalized [lines] onto [target], the rectangle the page image is drawn in. */
    fun place(lines: List<PageTextLine>, target: PointRect): List<PlacedTextLine> = lines.map { line ->
        PlacedTextLine(
            text = line.text,
            left = target.left + line.box.left * target.width,
            top = target.top + line.box.top * target.height,
            width = line.box.width * target.width,
            height = line.box.height * target.height,
        )
    }

    private fun edited(userText: String, recognized: List<List<PageTextLine>>): List<PageTextLine> {
        val editedWords = words(userText)
        if (editedWords.isEmpty()) return emptyList()
        val lines = recognized.flatten()
        if (lines.isEmpty()) return stacked(userText.lines().map(::clean).filter(String::isNotEmpty))

        val lineOfWord = alignToLines(editedWords, lines)
        val buckets = List(lines.size) { mutableListOf<String>() }
        editedWords.forEachIndexed { index, word -> buckets[lineOfWord[index]] += word }
        return lines.zip(buckets).mapNotNull { (line, words) ->
            if (words.isEmpty()) null else line.copy(text = words.joinToString(" "))
        }
    }

    /**
     * For each edited word, the index of the recognized line it belongs on. Words also found in
     * the recognized text (longest common subsequence, ignoring case) keep their line; a run of
     * other words is spread over the recognized words it sits between, or joins the line of the
     * word before it when it was simply added.
     */
    private fun alignToLines(edited: List<String>, lines: List<PageTextLine>): IntArray {
        val originalKeys = mutableListOf<String>()
        val originalLines = mutableListOf<Int>()
        lines.forEachIndexed { lineIndex, line ->
            words(line.text).forEach { word ->
                originalKeys += key(word)
                originalLines += lineIndex
            }
        }
        val editedKeys = edited.map(::key)
        val match = IntArray(edited.size) { -1 }

        // Corrections are usually small: match the common start and end directly and run the
        // quadratic diff only on what lies between.
        var start = 0
        while (start < edited.size && start < originalKeys.size && editedKeys[start] == originalKeys[start]) {
            match[start] = start
            start++
        }
        var editedEnd = edited.size
        var originalEnd = originalKeys.size
        while (editedEnd > start && originalEnd > start && editedKeys[editedEnd - 1] == originalKeys[originalEnd - 1]) {
            editedEnd--
            originalEnd--
            match[editedEnd] = originalEnd
        }
        val rows = editedEnd - start
        val columns = originalEnd - start
        if (rows > 0 && columns > 0 && rows.toLong() * columns <= MAX_DIFF_CELLS) {
            val width = columns + 1
            val common = IntArray((rows + 1) * width)
            for (row in rows - 1 downTo 0) {
                for (column in columns - 1 downTo 0) {
                    common[row * width + column] = if (editedKeys[start + row] == originalKeys[start + column]) {
                        common[(row + 1) * width + column + 1] + 1
                    } else {
                        maxOf(common[(row + 1) * width + column], common[row * width + column + 1])
                    }
                }
            }
            var row = 0
            var column = 0
            while (row < rows && column < columns) {
                when {
                    editedKeys[start + row] == originalKeys[start + column] -> {
                        match[start + row] = start + column
                        row++
                        column++
                    }
                    common[(row + 1) * width + column] >= common[row * width + column + 1] -> row++
                    else -> column++
                }
            }
        }

        val lineOf = IntArray(edited.size)
        var index = 0
        while (index < edited.size) {
            if (match[index] >= 0) {
                lineOf[index] = originalLines[match[index]]
                index++
                continue
            }
            var runEnd = index
            while (runEnd < edited.size && match[runEnd] < 0) runEnd++
            val before = if (index > 0) match[index - 1] else -1
            val after = if (runEnd < edited.size) match[runEnd] else originalKeys.size
            val gapStart = before + 1
            val gapSize = after - gapStart
            val runSize = runEnd - index
            for (word in index until runEnd) {
                lineOf[word] = when {
                    gapSize > 0 -> originalLines[gapStart + (word - index) * gapSize / runSize]
                    before >= 0 -> originalLines[before]
                    else -> originalLines[after]
                }
            }
            index = runEnd
        }
        return lineOf
    }

    private fun key(word: String): String = Normalizer.normalize(word, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    private fun cleaned(line: PageTextLine): PageTextLine? {
        val text = clean(line.text)
        val box = TextBox(
            left = line.box.left.coerceIn(0f, 1f),
            top = line.box.top.coerceIn(0f, 1f),
            right = line.box.right.coerceIn(0f, 1f),
            bottom = line.box.bottom.coerceIn(0f, 1f),
        )
        if (text.isEmpty() || box.width <= 0f || box.height <= 0f) return null
        return PageTextLine(text, box)
    }

    private fun clean(text: String): String = text.replace(separators, " ").trim()

    private fun words(text: String): List<String> = clean(text).split(' ').filter(String::isNotEmpty)

    private const val STACKED_MARGIN = 0.05f
    private const val STACKED_LINE_HEIGHT = 0.03f

    /** Past about 1,200 × 1,200 changed words the diff would need too much memory; such pages spread by position. */
    private const val MAX_DIFF_CELLS = 1_500_000L
}

/**
 * PDF apps expect text in the order glyphs sit on the page and turn right-to-left runs back
 * into reading order when they extract or search it. Recognized lines are in reading (logical)
 * order, so right-to-left runs are reversed here — with brackets mirrored — before writing.
 */
internal object TextLayerBidi {
    private val mirrored = mapOf(
        '(' to ')', ')' to '(',
        '[' to ']', ']' to '[',
        '{' to '}', '}' to '{',
        '<' to '>', '>' to '<',
        '«' to '»', '»' to '«',
    )

    fun visualOrder(text: String): String {
        if (text.isEmpty()) return text
        val chars = text.toCharArray()
        if (!Bidi.requiresBidi(chars, 0, chars.size)) return text
        val bidi = Bidi(text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT)
        if (bidi.isLeftToRight) return text
        val runCount = bidi.runCount
        val levels = ByteArray(runCount)
        val runs = arrayOfNulls<Any>(runCount)
        for (index in 0 until runCount) {
            val level = bidi.getRunLevel(index)
            val run = text.substring(bidi.getRunStart(index), bidi.getRunLimit(index))
            levels[index] = level.toByte()
            runs[index] = if (level % 2 == 1) reversedMirrored(run) else run
        }
        Bidi.reorderVisually(levels, 0, runs, 0, runCount)
        return runs.joinToString("")
    }

    /** StringBuilder.reverse keeps surrogate pairs in order. */
    private fun reversedMirrored(run: String): String {
        val reversed = StringBuilder(run).reverse()
        for (index in reversed.indices) {
            mirrored[reversed[index]]?.let { reversed.setCharAt(index, it) }
        }
        return reversed.toString()
    }
}

/**
 * Content-stream operators that draw [PlacedTextLine]s as invisible text (render mode 3) in
 * [GlyphlessFont]: each line's font size is its box height and its horizontal scaling stretches
 * the line across its box, so selecting a word in a PDF app highlights roughly that word.
 * Characters are written as UTF-16 code units, which the font's ToUnicode map reads back.
 */
internal object PdfTextLayerContent {
    private val hexDigits = "0123456789ABCDEF".toCharArray()

    /**
     * @param pageLeft x of the page box's left edge.
     * @param pageTop y of the page box's top edge (PDF y grows upwards).
     * @return the operators, or null when no line has anything to write.
     */
    fun build(
        lines: List<PlacedTextLine>,
        pageLeft: Float,
        pageTop: Float,
        fontResourceName: String,
    ): String? {
        val content = StringBuilder()
        var written = 0
        lines.forEach { line ->
            val text = TextLayerBidi.visualOrder(Normalizer.normalize(line.text, Normalizer.Form.NFC))
            if (text.isEmpty() || line.width < MIN_EXTENT_POINTS || line.height < MIN_EXTENT_POINTS) return@forEach
            val fontSize = line.height
            val naturalWidth = text.length * GlyphlessFont.ADVANCE_WIDTH.toFloat() / GlyphlessFont.UNITS_PER_EM * fontSize
            val horizontalScale = 100f * line.width / naturalWidth
            val x = pageLeft + line.left
            val baseline = pageTop - line.top - line.height
            if (!horizontalScale.isFinite() || !x.isFinite() || !baseline.isFinite()) return@forEach

            if (written == 0) content.append("BT\n3 Tr\n")
            content.append('/').append(fontResourceName).append(' ').append(number(fontSize)).append(" Tf\n")
            content.append(number(horizontalScale)).append(" Tz\n")
            content.append("1 0 0 1 ").append(number(x)).append(' ').append(number(baseline)).append(" Tm\n")
            content.append('<')
            text.forEach { char ->
                val code = char.code
                content.append(hexDigits[code shr 12 and 0xF])
                    .append(hexDigits[code shr 8 and 0xF])
                    .append(hexDigits[code shr 4 and 0xF])
                    .append(hexDigits[code and 0xF])
            }
            content.append("> Tj\n")
            written++
        }
        if (written == 0) return null
        return content.append("ET\n").toString()
    }

    /** Up to three decimals, never in exponent form (PDF numbers have none). */
    internal fun number(value: Float): String {
        val rounded = Math.round(value.toDouble() * 1_000.0) / 1_000.0
        if (rounded == 0.0) return "0"
        return BigDecimal.valueOf(rounded).stripTrailingZeros().toPlainString()
    }

    /** Lines thinner or narrower than this (in points) cannot be selected anyway. */
    private const val MIN_EXTENT_POINTS = 0.5f
}
