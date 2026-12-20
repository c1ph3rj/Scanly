package `in`.c1ph3rj.scanly.feature.launch

import android.content.Context
import android.content.Intent
import `in`.c1ph3rj.scanly.MainActivity
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.toolActionIdOrNull

/**
 * A launch action with its argument. MainActivity is exported, so anything can arrive in an
 * intent: [of] only accepts a tool this version knows and an id that looks like a document id.
 * Whether that document still exists is checked when the request runs.
 */
class ScanlyLaunchRequest private constructor(
    val action: ScanlyLaunchAction,
    val toolId: ToolActionId? = null,
    val documentId: String? = null,
) {
    /** One string for saved state and [Intent.setIdentifier]; read back by [decode]. */
    fun encode(): String = listOfNotNull(action.name, toolId?.name ?: documentId).joinToString(SEPARATOR)

    override fun equals(other: Any?): Boolean = other is ScanlyLaunchRequest && other.encode() == encode()

    override fun hashCode(): Int = encode().hashCode()

    override fun toString(): String = encode()

    companion object {
        const val EXTRA_TOOL_ID = "in.c1ph3rj.scanly.extra.TOOL_ID"
        const val EXTRA_DOCUMENT_ID = "in.c1ph3rj.scanly.extra.DOCUMENT_ID"
        private const val SEPARATOR = ":"
        private val DOCUMENT_ID = Regex("[A-Za-z0-9_-]{1,64}")

        /** Null when [action] needs an argument and it is missing or not acceptable. */
        fun of(
            action: ScanlyLaunchAction,
            toolId: String? = null,
            documentId: String? = null,
        ): ScanlyLaunchRequest? = when (action) {
            ScanlyLaunchAction.Tool ->
                toolActionIdOrNull(toolId)?.let { ScanlyLaunchRequest(action, toolId = it) }
            ScanlyLaunchAction.Document ->
                documentId?.takeIf(DOCUMENT_ID::matches)?.let { ScanlyLaunchRequest(action, documentId = it) }
            else -> ScanlyLaunchRequest(action)
        }

        fun tool(id: ToolActionId) = ScanlyLaunchRequest(ScanlyLaunchAction.Tool, toolId = id)

        fun decode(value: String?): ScanlyLaunchRequest? {
            val name = value?.substringBefore(SEPARATOR) ?: return null
            val argument = value.substringAfter(SEPARATOR, missingDelimiterValue = "")
            val action = ScanlyLaunchAction.entries.firstOrNull { it.name == name } ?: return null
            return of(action, toolId = argument, documentId = argument)
        }

        /** Null for a plain launch and for anything malformed, including extras that can't be read. */
        fun fromIntent(intent: Intent?): ScanlyLaunchRequest? = runCatching {
            intent?.let {
                ScanlyLaunchAction.fromActionAndExtra(
                    action = it.action,
                    extra = it.getStringExtra(ScanlyLaunchAction.EXTRA_LAUNCH_ACTION),
                )?.let { action ->
                    of(
                        action = action,
                        toolId = it.getStringExtra(EXTRA_TOOL_ID),
                        documentId = it.getStringExtra(EXTRA_DOCUMENT_ID),
                    )
                }
            }
        }.getOrNull()

        fun createIntent(context: Context, request: ScanlyLaunchRequest): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = request.action.intentAction
                // Extras don't tell two PendingIntents apart, the identifier does: without it every
                // document row and tool of a widget would open the last one bound.
                identifier = request.encode()
                putExtra(ScanlyLaunchAction.EXTRA_LAUNCH_ACTION, request.action.name)
                request.toolId?.let { putExtra(EXTRA_TOOL_ID, it.name) }
                request.documentId?.let { putExtra(EXTRA_DOCUMENT_ID, it) }
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NEW_TASK
            }
    }
}
