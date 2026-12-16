package `in`.c1ph3rj.scanly.feature.tools

import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsPolicy

/** The tool named [id] in stored usage or a launch intent; null when there is no such tool. */
fun toolActionIdOrNull(id: String?): ToolActionId? = ToolActionId.entries.firstOrNull { it.name == id }

/** Favourite tools from stored [ids], always three: ids this version doesn't know are replaced. */
fun favoriteToolActions(ids: List<String>): List<ToolActionId> =
    (ids + FavoriteToolsPolicy.DEFAULT_TOOL_IDS)
        .mapNotNull(::toolActionIdOrNull)
        .distinct()
        .take(FavoriteToolsPolicy.SLOT_COUNT)

/** The catalog entry of this tool, in the current language. */
fun ToolActionId.catalogItem(): ToolItem =
    (scanTools + scanModeTools + pdfTools + utilityTools).first { it.id == this }

/** The mode a camera tool scans in; null for tools that don't open the camera. */
val ToolActionId.scanMode: ScanMode?
    get() = when (this) {
        ToolActionId.Scan -> ScanMode.DOCUMENT
        ToolActionId.ScanIdCard -> ScanMode.ID_CARD
        ToolActionId.ScanBook -> ScanMode.BOOK
        else -> null
    }
