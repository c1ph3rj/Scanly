package `in`.c1ph3rj.scanly.feature.launch

/**
 * External entry points from home-screen widgets and launcher quick actions.
 * Explicit MainActivity intents carry [intentAction] so redirects stay in-process
 * without relying on browsable deep links.
 *
 * [Tool] and [Document] need an argument; [ScanlyLaunchRequest] carries and checks it.
 */
enum class ScanlyLaunchAction(
    val intentAction: String,
) {
    Scan("in.c1ph3rj.scanly.action.SCAN"),
    Import("in.c1ph3rj.scanly.action.IMPORT"),
    Qr("in.c1ph3rj.scanly.action.QR"),
    Library("in.c1ph3rj.scanly.action.LIBRARY"),
    /** The Tools tab. */
    Tools("in.c1ph3rj.scanly.action.TOOLS"),
    Tool("in.c1ph3rj.scanly.action.TOOL"),
    Document("in.c1ph3rj.scanly.action.DOCUMENT"),
    ;

    companion object {
        const val EXTRA_LAUNCH_ACTION = "in.c1ph3rj.scanly.extra.LAUNCH_ACTION"

        fun fromActionAndExtra(action: String?, extra: String?): ScanlyLaunchAction? {
            val fromAction = entries.firstOrNull { it.intentAction == action }
            if (fromAction != null) return fromAction
            val raw = extra?.trim().orEmpty()
            if (raw.isEmpty()) return null
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.intentAction == raw
            }
        }
    }
}
