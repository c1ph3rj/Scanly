package `in`.c1ph3rj.scanly.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import `in`.c1ph3rj.scanly.R

/** Every home-screen widget, in the order Settings lists them. */
enum class ScanlyWidget(
    internal val provider: Class<out AppWidgetProvider>,
    /** Static picture of the widget, with sample content. */
    @param:LayoutRes val previewLayout: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
) {
    Actions(
        ScanlyActionsWidgetProvider::class.java,
        R.layout.widget_actions,
        R.string.settings_hub_sub_screens_actions_bar,
        R.string.settings_hub_sub_screens_scan_import_qr_library,
    ),
    Tools(
        ScanlyToolsWidgetProvider::class.java,
        R.layout.widget_tools,
        R.string.settings_widgets_tools,
        R.string.widget_tools_description,
    ),
    Recent(
        ScanlyRecentWidgetProvider::class.java,
        R.layout.widget_recent_preview,
        R.string.home_recent_documents,
        R.string.widget_recent_description,
    ),
    Scan(
        ScanlyScanWidgetProvider::class.java,
        R.layout.widget_scan,
        R.string.settings_hub_sub_screens_scan_widget,
        R.string.settings_hub_sub_screens_start_a_new_document_scan,
    ),
    IdCard(
        ScanlyIdCardWidgetProvider::class.java,
        R.layout.widget_id_card,
        R.string.settings_widgets_id_card,
        R.string.widget_id_card_description,
    ),
    Qr(
        ScanlyQrWidgetProvider::class.java,
        R.layout.widget_qr,
        R.string.settings_hub_sub_screens_qr_widget,
        R.string.settings_hub_sub_screens_open_the_qr_tool,
    ),
}

/** Adds widgets from inside the app, where the launcher supports it. */
object ScanlyWidgetSupport {
    enum class PinResult {
        /** Launcher showed the system pin confirmation. */
        Requested,
        /** Launcher does not support [AppWidgetManager.requestPinAppWidget]. */
        Unsupported,
        /** Pin request failed for another reason. */
        Failed,
    }

    fun isPinSupported(context: Context): Boolean =
        runCatching { manager(context)?.isRequestPinAppWidgetSupported == true }.getOrDefault(false)

    fun requestPin(context: Context, widget: ScanlyWidget): PinResult {
        if (!isPinSupported(context)) return PinResult.Unsupported
        return runCatching {
            val component = ComponentName(context.applicationContext, widget.provider)
            if (manager(context)?.requestPinAppWidget(component, null, null) == true) {
                PinResult.Requested
            } else {
                PinResult.Failed
            }
        }.getOrDefault(PinResult.Failed)
    }

    /** Null on devices without widgets. */
    internal fun manager(context: Context): AppWidgetManager? =
        AppWidgetManager.getInstance(context.applicationContext)
}
