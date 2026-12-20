package `in`.c1ph3rj.scanly.navigation

import android.net.Uri
import `in`.c1ph3rj.scanly.feature.settings.LegalDocumentType
import androidx.annotation.StringRes
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.R

sealed class ScanlyDestination(
    val route: String,
    @param:StringRes val titleRes: Int,
    val summary: String,
    val sprintLabel: String,
) {
    val title: String get() = appString(titleRes)

    data object Home : ScanlyDestination(
        route = "home",
        titleRes = R.string.scanly_destination_home,
        summary = "Your local document library and scanning workspace.",
        sprintLabel = "Sprint 2",
    )

    data object Library : ScanlyDestination(
        route = "library",
        titleRes = R.string.library_library,
        summary = "Document collections, persistence, and generated thumbnails live here.",
        sprintLabel = "Sprint 2",
    )

    data object Camera : ScanlyDestination(
        route = "camera",
        titleRes = R.string.scanly_destination_camera,
        summary = "Manual capture becomes the first truly useful scanning workflow after the shell.",
        sprintLabel = "Sprint 3",
    )

    data object Review : ScanlyDestination(
        route = "review",
        titleRes = R.string.document_detail_review,
        summary = "Multi-page review and document assembly are planned after scanning and editing mature.",
        sprintLabel = "Sprint 7",
    )

    data object Editor : ScanlyDestination(
        route = "editor",
        titleRes = R.string.page_editor_editor,
        summary = "The 4-point cropper and page adjustments live here once the processing pipeline is ready.",
        sprintLabel = "Sprint 6",
    )

    data object Tools : ScanlyDestination(
        route = "tools",
        titleRes = R.string.settings_hub_sub_screens_tools,
        summary = "Capture, QR, and PDF utilities.",
        sprintLabel = "Tools",
    )

    data object Settings : ScanlyDestination(
        route = "settings",
        titleRes = R.string.settings_settings,
        summary = "Look & feel, FAQs, licensing, and developer links live here.",
        sprintLabel = "Sprint 8",
    )
}

object ToolsQrDestination {
    const val route = "tools/qr"
    const val modeArgument = "mode"
    const val routePattern = "$route?$modeArgument={$modeArgument}"

    fun route(mode: String): String = "$route?$modeArgument=$mode"
}

/** Image to text: photos or a scan, read in the Extracted text screen. */
object ToolsImageTextDestination {
    const val route = "tools/text"
}

object LibrarySearchDestination {
    const val route = "library/search"
    const val scopeArgument = "scope"
    const val routePattern = "$route?$scopeArgument={$scopeArgument}"

    /** [scopeKey] is a Library scope (a folder, unfiled scans or a document type) to start filtered by. */
    fun route(scopeKey: String?): String =
        if (scopeKey == null) route else "$route?$scopeArgument=" + Uri.encode(scopeKey)
}

/** Recently deleted: trashed folders and documents (7 days) and pages (2 days). */
object LibraryTrashDestination {
    const val route = "library/trash"
}

object ToolsPdfReaderDestination {
    const val route = "tools/pdf/reader"
    const val filePathArgument = "filePath"
    const val fileNameArgument = "fileName"
    const val routePattern =
        "$route?$filePathArgument={$filePathArgument}&$fileNameArgument={$fileNameArgument}"

    fun route(filePath: String, fileName: String): String =
        "$route?$filePathArgument=${Uri.encode(filePath)}&$fileNameArgument=${Uri.encode(fileName)}"
}

object ToolsPdfMergeDestination {
    const val route = "tools/pdf/merge"
}

/** Cuts one PDF into several: custom ranges, every N pages, or extracted pages. */
object ToolsPdfSplitDestination {
    const val route = "tools/pdf/split"
}

object ToolsPdfCompressDestination {
    const val route = "tools/pdf/compress"
}

object ToolsPdfToImagesDestination {
    const val route = "tools/pdf/to-images"
}

object ToolsPdfPasswordDestination {
    const val route = "tools/pdf/password"
}

object ToolsPdfWatermarkDestination {
    const val route = "tools/pdf/watermark"
}

object ToolsPdfSignDestination {
    const val route = "tools/pdf/sign"
}

/** Adds a PDF's pages to the library as a new, editable Scanly document. */
object ToolsPdfImportDestination {
    const val route = "tools/pdf/import"
}

/** Signs a Scanly document in place; marks are stamped into the pages but stay editable. */
object DocumentSignDestination {
    const val documentIdArgument = "documentId"
    const val pageArgument = "page"
    const val routePattern = "document/{$documentIdArgument}/sign?$pageArgument={$pageArgument}"

    fun route(documentId: String, pageIndex: Int = 0): String = "document/$documentId/sign?$pageArgument=$pageIndex"
}

object SignatureManageDestination {
    const val route = "signatures/manage"
}

object SignatureCreateDestination {
    const val kindArgument = "kind"
    const val routePattern = "signatures/create?$kindArgument={$kindArgument}"

    fun route(kind: `in`.c1ph3rj.scanly.domain.model.SignatureKind): String =
        "signatures/create?$kindArgument=${kind.storageValue}"
}

/** Route helpers for screens that accept typed arguments. */
object LegalDocumentDestination {
    private const val base = "legal"
    const val typeArgument = "documentType"
    const val routePattern = "$base/{$typeArgument}"

    fun route(documentType: LegalDocumentType): String =
        "$base/${documentType.name}"
}

object SettingsFaqDestination {
    const val route = "settings/faq"
    const val toolIdArgument = "toolId"
    const val routePattern = "$route?$toolIdArgument={$toolIdArgument}"

    /** [toolId] is a ToolActionId name: Help & FAQ opens at that tool's section. */
    fun createRoute(toolId: String? = null): String =
        if (toolId == null) route else "$route?$toolIdArgument=$toolId"
}

object SettingsLicensesDestination {
    const val route = "settings/licenses"
}

object SettingsStorageDestination {
    const val route = "settings/storage"
}

object SettingsAppearanceDestination {
    const val route = "settings/appearance"
}

object SettingsLanguageDestination {
    const val route = "settings/language"
}

object SettingsPipDestination {
    const val route = "settings/pip"
}

object SettingsDetectionDestination {
    const val route = "settings/detection"
}

object SettingsTextRecognitionDestination {
    const val route = "settings/text-recognition"
}

object SettingsWidgetsDestination {
    const val route = "settings/widgets"
}

object SettingsFeedbackDestination {
    const val route = "settings/feedback"
}

object SettingsAboutDestination {
    const val route = "settings/about"
}

object SettingsTagsDestination {
    const val route = "settings/tags"
}

object SettingsNamingTemplatesDestination {
    const val route = "settings/naming"
}

object SettingsModelBenchmarkDestination {
    const val route = "settings/model-benchmark"
}

object GroupDetailDestination {
    private const val base = "group"
    const val groupIdArgument = "groupId"
    const val actionArgument = "action"
    const val routePattern = "$base/{$groupIdArgument}?$actionArgument={$actionArgument}"

    /** Opens the folder with its add-documents or export sheet already showing. */
    const val ADD_DOCUMENTS = "add"
    const val EXPORT = "export"

    fun route(groupId: String, action: String? = null): String =
        if (action == null) "$base/$groupId" else "$base/$groupId?$actionArgument=$action"
}
