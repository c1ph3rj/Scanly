package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageOrientation
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** A rectangle in PDF points, origin at the page's top left. */
internal data class PointRect(val left: Float, val top: Float, val width: Float, val height: Float)

internal data class IdCardCopyPlacement(
    val pageWidthPoints: Int,
    val pageHeightPoints: Int,
    val cards: List<PointRect>,
)

/** One ID copy sheet: how many of the cards it takes, and where each of their sides goes. */
internal data class IdCardCopySheet(val cardCount: Int, val placement: IdCardCopyPlacement)

/**
 * Places ID cards at their real printed size.
 *
 * - Auto fit: one sheet per card, cut to the card's sides plus a margin, so it fills the screen.
 * - Paper sizes: like a photocopy. Cards start at the top of the sheet and fill it row by row,
 *   front and back side by side when the paper is wide enough, else stacked. A card's sides are
 *   never split over two sheets, and cards only shrink when the paper is too small for one.
 */
internal object IdCardCopyLayout {
    /** ISO/IEC 7810 ID-1 in PDF points (1/72 in). */
    const val CARD_LONG_SIDE_POINTS = 85.60f / 25.4f * 72f
    const val CARD_SHORT_SIDE_POINTS = 53.98f / 25.4f * 72f

    /** Longest card side: ID-3 (125 mm). Anything longer is not a card and must not fill the sheet. */
    const val MAX_CARD_SIDE_POINTS = 125f / 25.4f * 72f

    /** Between the sides of one card: about 4 mm, so a pair fits an A4 width even with big margins. */
    const val SIDE_GAP_POINTS = 12f

    /** Between two cards: wider, so it is clear which sides belong together. */
    const val CARD_GAP_POINTS = 24f

    /** Kept clear even with "no margin": home printers cannot reach the paper's edge. */
    const val MIN_MARGIN_POINTS = 18

    /** Auto fit with a forced orientation pads the sheet at least to this long/short ratio. */
    private const val FORCED_ORIENTATION_RATIO = 1.2f

    /** @param cards each card's side sizes (width x height in pixels), front first. */
    fun sheets(cards: List<List<Pair<Int, Int>>>, options: PdfExportOptions): List<IdCardCopySheet> {
        require(cards.all { it.isNotEmpty() }) { "An ID card needs at least one side." }
        val page = PdfPageLayoutResolver.resolve(1, 1, options)
        val margin = max(page.marginPoints, MIN_MARGIN_POINTS)
        val sides = cards.map { card -> card.map { (width, height) -> cardSize(width, height) } }
        return if (options.pageSize == PdfPageSize.FIT) {
            sides.map { IdCardCopySheet(1, fitted(it, options.orientation, margin, page.footerPoints)) }
        } else {
            packed(sides, page, margin)
        }
    }

    /**
     * Printed size of a card, always in the photo's own proportions. A photo only tells the shape,
     * not the size, so every card is scaled until it covers an ID-1 card: a true ID-1 card prints
     * at 85.6 mm, and squarer or longer cards, which in practice are the bigger formats (CR100,
     * ID-2, badges), grow in one direction instead of being squeezed into the ID-1 outline.
     */
    private fun cardSize(width: Int, height: Int): Size {
        val long = max(width, height).coerceAtLeast(1).toFloat()
        val short = min(width, height).coerceAtLeast(1).toFloat()
        val scale = min(
            max(CARD_LONG_SIDE_POINTS / long, CARD_SHORT_SIDE_POINTS / short),
            MAX_CARD_SIDE_POINTS / long,
        )
        return Size(width * scale, height * scale)
    }

    private fun fitted(
        sides: List<Size>,
        orientation: PdfPageOrientation,
        margin: Int,
        footer: Int,
    ): IdCardCopyPlacement {
        fun pageOf(block: Block) = Size(block.width + margin * 2, block.height + margin * 2 + footer)
        // Auto keeps the sheet compact: level cards go above each other, upright ones side by side.
        val block = listOf(column(sides), row(sides)).minBy { candidate ->
            val page = pageOf(candidate)
            when (orientation) {
                PdfPageOrientation.AUTO -> max(page.width, page.height) / min(page.width, page.height)
                PdfPageOrientation.PORTRAIT -> page.width / page.height
                PdfPageOrientation.LANDSCAPE -> page.height / page.width
            }
        }
        val page = pageOf(block)
        val width = ceil(
            if (orientation == PdfPageOrientation.LANDSCAPE) max(page.width, page.height * FORCED_ORIENTATION_RATIO) else page.width,
        ).toInt()
        val height = ceil(
            if (orientation == PdfPageOrientation.PORTRAIT) max(page.height, page.width * FORCED_ORIENTATION_RATIO) else page.height,
        ).toInt()
        return IdCardCopyPlacement(
            width, height,
            block.placed(left = (width - block.width) / 2f, top = (height - footer - block.height) / 2f),
        )
    }

    private fun packed(cards: List<List<Size>>, page: PdfPageLayout, margin: Int): List<IdCardCopySheet> {
        val width = (page.pageWidthPoints - margin * 2).toFloat().coerceAtLeast(1f)
        val height = (page.pageHeightPoints - margin * 2 - page.footerPoints).toFloat().coerceAtLeast(1f)
        val blocks = cards.map { sides ->
            listOf(row(sides), column(sides)).let { options ->
                options.firstOrNull { it.width <= width && it.height <= height }
                    // Too small a sheet for this card: the arrangement that shrinks it least.
                    ?: options.map { it.scaled(min(width / it.width, height / it.height)) }.maxBy { it.scale }
            }
        }

        val sheets = mutableListOf<IdCardCopySheet>()
        val placed = mutableListOf<Placed>()
        var rowTop = 0f
        var rowHeight = 0f
        var rowRight = 0f
        fun finishSheet() {
            if (placed.isEmpty()) return
            // Rows share one left edge, with the widest of them centred on the paper.
            val left = margin + (width - placed.maxOf { it.left + it.block.width }) / 2f
            sheets += IdCardCopySheet(
                placed.size,
                IdCardCopyPlacement(
                    page.pageWidthPoints, page.pageHeightPoints,
                    placed.flatMap { it.block.placed(left + it.left, margin + it.top) },
                ),
            )
            placed.clear()
            rowTop = 0f
            rowHeight = 0f
            rowRight = 0f
        }
        for (block in blocks) {
            if (placed.isNotEmpty() && rowRight + CARD_GAP_POINTS + block.width > width) {
                rowTop += rowHeight + CARD_GAP_POINTS
                rowHeight = 0f
                rowRight = 0f
            }
            if (placed.isNotEmpty() && rowTop + block.height > height) finishSheet()
            val left = if (rowRight == 0f) 0f else rowRight + CARD_GAP_POINTS
            placed += Placed(block, left, rowTop)
            rowRight = left + block.width
            rowHeight = max(rowHeight, block.height)
        }
        finishSheet()
        return sheets
    }

    private fun row(sides: List<Size>): Block {
        var left = 0f
        return Block(
            sides.map { side ->
                PointRect(left, 0f, side.width, side.height).also { left += side.width + SIDE_GAP_POINTS }
            },
        )
    }

    private fun column(sides: List<Size>): Block {
        val width = sides.maxOf { it.width }
        var top = 0f
        return Block(
            sides.map { side ->
                PointRect((width - side.width) / 2f, top, side.width, side.height)
                    .also { top += side.height + SIDE_GAP_POINTS }
            },
        )
    }

    private data class Size(val width: Float, val height: Float)

    private class Placed(val block: Block, val left: Float, val top: Float)

    /** One card's sides, relative to the block's top left. */
    private class Block(private val sides: List<PointRect>, val scale: Float = 1f) {
        val width = sides.maxOf { it.left + it.width }
        val height = sides.maxOf { it.top + it.height }

        fun scaled(by: Float) = Block(
            sides.map { PointRect(it.left * by, it.top * by, it.width * by, it.height * by) },
            scale * by,
        )

        fun placed(left: Float, top: Float) = sides.map { it.copy(left = it.left + left, top = it.top + top) }
    }
}
