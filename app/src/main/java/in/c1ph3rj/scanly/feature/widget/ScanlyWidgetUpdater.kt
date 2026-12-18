package `in`.c1ph3rj.scanly.feature.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.AppLocales
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.usecase.ObserveFavoriteToolIdsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveRecentDocumentsUseCase
import `in`.c1ph3rj.scanly.feature.components.formatDocumentCardMeta
import `in`.c1ph3rj.scanly.feature.launch.ScanlyLaunchAction
import `in`.c1ph3rj.scanly.feature.launch.ScanlyLaunchRequest
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.favoriteToolActions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Draws the widgets: on request from their receivers, and by itself while the app runs, when the
 * documents, the favourite tools or the language change.
 *
 * Nothing here may throw. A failed update leaves the widget as it was, which is always something
 * usable: the layouts have content and Recent documents starts out with a Scan button.
 */
@Singleton
class ScanlyWidgetUpdater @Inject internal constructor(
    @param:ApplicationContext private val context: Context,
    private val observeRecentDocuments: ObserveRecentDocumentsUseCase,
    private val observeFavoriteToolIds: ObserveFavoriteToolIdsUseCase,
    private val thumbnails: WidgetThumbnails,
    dispatchers: ScanlyDispatchers,
) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Accessor {
        fun widgetUpdater(): ScanlyWidgetUpdater
    }

    private val scope = CoroutineScope(
        SupervisorJob() + dispatchers.default +
            CoroutineExceptionHandler { _, error -> Log.w(TAG, "Widget update failed", error) },
    )
    private val views = ScanlyWidgetViews(context)

    /** One update at a time, so an older one can't finish last and bring back deleted documents. */
    private val updates = Mutex()
    private val watchers = mutableMapOf<ScanlyWidget, Job>()
    private var started = false

    internal fun launch(block: suspend () -> Unit) {
        scope.launch { block() }
    }

    /** Called once per process. Refreshes all widgets, then keeps them current. */
    @Synchronized
    fun start() {
        if (started) return
        started = true
        watchContent()
        scope.launch {
            // Also emits for changes that don't matter here, such as rotation.
            AppLocales.changes
                .map { AppLocales.wrap(context).resources.configuration.locales.toLanguageTags() }
                .distinctUntilChanged()
                .collect { updateAll() }
        }
    }

    /** Follows the library and the favourites, but only for widgets that are on a home screen. */
    @OptIn(FlowPreview::class)
    @Synchronized
    fun watchContent() {
        // Importing many pages touches the document for each one: wait for it to settle.
        watch(ScanlyWidget.Recent) {
            observeRecentDocuments(RECENT_QUERY_LIMIT).distinctUntilChanged().debounce(DOCUMENTS_SETTLE_MILLIS)
        }
        watch(ScanlyWidget.Tools) { observeFavoriteToolIds() }
    }

    private fun watch(widget: ScanlyWidget, content: () -> Flow<*>) {
        if (widgetIds(widget).isEmpty()) {
            watchers.remove(widget)?.cancel()
        } else if (watchers[widget]?.isActive != true) {
            watchers[widget] = scope.launch {
                content()
                    .catch { Log.w(TAG, "Stopped watching for $widget", it) }
                    .collect { update(widget) }
            }
        }
    }

    suspend fun updateAll() {
        ScanlyWidget.entries.forEach { update(it) }
    }

    /** Redraws [ids], by default every placed [widget]. */
    suspend fun update(widget: ScanlyWidget, ids: IntArray = widgetIds(widget)) {
        if (ids.isEmpty()) return
        val manager = ScanlyWidgetSupport.manager(context) ?: return
        watchContent()
        updates.withLock {
            try {
                when (widget) {
                    ScanlyWidget.Recent -> updateRecent(manager, ids)
                    ScanlyWidget.Tools -> {
                        val tools = favoriteTools()
                        ids.forEach { id -> manager.updateAppWidget(id, views.tools(manager.options(id), tools)) }
                    }
                    ScanlyWidget.Actions ->
                        ids.forEach { id -> manager.updateAppWidget(id, views.actions(manager.options(id))) }
                    ScanlyWidget.Scan -> manager.updateAppWidget(
                        ids,
                        views.shortcut(
                            R.layout.widget_scan,
                            ScanlyLaunchRequest.tool(ToolActionId.Scan),
                            R.string.widget_scan_description,
                        ),
                    )
                    ScanlyWidget.IdCard -> manager.updateAppWidget(
                        ids,
                        views.shortcut(
                            R.layout.widget_id_card,
                            ScanlyLaunchRequest.tool(ToolActionId.ScanIdCard),
                            R.string.widget_id_card_description,
                        ),
                    )
                    ScanlyWidget.Qr -> manager.updateAppWidget(
                        ids,
                        views.shortcut(
                            R.layout.widget_qr,
                            ScanlyLaunchRequest.tool(ToolActionId.Qr),
                            R.string.widget_qr_description,
                        ),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Could not update the $widget widget", error)
            }
        }
    }

    private suspend fun updateRecent(manager: AppWidgetManager, ids: IntArray) {
        val documents = loadOrNull { observeRecentDocuments(RECENT_QUERY_LIMIT).first() }
            // A scan that has only just been started has nothing to show yet.
            ?.filter { it.pageCount > 0 }
            ?.take(WidgetLayouts.MAX_RECENT_ROWS)
        // One time limit for all of them; documents whose picture didn't make it get an icon.
        val pictures = mutableMapOf<String, Bitmap>()
        loadOrNull {
            documents.orEmpty().forEach { document ->
                thumbnails.load(document)?.let { pictures[document.id] = it }
            }
        }
        val rows = documents?.map { document ->
            RecentWidgetRow(
                documentId = document.id,
                title = document.title,
                meta = formatDocumentCardMeta(document.pageCount, dateLabel(document)),
                thumbnail = pictures[document.id],
            )
        }
        ids.forEach { id ->
            try {
                manager.updateAppWidget(id, views.recent(manager.options(id), rows))
            } catch (error: RuntimeException) {
                // Most likely too much picture data for this launcher: names matter more.
                Log.w(TAG, "Recent documents without thumbnails", error)
                manager.updateAppWidget(id, views.recent(manager.options(id), rows?.map { it.copy(thumbnail = null) }))
            }
        }
    }

    private suspend fun favoriteTools(): List<ToolActionId> =
        favoriteToolActions(loadOrNull { observeFavoriteToolIds().first() }.orEmpty())

    /** Null when [load] fails or takes so long that the broadcast waiting for it would time out. */
    private suspend fun <T> loadOrNull(load: suspend () -> T): T? = try {
        withTimeoutOrNull(LOAD_TIMEOUT_MILLIS) { load() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(TAG, "Could not load widget content", error)
        null
    }

    /** A plain date: "Today" would be wrong by tomorrow, when nothing redraws the widget. */
    private fun dateLabel(document: ScanDocument): String {
        val date = Instant.ofEpochMilli(document.updatedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val pattern = if (date.year == LocalDate.now().year) "d MMM" else "d MMM yyyy"
        val locale = AppLocales.wrap(context).resources.configuration.locales[0] ?: Locale.getDefault()
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    private fun widgetIds(widget: ScanlyWidget): IntArray = runCatching {
        ScanlyWidgetSupport.manager(context)?.getAppWidgetIds(ComponentName(context, widget.provider))
    }.getOrNull() ?: IntArray(0)

    private fun AppWidgetManager.options(id: Int) = runCatching { getAppWidgetOptions(id) }.getOrNull()

    companion object {
        private const val TAG = "ScanlyWidgets"
        private const val DOCUMENTS_SETTLE_MILLIS = 1_000L
        private const val LOAD_TIMEOUT_MILLIS = 3_000L
        /** Some more than fit, since documents without pages are left out. */
        private const val RECENT_QUERY_LIMIT = WidgetLayouts.MAX_RECENT_ROWS * 2

        internal fun from(context: Context): ScanlyWidgetUpdater =
            EntryPointAccessors.fromApplication(context.applicationContext, Accessor::class.java).widgetUpdater()
    }
}
