package `in`.c1ph3rj.scanly.feature.widget

/** A widget size in dp, as launchers report it. */
internal data class WidgetSize(val widthDp: Float, val heightDp: Float)

/** Which layout a widget uses at which size. Plain numbers, so the choices can be unit tested. */
internal object WidgetLayouts {
    /** Four cells in a low bar. Quick actions and Tools both fall back to it when nothing else fits. */
    val Compact = WidgetSize(110f, 40f)

    /** Quick actions: Scan spelled out beside three icons. */
    val Bar = WidgetSize(250f, 40f)

    /** Four labelled cells side by side. */
    val Columns = WidgetSize(250f, 90f)

    /** Four labelled cells, two by two. */
    val Grid = WidgetSize(110f, 170f)

    const val MAX_RECENT_ROWS = 6
    private const val RECENT_PADDING_DP = 12f
    private const val RECENT_HEADER_DP = 48f
    private const val RECENT_ROW_DP = 56f
    private const val RECENT_MIN_WIDTH_DP = 110f

    /**
     * The sizes Recent documents has a layout for: rows alone at the lowest, then a heading with
     * one to [documentCount] rows.
     */
    fun recentSizes(documentCount: Int): List<RecentLayout> {
        val rows = documentCount.coerceIn(1, MAX_RECENT_ROWS)
        val rowOnly = RecentLayout(
            size = WidgetSize(RECENT_MIN_WIDTH_DP, RECENT_ROW_DP),
            rows = 1,
            showHeader = false,
        )
        return listOf(rowOnly) + (1..rows).map { count ->
            RecentLayout(
                size = WidgetSize(
                    RECENT_MIN_WIDTH_DP,
                    RECENT_PADDING_DP + RECENT_HEADER_DP + RECENT_ROW_DP * count,
                ),
                rows = count,
                showHeader = true,
            )
        }
    }

    /**
     * The layout for a widget of [width] x [height]: the closest of those that fit, else the
     * smallest. The rule Android 12+ applies to a size map, for the versions that don't have one.
     */
    fun <T> bestFit(options: List<T>, width: Float, height: Float, sizeOf: (T) -> WidgetSize): T {
        val fitting = options.filter { sizeOf(it).widthDp <= width + 1 && sizeOf(it).heightDp <= height + 1 }
        return fitting.minByOrNull {
            val dx = width - sizeOf(it).widthDp
            val dy = height - sizeOf(it).heightDp
            dx * dx + dy * dy
        } ?: options.minBy { sizeOf(it).widthDp * sizeOf(it).heightDp }
    }
}

internal data class RecentLayout(val size: WidgetSize, val rows: Int, val showHeader: Boolean)
