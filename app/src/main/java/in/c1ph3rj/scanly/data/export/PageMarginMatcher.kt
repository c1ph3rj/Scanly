package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.core.processing.PageContent
import kotlin.math.abs

/**
 * Where one page's image goes so its text lines up with the other pages.
 *
 * @property frameWidth and [frameHeight] the shape every page of the group gets, in pixels.
 * @property image where the image goes, in fractions of the frame. It can reach past the frame (only
 *   empty paper does) or leave a strip of it bare, which is filled with [paperColor].
 */
internal data class MatchedPage(
    val frameWidth: Int,
    val frameHeight: Int,
    val image: PointRect,
    val paperColor: Int,
)

/** One page to line up. [group] keeps documents apart; [facing] is 0 or 1 for a book's left and right pages. */
internal data class MarginPage(
    val path: String,
    val width: Int,
    val height: Int,
    val content: PageContent?,
    val group: String?,
    val facing: Int = 0,
)

/**
 * Lines up the text of pages that belong together: same page shape, same side and top margins, and
 * the same text width where it was already close. A page that is really different (a short column,
 * a chapter opening lower down, a photo) keeps its own place, and ink is never pushed off the page.
 */
internal object PageMarginMatcher {
    /** Pages whose height-to-width ratio differs by more than this are not the same kind of page. */
    private const val SAME_SHAPE = 0.08f

    /** Farthest a page moves, and most it is resized, in fractions of the page width. */
    private const val MAX_SHIFT = 0.09f
    private const val MAX_RESIZE = 0.08f

    private class Placed(val page: MarginPage, val scale: Float, val x: Float, val y: Float) {
        val content = checkNotNull(page.content)
        val aspect = page.height.toFloat() / page.width
        val bodyLeft = x + scale * content.body.left
        val bodyRight = x + scale * content.body.right
        val bodyTop = y + scale * aspect * content.body.top
        val bodyWidth = scale * content.body.width
    }

    fun match(pages: List<MarginPage>): Map<String, MatchedPage> =
        pages.groupBy { it.group }.values
            .flatMap(::sameShape)
            .filter { it.size > 1 }
            .flatMap(::matchGroup)
            .toMap()

    private fun sameShape(pages: List<MarginPage>): List<List<MarginPage>> {
        val groups = ArrayList<MutableList<MarginPage>>()
        for (page in pages) {
            val aspect = page.height.toFloat() / page.width
            val group = groups.firstOrNull { group ->
                val first = group.first().run { height.toFloat() / width }
                abs(aspect / first - 1f) <= SAME_SHAPE
            }
            if (group != null) group += page else groups += mutableListOf(page)
        }
        return groups
    }

    private fun matchGroup(pages: List<MarginPage>): List<Pair<String, MatchedPage>> {
        // The frame is 1 wide and this tall; everything below is in that unit.
        val frameAspect = pages.map { it.height.toFloat() / it.width }.median()
        val frameWidth = pages.map { it.width.toFloat() }.median().toInt().coerceAtLeast(1)
        val frameHeight = (frameWidth * frameAspect).toInt().coerceAtLeast(1)

        val placed = pages.filter { it.content != null }.map { page ->
            val (scale, x, y) = page.fitted(frameAspect)
            Placed(page, scale, x, y)
        }
        val targets = placed.groupBy { it.page.facing }.mapValues { (_, side) -> Target(side, placed) }

        return pages.map { page ->
            val aspect = page.height.toFloat() / page.width
            val start = placed.firstOrNull { it.page === page }
            val (scale, x, y) = start?.let { targets.getValue(page.facing).align(it, frameAspect) }
                ?: page.fitted(frameAspect)
            page.path to MatchedPage(
                frameWidth = frameWidth,
                frameHeight = frameHeight,
                image = PointRect(x, y / frameAspect, scale, scale * aspect / frameAspect),
                paperColor = page.content?.paperColor ?: WHITE,
            )
        }
    }

    private fun MarginPage.fitted(frameAspect: Float): Triple<Float, Float, Float> {
        val aspect = height.toFloat() / width
        val scale = minOf(1f, frameAspect / aspect)
        return Triple(scale, (1f - scale) / 2, (frameAspect - scale * aspect) / 2)
    }

    /**
     * The margins most pages already have. Side margins come from [side], because a book's left and
     * right pages mirror each other; text width and the top margin are shared by [all] pages.
     */
    private class Target(side: List<Placed>, all: List<Placed>) {
        private val width = all.map { it.bodyWidth }.median()
        private val left = side.map { it.bodyLeft }.median()
        private val right = side.map { it.bodyRight }.median()
        private val top = all.map { it.bodyTop }.median()

        /** Text is lined up on its steadier edge: ragged lines vary on the other one. */
        private val alignLeft = side.map { abs(it.bodyLeft - left) }.median() <=
            side.map { abs(it.bodyRight - right) }.median() + 0.002f

        fun align(page: Placed, frameAspect: Float): Triple<Float, Float, Float> {
            val content = page.content
            val resize = (width / page.bodyWidth).takeIf { abs(it - 1f) <= MAX_RESIZE } ?: 1f
            val scale = page.scale * resize
            val tall = scale * page.aspect
            // Resizing alone keeps the text's own corner where it was.
            val ownX = page.bodyLeft - scale * content.body.left
            val ownY = page.bodyTop - tall * content.body.top
            val wantedX = if (alignLeft) left - scale * content.body.left else right - scale * content.body.right
            val wantedY = top - tall * content.body.top
            val x = if (abs(wantedX - ownX) <= MAX_SHIFT) wantedX else ownX
            val y = if (abs(wantedY - ownY) <= MAX_SHIFT) wantedY else ownY
            val safeX = keepInside(x, scale * content.ink.left, scale * content.ink.right, 1f)
            val safeY = keepInside(y, tall * content.ink.top, tall * content.ink.bottom, frameAspect)
            return if (safeX == null || safeY == null) Triple(page.scale, page.x, page.y) else Triple(scale, safeX, safeY)
        }

        /** [offset], moved just enough that ink from [start] to [end] stays within 0..[limit]; null if it cannot fit. */
        private fun keepInside(offset: Float, start: Float, end: Float, limit: Float): Float? =
            if (end - start > limit) null else offset.coerceIn(-start, limit - end)
    }

    private fun List<Float>.median(): Float {
        val sorted = sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
    }

    private const val WHITE = -1
}
