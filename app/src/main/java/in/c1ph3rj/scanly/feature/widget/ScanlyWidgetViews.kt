package `in`.c1ph3rj.scanly.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.feature.launch.ScanlyLaunchAction
import `in`.c1ph3rj.scanly.feature.launch.ScanlyLaunchRequest
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.artwork
import `in`.c1ph3rj.scanly.feature.tools.catalogItem

/** One row of the Recent documents widget, ready to show. */
internal data class RecentWidgetRow(
    val documentId: String,
    val title: String,
    val meta: String,
    val thumbnail: Bitmap?,
)

/**
 * Builds the RemoteViews of every Scanly widget.
 *
 * Text is always set here, in Scanly's own language: text left to the layouts would follow the
 * launcher, which only knows the phone's language. Colours are left to the layouts, so the
 * launcher picks light or dark itself and a theme change needs no update from Scanly.
 */
internal class ScanlyWidgetViews(private val context: Context) {

    fun shortcut(@LayoutRes layout: Int, request: ScanlyLaunchRequest, @StringRes description: Int): RemoteViews =
        remoteViews(layout).apply {
            setOnClickPendingIntent(R.id.widget_shortcut_root, ScanlyWidgetIntents.pendingIntent(context, request))
            setContentDescription(R.id.widget_shortcut_root, appString(description))
        }

    fun actions(options: Bundle?): RemoteViews {
        val cells = listOf(
            Cell(appString(R.string.widget_action_scan), action(ScanlyLaunchAction.Scan)),
            Cell(appString(R.string.widget_action_import), action(ScanlyLaunchAction.Import)),
            Cell(appString(R.string.widget_action_qr), action(ScanlyLaunchAction.Qr)),
            Cell(appString(R.string.widget_action_library), action(ScanlyLaunchAction.Library)),
        )
        return responsive(
            options,
            listOf(
                WidgetLayouts.Bar to R.layout.widget_actions,
                WidgetLayouts.Compact to R.layout.widget_actions_compact,
                WidgetLayouts.Columns to R.layout.widget_actions_columns,
                WidgetLayouts.Grid to R.layout.widget_actions_grid,
            ),
            sizeOf = { it.first },
        ) { (_, layout) -> cells(layout, cells) }
    }

    fun tools(options: Bundle?, tools: List<ToolActionId>): RemoteViews {
        val cells = tools.map { id ->
            Cell(id.catalogItem().title, ScanlyLaunchRequest.tool(id), id.artwork())
        } + Cell(appString(R.string.widget_all_tools), action(ScanlyLaunchAction.Tools))
        return responsive(
            options,
            listOf(
                WidgetLayouts.Columns to R.layout.widget_tools,
                WidgetLayouts.Compact to R.layout.widget_tools_compact,
                WidgetLayouts.Grid to R.layout.widget_tools_grid,
            ),
            sizeOf = { it.first },
        ) { (_, layout) -> cells(layout, cells) }
    }

    /** [rows] is null when the documents could not be read. */
    fun recent(options: Bundle?, rows: List<RecentWidgetRow>?): RemoteViews {
        if (rows.isNullOrEmpty()) {
            return remoteViews(R.layout.widget_recent_empty).apply {
                setTextViewText(
                    R.id.widget_recent_message,
                    appString(if (rows == null) R.string.widget_recent_unavailable else R.string.widget_recent_empty),
                )
                setTextViewText(R.id.widget_recent_scan_label, appString(R.string.widget_action_scan))
                setOnClickPendingIntent(R.id.widget_recent_scan, intent(ScanlyLaunchAction.Scan))
                setOnClickPendingIntent(android.R.id.background, intent(ScanlyLaunchAction.Library))
            }
        }
        val layouts = WidgetLayouts.recentSizes(rows.size)
        return responsive(options, layouts, sizeOf = { it.size }) { layout ->
            remoteViews(R.layout.widget_recent).apply {
                setViewVisibility(R.id.widget_recent_header, if (layout.showHeader) View.VISIBLE else View.GONE)
                setTextViewText(R.id.widget_recent_heading, appString(R.string.home_recent_documents))
                setOnClickPendingIntent(R.id.widget_recent_heading, intent(ScanlyLaunchAction.Library))
                setContentDescription(R.id.widget_recent_scan, appString(R.string.widget_scan_description))
                setOnClickPendingIntent(R.id.widget_recent_scan, intent(ScanlyLaunchAction.Scan))
                // Launchers apply an update on top of the views they have: drop the old rows first.
                removeAllViews(R.id.widget_recent_rows)
                rows.take(layout.rows).forEach { addView(R.id.widget_recent_rows, recentRow(it)) }
            }
        }
    }

    private fun recentRow(row: RecentWidgetRow): RemoteViews {
        val request = ScanlyLaunchRequest.of(ScanlyLaunchAction.Document, documentId = row.documentId)
        return remoteViews(R.layout.widget_recent_row).apply {
            setTextViewText(R.id.widget_recent_title, row.title)
            setTextViewText(R.id.widget_recent_meta, row.meta)
            if (row.thumbnail != null) {
                setImageViewBitmap(R.id.widget_recent_thumbnail, row.thumbnail)
            } else {
                setImageViewResource(R.id.widget_recent_thumbnail, R.drawable.ic_widget_document)
            }
            if (request != null) {
                setOnClickPendingIntent(
                    R.id.widget_recent_row,
                    ScanlyWidgetIntents.pendingIntent(context, request),
                )
            }
        }
    }

    private class Cell(val label: String, val request: ScanlyLaunchRequest, val icon: Int? = null)

    /** Fills the four numbered cells. Layouts without labels simply lack those views. */
    private fun cells(@LayoutRes layout: Int, cells: List<Cell>): RemoteViews = remoteViews(layout).apply {
        cells.forEachIndexed { index, cell ->
            setContentDescription(CELLS[index], cell.label)
            setTextViewText(LABELS[index], cell.label)
            cell.icon?.let { setImageViewResource(ICONS[index], it) }
            setOnClickPendingIntent(CELLS[index], ScanlyWidgetIntents.pendingIntent(context, cell.request))
        }
    }

    /**
     * One RemoteViews that fits the widget at any size. Android 12+ gets every layout and switches
     * by itself while the widget is resized or the phone rotated; older versions get the two that
     * match the sizes the launcher reports for portrait and landscape. The first option is used
     * when a launcher reports nothing.
     */
    private fun <T> responsive(
        options: Bundle?,
        layouts: List<T>,
        sizeOf: (T) -> WidgetSize,
        build: (T) -> RemoteViews,
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                layouts.associate { SizeF(sizeOf(it).widthDp, sizeOf(it).heightDp) to build(it) },
            )
        }
        fun option(key: String): Float = (options?.getInt(key) ?: 0).toFloat()
        val minWidth = option(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val maxWidth = option(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        val minHeight = option(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val maxHeight = option(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        if (minWidth <= 0f || maxHeight <= 0f) return build(layouts.first())
        val portrait = WidgetLayouts.bestFit(layouts, minWidth, maxHeight, sizeOf)
        if (maxWidth <= 0f || minHeight <= 0f) return build(portrait)
        val landscape = WidgetLayouts.bestFit(layouts, maxWidth, minHeight, sizeOf)
        return if (landscape == portrait) build(portrait) else RemoteViews(build(landscape), build(portrait))
    }

    private fun action(action: ScanlyLaunchAction): ScanlyLaunchRequest =
        requireNotNull(ScanlyLaunchRequest.of(action)) { "$action needs an argument" }

    private fun intent(action: ScanlyLaunchAction) = ScanlyWidgetIntents.pendingIntent(context, action(action))

    private fun remoteViews(@LayoutRes layout: Int) = RemoteViews(context.packageName, layout)

    private companion object {
        val CELLS = intArrayOf(R.id.widget_cell_1, R.id.widget_cell_2, R.id.widget_cell_3, R.id.widget_cell_4)
        val ICONS = intArrayOf(R.id.widget_icon_1, R.id.widget_icon_2, R.id.widget_icon_3, R.id.widget_icon_4)
        val LABELS = intArrayOf(R.id.widget_label_1, R.id.widget_label_2, R.id.widget_label_3, R.id.widget_label_4)
    }
}
