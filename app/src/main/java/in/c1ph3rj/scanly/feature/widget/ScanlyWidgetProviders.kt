package `in`.c1ph3rj.scanly.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle

/*
 * The widgets' receivers. Launchers store these class names with every widget a user has placed:
 * renaming or moving one removes it from home screens.
 */

/** Quick actions: Scan, Import, QR and Library. */
class ScanlyActionsWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.Actions)

/** The user's favourite tools and a way to all of them. */
class ScanlyToolsWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.Tools)

/** The latest documents. */
class ScanlyRecentWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.Recent)

/** 1x1: starts a new camera scan. */
class ScanlyScanWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.Scan)

/** 1x1: opens the camera for an ID card. */
class ScanlyIdCardWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.IdCard)

/** 1x1: opens the QR tool. */
class ScanlyQrWidgetProvider : ScanlyBaseWidgetProvider(ScanlyWidget.Qr)

/**
 * Hands every host callback to [ScanlyWidgetUpdater]. The system also calls [onUpdate] after a
 * reboot and after Scanly is updated, so those need nothing of their own.
 */
abstract class ScanlyBaseWidgetProvider internal constructor(
    private val widget: ScanlyWidget,
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        updateInBackground(context) { it.update(widget, appWidgetIds) }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) = updateInBackground(context) { it.update(widget, intArrayOf(appWidgetId)) }

    override fun onDisabled(context: Context) {
        // The last one was removed: stop watching the library for it.
        runCatching { ScanlyWidgetUpdater.from(context).watchContent() }
    }
}

/** Widget text is stored in the launcher, so it has to be sent again when the phone's language changes. */
class ScanlyWidgetLocaleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_LOCALE_CHANGED) return
        updateInBackground(context) { it.updateAll() }
    }
}

/**
 * Runs [block] off the main thread while the broadcast keeps the process alive. The updater limits
 * its own time, so the broadcast is always finished well before the system would complain.
 */
private fun BroadcastReceiver.updateInBackground(
    context: Context,
    block: suspend (ScanlyWidgetUpdater) -> Unit,
) {
    val updater = runCatching { ScanlyWidgetUpdater.from(context) }.getOrNull() ?: return
    // Null when the receiver isn't handling a broadcast; the update then just runs.
    val pending: BroadcastReceiver.PendingResult? = goAsync()
    updater.launch {
        try {
            block(updater)
        } finally {
            runCatching { pending?.finish() }
        }
    }
}
