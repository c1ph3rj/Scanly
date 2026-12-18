package `in`.c1ph3rj.scanly.feature.widget

import android.app.PendingIntent
import android.content.Context
import `in`.c1ph3rj.scanly.feature.launch.ScanlyLaunchRequest

internal object ScanlyWidgetIntents {
    /**
     * Immutable, and one per [request] rather than per widget: the intent's identifier tells two
     * tools or documents apart (see [ScanlyLaunchRequest.createIntent]), so request codes don't have to.
     */
    fun pendingIntent(context: Context, request: ScanlyLaunchRequest): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            ScanlyLaunchRequest.createIntent(context, request),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
