package `in`.c1ph3rj.scanly.feature.document

import `in`.c1ph3rj.scanly.domain.model.defaultPdfExportOptions
import `in`.c1ph3rj.scanly.feature.components.SharePageSheet
import androidx.compose.foundation.layout.absoluteOffset
import `in`.c1ph3rj.scanly.feature.editor.EditorToolLabel
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import `in`.c1ph3rj.scanly.feature.text.PageTextRoute
import `in`.c1ph3rj.scanly.feature.text.PageTextDestination
import `in`.c1ph3rj.scanly.domain.model.PageText
import `in`.c1ph3rj.scanly.feature.components.DocumentSideSheet
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import `in`.c1ph3rj.scanly.ui.ScanlyIcons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Share
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.pageArrangements
import `in`.c1ph3rj.scanly.domain.model.sheetCount
import `in`.c1ph3rj.scanly.core.common.appPluralString
import `in`.c1ph3rj.scanly.feature.library.TrashCopy
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.ChromeIconButton
import `in`.c1ph3rj.scanly.feature.components.ScanlyModalBottomSheet
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.core.ui.MetricChip
import `in`.c1ph3rj.scanly.core.ui.ZoomableImageDialog
import `in`.c1ph3rj.scanly.core.ui.ZoomableImageViewer
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.core.ui.WindowWidthClass
import `in`.c1ph3rj.scanly.core.ui.adaptiveColumnCount
import `in`.c1ph3rj.scanly.core.ui.rememberZoomReset
import `in`.c1ph3rj.scanly.core.ui.rememberZoomableImageState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.takeOrElse
import `in`.c1ph3rj.scanly.domain.model.GroupTitleFormat
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.model.previewImagePath
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.domain.model.ShareArtifact
import `in`.c1ph3rj.scanly.feature.components.CachedThumbnail
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfReaderTool
import `in`.c1ph3rj.scanly.domain.model.PdfToolSource
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material3.HorizontalDivider
import `in`.c1ph3rj.scanly.feature.components.PagePreview
import `in`.c1ph3rj.scanly.feature.components.ScanlyImportProgressOverlay
import `in`.c1ph3rj.scanly.core.ui.PreviewDisplaySize
import `in`.c1ph3rj.scanly.feature.components.ExportActionRow
import `in`.c1ph3rj.scanly.feature.components.DocumentTitleDialog
import `in`.c1ph3rj.scanly.feature.components.ScanlyConfirmDialog
import `in`.c1ph3rj.scanly.feature.components.FullScreenLoader
import `in`.c1ph3rj.scanly.feature.components.MoveToFolderSheet
import `in`.c1ph3rj.scanly.feature.tags.DocumentTagsRow
import `in`.c1ph3rj.scanly.feature.tags.TagEditorSheet
import `in`.c1ph3rj.scanly.core.common.DocumentPresentationFormatter
import `in`.c1ph3rj.scanly.feature.components.ExportFileIcon
import `in`.c1ph3rj.scanly.feature.components.PdfExportFlow
import `in`.c1ph3rj.scanly.feature.components.rememberPdfSheetsPreview
import `in`.c1ph3rj.scanly.feature.components.rememberPdfExportOptions
import `in`.c1ph3rj.scanly.feature.components.ScanlySheetContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource

/** PDF tools offered in a document's PDF tools sheet, in reader order. */
private val DocumentMenuTools = listOf(
    PdfReaderTool.COMPRESS,
    PdfReaderTool.MERGE,
    PdfReaderTool.SPLIT,
    PdfReaderTool.PASSWORD,
    PdfReaderTool.WATERMARK,
    PdfReaderTool.TO_IMAGES,
)

object DocumentDestination {
    const val documentIdArgument = "documentId"
    const val textPageArgument = "textPage"
    const val textPageIdArgument = "textPageId"
    const val routePattern =
        "document/{$documentIdArgument}?$textPageArgument={$textPageArgument}&$textPageIdArgument={$textPageIdArgument}&query={query}"

    fun route(documentId: String): String = "document/$documentId"

    fun textRoute(documentId: String, pageIndex: Int, query: String, pageId: String?): String =
        "document/$documentId?$textPageArgument=$pageIndex&${PageTextDestination.queryArgument}=" +
            Uri.encode(query) + (pageId?.let { "&$textPageIdArgument=" + Uri.encode(it) } ?: "")
}

/** Smallest page thumbnail in the single-pane grid; two still fit a 360 dp phone. */
private val PageGridCellMinWidth = 150.dp

private fun Int.toPageCountLabel(): String = appPluralString(R.plurals.common_pages, this, this)

@Composable
fun DocumentDetailRoute(
    onNavigateUp: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenPageEditor: (String) -> Unit,
    onReplacePage: (String) -> Unit,
    onOpenText: (pageIndex: Int) -> Unit = {},
    onOpenSign: (pageIndex: Int) -> Unit = {},
    onSplitDocument: () -> Unit = {},
    onOpenTool: (PdfReaderTool, PdfToolSource) -> Unit = { _, _ -> },
    onOpenToolHelp: (PdfReaderTool) -> Unit = {},
    onEditPage: (String) -> Unit = onOpenPageEditor,
    viewModel: DocumentDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showingText by viewModel.workspaceTextVisible.collectAsStateWithLifecycle()
    val exportDestination by viewModel.exportDestination.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val importImagesLauncher = rememberLauncherForActivityResult(
        contract = ImageImportSupport.pickImagesContract(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importImages(uris)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is DocumentDetailEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is DocumentDetailEvent.ShareFiles -> {
                    sharePreparedFiles(
                        context = context,
                        artifact = event.artifact,
                    )
                }

                DocumentDetailEvent.DocumentDeleted -> onNavigateUp()
            }
        }
    }

    val pageTexts = if (rememberWindowSizeInfo().useDocumentWorkspace || showingText) {
        viewModel.pageTexts.collectAsStateWithLifecycle().value
    } else emptyMap()

    DocumentDetailScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateUp = onNavigateUp,
        onOpenCamera = onOpenCamera,
        onOpenPageEditor = onOpenPageEditor,
        onEditPage = onEditPage,
        onReplacePage = onReplacePage,
        onOpenText = onOpenText,
        onOpenSign = onOpenSign,
        onSplitDocument = onSplitDocument,
        onOpenTool = onOpenTool,
        onOpenToolHelp = onOpenToolHelp,
        onSelectPage = viewModel::selectPage,
        onMovePage = viewModel::movePage,
        onDeleteSelectedPage = viewModel::deleteSelectedPage,
        onExportPdf = viewModel::exportPdf,
        onSharePdf = viewModel::sharePdf,
        onExportImageArchive = viewModel::exportImageArchive,
        onShareImages = viewModel::shareImages,
        onShareSelectedPage = viewModel::shareSelectedPage,
        onMoveToGroup = viewModel::moveToGroup,
        onCreateFolderAndMove = viewModel::createFolderAndMove,
        onSuggestGroupTitle = viewModel::suggestGroupTitle,
        onImportImage = {
            importImagesLauncher.launch(ImageImportSupport.createPickRequest())
        },
        onRenameDocument = viewModel::renameDocument,
        onDeleteDocument = viewModel::deleteDocument,
        onSaveTags = viewModel::saveTags,
        onCancelExport = viewModel::cancelExport,
        exportDestinationLabel = exportDestination?.exportLabel,
        showingText = showingText,
        onTextVisibilityChange = viewModel::setWorkspaceTextVisible,
        pageTexts = pageTexts,
        workspaceText = { pageId, onSelectPage, onEditingChanged ->
            PageTextRoute(
                onNavigateUp = {},
                workspacePageId = pageId,
                onWorkspacePageChanged = onSelectPage,
                onEditingChanged = onEditingChanged,
            )
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DocumentDetailScreen(
    uiState: DocumentDetailUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenPageEditor: (String) -> Unit,
    onReplacePage: (String) -> Unit,
    onSelectPage: (String) -> Unit,
    onEditPage: (String) -> Unit = onOpenPageEditor,
    onMovePage: (String, Int) -> Unit,
    onDeleteSelectedPage: () -> Unit,
    onExportPdf: (PdfExportOptions) -> Unit,
    onSharePdf: (PdfExportOptions) -> Unit,
    onExportImageArchive: () -> Unit,
    onShareImages: () -> Unit,
    onShareSelectedPage: () -> Unit,
    onMoveToGroup: (String?) -> Unit,
    onCreateFolderAndMove: (String) -> Unit,
    onSuggestGroupTitle: suspend (GroupTitleFormat) -> String,
    onImportImage: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onDeleteDocument: () -> Unit,
    onOpenText: (pageIndex: Int) -> Unit = {},
    onOpenSign: (pageIndex: Int) -> Unit = {},
    onSplitDocument: () -> Unit = {},
    onOpenTool: (PdfReaderTool, PdfToolSource) -> Unit = { _, _ -> },
    onOpenToolHelp: (PdfReaderTool) -> Unit = {},
    onSaveTags: (tagIds: Set<String>, newTagNames: List<String>) -> Unit = { _, _ -> },
    onCancelExport: () -> Unit = {},
    exportDestinationLabel: String? = null,
    showingText: Boolean = false,
    onTextVisibilityChange: (Boolean) -> Unit = {},
    pageTexts: Map<String, PageText> = emptyMap(),
    workspaceText: (@Composable (String, (String) -> Unit, (Boolean) -> Unit) -> Unit)? = null,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    // One document workspace on every tablet-sized window: page strip (a filmstrip when held
    // upright), the page itself, Pages | Text, and labelled page actions. Phones keep the grid;
    // a phone in landscape still gets the list beside a preview, since a page grid in a 400 dp
    // tall window shows barely one row.
    val useWorkspace = workspaceText != null && windowSizeInfo.useDocumentWorkspace
    val useMasterDetailLayout = useWorkspace ||
        (windowSizeInfo.isLandscape && windowSizeInfo.widthClass != WindowWidthClass.Compact)
    val portraitWorkspace = useWorkspace && windowSizeInfo.useTabletPortraitLayout
    var inspectorHidden by rememberSaveable { mutableStateOf(false) }
    val canDockInspector = useWorkspace && LocalConfiguration.current.screenWidthDp >= 1100 &&
        LocalDensity.current.fontScale < 1.5f
    val showInlineInspector = canDockInspector && !inspectorHidden
    val textStateHolder = rememberSaveableStateHolder()
    var detailsOpen by rememberSaveable { mutableStateOf(false) }
    var editingText by remember { mutableStateOf(false) }
    val isCompactWidth = windowSizeInfo.widthClass == WindowWidthClass.Compact
    var deleteDialogVisible by rememberSaveable(uiState.selectedPageId) { mutableStateOf(false) }
    var previewPageId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportSheetVisible by rememberSaveable { mutableStateOf(false) }
    var sharePageSheetVisible by rememberSaveable { mutableStateOf(false) }
    // Share on a page offers that page or the whole document; with one page they are the same.
    val requestSharePage = {
        if (uiState.pages.size > 1) sharePageSheetVisible = true else onShareSelectedPage()
    }
    var moveSheetVisible by rememberSaveable { mutableStateOf(false) }
    var renameDialogVisible by rememberSaveable { mutableStateOf(false) }
    var tagSheetVisible by rememberSaveable { mutableStateOf(false) }
    var deleteDocumentDialogVisible by rememberSaveable { mutableStateOf(false) }
    var pdfExportVisible by rememberSaveable { mutableStateOf(false) }
    val hasIdCardPages = uiState.pages.any { page -> page.scanMode == ScanMode.ID_CARD }
    val hasBookPages = uiState.pages.any { it.scanMode == ScanMode.BOOK }
    var pdfOptions by rememberPdfExportOptions(hasIdCardPages, hasBookPages)
    var addPageSheetVisible by rememberSaveable { mutableStateOf(false) }
    val document = uiState.document
    val documentUpdatedDate = remember(document?.updatedAtMillis) {
        document?.updatedAtMillis?.toShortDate()
    }
    var isReviewingPage by rememberSaveable(document?.id) { mutableStateOf(false) }
    val selectedPage = uiState.selectedPage
    val gridState = rememberLazyListState()
    val pageListState = rememberLazyListState()
    val listState = if (useMasterDetailLayout) pageListState else gridState
    val pageTileBounds = remember { mutableStateMapOf<String, Rect>() }
    var listBounds by remember { mutableStateOf<Rect?>(null) }
    var draggedPageId by remember { mutableStateOf<String?>(null) }
    var dragStartBounds by remember { mutableStateOf<Rect?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragCenterInRoot by remember { mutableStateOf<Offset?>(null) }
    var dragTargetPageId by remember { mutableStateOf<String?>(null) }
    var dragTargetIndex by remember { mutableStateOf<Int?>(null) }
    var autoScrollDelta by remember { mutableStateOf(0f) }
    // The drag gesture lambdas outlive a recomposition; read the page list and callback through
    // these so an undo/delete mid-session cannot leave reorder targets one page off.
    val currentPages by rememberUpdatedState(uiState.pages)
    val currentOnMovePage by rememberUpdatedState(onMovePage)
    val density = LocalDensity.current
    // The filmstrip runs right to left in right-to-left languages.
    val stripReversed = portraitWorkspace && LocalLayoutDirection.current == LayoutDirection.Rtl
    val autoScrollThresholdPx = with(density) { 96.dp.toPx() }
    val maxAutoScrollDeltaPx = with(density) { 22.dp.toPx() }
    val previewPage = previewPageId?.let { pageId ->
        uiState.pages.firstOrNull { page -> page.id == pageId }
    }
    LaunchedEffect(selectedPage, useMasterDetailLayout) {
        if (!useMasterDetailLayout && selectedPage == null) {
            isReviewingPage = false
        }
    }
    LaunchedEffect(uiState.pages, useMasterDetailLayout, uiState.selectedPageId) {
        if (
            useMasterDetailLayout &&
            uiState.pages.isNotEmpty() &&
            uiState.selectedPageId == null
        ) {
            onSelectPage(uiState.pages.first().id)
        }
    }
    LaunchedEffect(uiState.pages) {
        val pageIds = uiState.pages.map { page -> page.id }.toSet()
        pageTileBounds.keys.removeAll { pageId -> pageId !in pageIds }
    }
    val openText: (Int) -> Unit = { pageIndex ->
        if (useWorkspace && uiState.pages.isNotEmpty()) {
            uiState.pages.getOrNull(pageIndex)?.let { onSelectPage(it.id) }
            onTextVisibilityChange(true)
        } else onOpenText(pageIndex)
    }
    val textContent: (@Composable () -> Unit)? = if (showingText && selectedPage != null && workspaceText != null) {
        {
            textStateHolder.SaveableStateProvider("documentText") {
                workspaceText(selectedPage.id, onSelectPage, { editingText = it })
            }
        }
    } else null
    val selectedText = selectedPage?.let { page ->
        pageTexts[page.id]?.takeIf { it.sourceUpdatedAtMillis == page.updatedAtMillis }
    }
    val showPages = { if (!editingText) onTextVisibilityChange(false) }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleNavigateUp: () -> Unit = {
        if (editingText) {
            // Same as Back: the text editor decides whether there is something to lose.
            backDispatcher?.onBackPressed()
        } else if (showingText) {
            showPages()
        } else if (!useMasterDetailLayout && isReviewingPage) {
            isReviewingPage = false
        } else {
            onNavigateUp()
        }
    }
    BackHandler(enabled = uiState.isImporting || uiState.isExporting) {
        // Block back while import/export is running so the job isn't abandoned mid-pipeline;
        // while page text is still being read, back works like the overlay's Cancel.
        if (uiState.canCancelExport) onCancelExport()
    }
    BackHandler(enabled = !useMasterDetailLayout && isReviewingPage && !uiState.isImporting && !showingText) {
        isReviewingPage = false
    }
    BackHandler(enabled = showingText && !uiState.isImporting && !uiState.isExporting && !editingText) {
        onTextVisibilityChange(false)
    }
    LaunchedEffect(draggedPageId, autoScrollDelta) {
        while (draggedPageId != null && autoScrollDelta != 0f) {
            listState.scrollBy(autoScrollDelta)
            val activePageId = draggedPageId
            val activeCenter = dragCenterInRoot
            if (activePageId != null && activeCenter != null) {
                val targetIndex = resolvePageReorderTargetIndex(
                    pageIds = currentPages.map { page -> page.id },
                    pageBounds = pageTileBounds,
                    draggedPageId = activePageId,
                    dragCenter = activeCenter,
                    visibleBounds = listBounds,
                    horizontal = portraitWorkspace,
                )
                dragTargetIndex = targetIndex
                dragTargetPageId = resolvePageReorderTargetPageId(
                    pageIds = currentPages.map { page -> page.id },
                    draggedPageId = activePageId,
                    targetIndex = targetIndex,
                )
                autoScrollDelta = listBounds?.edgeScrollDelta(
                    pointer = if (portraitWorkspace) activeCenter.x else activeCenter.y,
                    horizontal = portraitWorkspace,
                    reversed = stripReversed,
                    thresholdPx = autoScrollThresholdPx,
                    maxScrollDeltaPx = maxAutoScrollDeltaPx,
                ) ?: 0f
            }
            delay(16L)
        }
    }

    val reorderEnabled = !uiState.isMutatingPage && !editingText && uiState.pages.size > 1

    fun startPageDrag(pageId: String) {
        val startBounds = pageTileBounds[pageId] ?: return
        draggedPageId = pageId
        dragStartBounds = startBounds
        dragOffset = Offset.Zero
        dragCenterInRoot = startBounds.center
        dragTargetPageId = null
        dragTargetIndex = null
        autoScrollDelta = 0f
    }

    fun updatePageDrag(dragAmount: Offset) {
        val activePageId = draggedPageId ?: return
        val startBounds = dragStartBounds ?: return
        val updatedOffset = dragOffset + dragAmount
        val updatedCenter = startBounds.center + updatedOffset
        dragOffset = updatedOffset
        dragCenterInRoot = updatedCenter
        val targetIndex = resolvePageReorderTargetIndex(
            pageIds = currentPages.map { page -> page.id },
            pageBounds = pageTileBounds,
            draggedPageId = activePageId,
            dragCenter = updatedCenter,
            visibleBounds = listBounds,
            horizontal = portraitWorkspace,
            reversed = stripReversed,
        )
        dragTargetIndex = targetIndex
        dragTargetPageId = resolvePageReorderTargetPageId(
            pageIds = currentPages.map { page -> page.id },
            draggedPageId = activePageId,
            targetIndex = targetIndex,
        )
        autoScrollDelta = listBounds?.edgeScrollDelta(
            pointer = if (portraitWorkspace) updatedCenter.x else updatedCenter.y,
            horizontal = portraitWorkspace,
            reversed = stripReversed,
            thresholdPx = autoScrollThresholdPx,
            maxScrollDeltaPx = maxAutoScrollDeltaPx,
        ) ?: 0f
    }

    fun endPageDrag() {
        val activePageId = draggedPageId
        val targetIndex = dragTargetIndex
        if (activePageId != null && targetIndex != null) {
            currentOnMovePage(activePageId, targetIndex)
        }
        draggedPageId = null
        dragStartBounds = null
        dragOffset = Offset.Zero
        dragCenterInRoot = null
        dragTargetPageId = null
        dragTargetIndex = null
        autoScrollDelta = 0f
    }

    fun cancelPageDrag() {
        draggedPageId = null
        dragStartBounds = null
        dragOffset = Offset.Zero
        dragCenterInRoot = null
        dragTargetPageId = null
        dragTargetIndex = null
        autoScrollDelta = 0f
    }

    if (pdfExportVisible && document != null && uiState.pages.isNotEmpty()) {
        val closePdfExport = {
            pdfExportVisible = false
            pdfOptions = pdfOptions.copy(password = null)
        }
        val firstPage = uiState.pages.first()
        val sheets by rememberPdfSheetsPreview(uiState.pages, pdfOptions)
        val pageCount = sheets?.sheetCount ?: pdfOptions.sheetCount(uiState.pages)
        PdfExportFlow(
            fileName = "${DocumentPresentationFormatter.safeFileStem(document.title)}.pdf",
            detail = pageCount.toPageCountLabel(),
            thumbnailPath = firstPage.previewImagePath(PreviewDisplaySize.CARD),
            thumbnailRevision = firstPage.updatedAtMillis,
            destinationLabel = exportDestinationLabel,
            options = pdfOptions,
            sheets = sheets,
            showIdCardLayout = hasIdCardPages,
            showBookLayout = hasBookPages,
            pageArrangements = pageArrangements(uiState.pages),
            onOptionsChanged = { pdfOptions = it },
            onDismiss = closePdfExport,
            onSave = {
                closePdfExport()
                onExportPdf(it)
            },
            onShare = {
                closePdfExport()
                onSharePdf(it)
            },
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ReviewTopBar(
                title = document?.title ?: stringResource(R.string.document_detail_document),
                pageCount = uiState.pages.size,
                onNavigateUp = handleNavigateUp,
                onOpenExportSheet = { exportSheetVisible = true },
                onRename = { renameDialogVisible = true },
                onEditTags = { tagSheetVisible = true },
                onDelete = { deleteDocumentDialogVisible = true },
                exportEnabled = !uiState.isExporting && uiState.pages.isNotEmpty(),
                pageReviewActive = !useMasterDetailLayout && isReviewingPage && selectedPage != null,
                onSharePage = requestSharePage,
                menuEnabled = document != null,
                onOpenText = { openText(selectedPage?.pageIndex ?: 0) },
                // Details docks beside the page where it fits and is a side sheet elsewhere; the
                // same button opens or closes it. Add page lives once, at the end of the strip.
                onOpenDetails = if (useWorkspace && document != null) ({
                    if (canDockInspector) inspectorHidden = !inspectorHidden else detailsOpen = true
                }) else null,
                detailsActive = showInlineInspector,
                showExport = useWorkspace,
                textEnabled = uiState.pages.isNotEmpty(),
                onOpenSign = { onOpenSign(selectedPage?.pageIndex ?: 0) },
                splitEnabled = uiState.pages.size >= 2,
                onSplitDocument = onSplitDocument,
                onOpenTool = { tool ->
                    document?.let { onOpenTool(tool, PdfToolSource.LibraryDocument(it.id, it.title)) }
                },
                onOpenToolHelp = onOpenToolHelp,
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            FullScreenLoader(modifier = Modifier.padding(innerPadding))
        } else if (useMasterDetailLayout && (useWorkspace || textContent == null)) {
            DocumentMasterDetailLayout(
                innerPadding = innerPadding,
                document = document,
                uiState = uiState,
                documentUpdatedDate = documentUpdatedDate,
                selectedPage = selectedPage,
                listState = listState,
                listBounds = listBounds,
                onListBoundsChanged = { listBounds = it },
                pageTileBounds = pageTileBounds,
                draggedPageId = draggedPageId,
                dragStartBounds = dragStartBounds,
                dragOffset = dragOffset,
                dragTargetPageId = dragTargetPageId,
                reorderEnabled = reorderEnabled,
                onStartPageDrag = ::startPageDrag,
                onUpdatePageDrag = ::updatePageDrag,
                onEndPageDrag = ::endPageDrag,
                onCancelPageDrag = ::cancelPageDrag,
                onNavigateUp = onNavigateUp,
                onOpenCamera = onOpenCamera,
                onImportImage = onImportImage,
                onSelectPage = onSelectPage,
                // Straight to the editor is for the workspace; a phone in landscape keeps the preview.
                onOpenPageEditor = if (useWorkspace) onEditPage else onOpenPageEditor,
                onReplacePage = onReplacePage,
                onShareSelectedPage = requestSharePage,
                onDeleteSelectedPage = { deleteDialogVisible = true },
                onAddPage = { addPageSheetVisible = true },
                onMoveToFolder = { moveSheetVisible = true },
                onEditTags = { tagSheetVisible = true },
                onPreviewPage = { pageId -> previewPageId = pageId },
                density = density,
                onOpenText = openText,
                onOpenSign = onOpenSign,
                workspace = useWorkspace,
                portrait = portraitWorkspace,
                onRename = { renameDialogVisible = true },
                onSplit = if (uiState.pages.size >= 2) onSplitDocument else null,
                onDeleteDocument = { deleteDocumentDialogVisible = true },
                showInspector = showInlineInspector,
                selectedText = selectedText,
                showingText = showingText,
                textContent = textContent,
                editingText = editingText,
                onShowPages = showPages,
                onMovePage = onMovePage,
            )
        } else if (textContent != null) {
            Column(Modifier.fillMaxSize().padding(innerPadding)) {
                DocumentWorkspaceTabs(
                    showingText = true,
                    onShowPages = showPages,
                    onShowText = {},
                    enabled = !editingText,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Box(Modifier.weight(1f).fillMaxWidth()) { textContent() }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = if (isCompactWidth) {
                    Alignment.TopStart
                } else {
                    Alignment.TopCenter
                },
            ) {
                // Page thumbnails keep a steady size; wider windows get more of them per row.
                val gridWidth = minOf(maxWidth, windowSizeInfo.contentMaxWidth.takeOrElse { maxWidth }) -
                    windowSizeInfo.horizontalPadding * 2
                val pageColumns = adaptiveColumnCount(gridWidth, PageGridCellMinWidth, minColumns = 2, maxColumns = 6)
                Box(
                    modifier = Modifier
                        .then(
                            if (isCompactWidth) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .widthIn(max = windowSizeInfo.contentMaxWidth)
                                    .fillMaxHeight()
                            },
                        )
                        .background(MaterialTheme.colorScheme.background)
                        .onGloballyPositioned { coordinates ->
                            listBounds = coordinates.boundsInRoot()
                        }
                        .pointerInput(reorderEnabled) {
                            if (!reorderEnabled) return@pointerInput
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    val bounds = listBounds ?: return@detectDragGesturesAfterLongPress
                                    val touchInRoot = bounds.topLeft + offset
                                    val pressedPageId = pageTileBounds.entries.firstOrNull { it.value.contains(touchInRoot) }?.key
                                    if (pressedPageId != null) {
                                        startPageDrag(pressedPageId)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggedPageId != null) {
                                        change.consume()
                                        updatePageDrag(dragAmount)
                                    }
                                },
                                onDragEnd = {
                                    if (draggedPageId != null) {
                                        endPageDrag()
                                    }
                                },
                                onDragCancel = {
                                    if (draggedPageId != null) {
                                        cancelPageDrag()
                                    }
                                },
                            )
                        },
                ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = windowSizeInfo.horizontalPadding,
                        top = 4.dp,
                        end = windowSizeInfo.horizontalPadding,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    userScrollEnabled = draggedPageId == null,
                ) {
            if (document == null) {
                item(key = "missing_document", contentType = "state_card") {
                    MissingDocumentCard(onNavigateUp = onNavigateUp)
                }
                return@LazyColumn
            }

            // Folder/date chips and tags form one header block, so tags don't get the full section gap.
            item(key = "document_metrics", contentType = "metrics") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DocumentMetricsRow(
                        groupLabel = uiState.currentGroup?.title,
                        updatedDate = documentUpdatedDate,
                        onMoveToFolder = { moveSheetVisible = true },
                    )
                    // Hidden until the user has made a tag; before that, ⋮ › Edit tags is the way in.
                    if (uiState.showTagsRow) {
                        DocumentTagsRow(tags = uiState.tags, onEditTags = { tagSheetVisible = true })
                    }
                }
            }

            if (uiState.pages.isEmpty()) {
                item(key = "empty_document", contentType = "state_card") {
                    EmptyDocumentCard(
                        actionsEnabled = !uiState.isMutatingPage,
                        onCapture = onOpenCamera,
                        onUploadImage = onImportImage,
                    )
                }
            } else if (!useMasterDetailLayout && isReviewingPage && selectedPage != null) {
                item(key = "selected_page", contentType = "selected_page") {
                    SelectedPageCard(
                        page = selectedPage,
                        pageCount = uiState.pages.size,
                        onPreview = { previewPageId = selectedPage.id },
                    )
                }
                item(key = "review_actions", contentType = "review_actions") {
                    ReviewActionDock(
                        enabled = !uiState.isMutatingPage,
                        onEdit = { onOpenPageEditor(selectedPage.id) },
                        onReplace = { onReplacePage(selectedPage.id) },
                        onText = { openText(selectedPage.pageIndex) },
                        onShare = requestSharePage,
                        onDelete = { deleteDialogVisible = true },
                    )
                }
            } else {
                item(key = "pages_header", contentType = "section_header") {
                    DocumentPagesHeader(
                        compact = false,
                        showReorderHint = reorderEnabled,
                        actionsEnabled = !uiState.isMutatingPage,
                        onAddPage = { addPageSheetVisible = true },
                    )
                }
                // The add tile takes the next free cell after the last page, like "New folder"
                // does in the library shelf. A null entry marks it.
                items(
                    items = (uiState.pages + listOf<ScanPage?>(null)).chunked(pageColumns),
                    key = { rowPages -> rowPages.joinToString(separator = "-") { page -> page?.id ?: "add" } },
                    contentType = { "page_row" },
                ) { rowPages ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowPages.forEach { page ->
                            if (page == null) {
                                AddPageTile(
                                    enabled = !uiState.isMutatingPage && draggedPageId == null,
                                    compact = pageColumns == 1,
                                    onClick = { addPageSheetVisible = true },
                                    modifier = Modifier.weight(1f),
                                )
                                return@forEach
                            }
                            DisposableEffect(page.id) {
                                onDispose {
                                    pageTileBounds.remove(page.id)
                                }
                            }
                            val isDragging = draggedPageId == page.id
                            PageOverviewTile(
                                page = page,
                                pageCount = uiState.pages.size,
                                isDragging = isDragging,
                                isDropTarget = dragTargetPageId == page.id,
                                isSelected = draggedPageId == null && page.id == selectedPage?.id,
                                compact = pageColumns == 1,
                                reorderEnabled = reorderEnabled && !isReviewingPage,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        alpha = if (isDragging) 0.28f else 1f
                                    }
                                    .onGloballyPositioned { coordinates ->
                                        pageTileBounds[page.id] = coordinates.boundsInRoot()
                                    },
                                onClick = {
                                    if (draggedPageId == null) {
                                        onOpenPageEditor(page.id)
                                    }
                                },
                            )
                        }
                        val emptyCells = pageColumns - rowPages.size
                        repeat(emptyCells) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
                val draggedPage = draggedPageId?.let { pageId ->
                    uiState.pages.firstOrNull { page -> page.id == pageId }
                }
                val startBounds = dragStartBounds
                val containerBounds = listBounds
                if (draggedPage != null && startBounds != null && containerBounds != null) {
                    val overlayHeight = startBounds.height
                    val containerHeight = containerBounds.height
                    PageOverviewTile(
                        page = draggedPage,
                        pageCount = uiState.pages.size,
                        isDragging = true,
                        isDropTarget = false,
                        compact = pageColumns == 1,
                        modifier = Modifier
                            .width(with(density) { startBounds.width.toDp() })
                            .height(with(density) { overlayHeight.toDp() })
                            .offset {
                                val rawX = startBounds.left - containerBounds.left + dragOffset.x
                                val rawY = startBounds.top - containerBounds.top + dragOffset.y
                                IntOffset(
                                    x = rawX.roundToInt(),
                                    y = rawY
                                        .coerceIn(0f, (containerHeight - overlayHeight).coerceAtLeast(0f))
                                        .roundToInt(),
                                )
                            }
                            .zIndex(10f)
                            .graphicsLayer {
                                scaleX = 1.02f
                                scaleY = 1.02f
                            },
                        onClick = {},
                    )
                }
                }
            }
        }
    }

    if (deleteDialogVisible && selectedPage != null) {
        ScanlyConfirmDialog(
            title = stringResource(R.string.document_detail_delete_page),
            text = TrashCopy.page(selectedPage.pageIndex + 1),
            confirmLabel = stringResource(R.string.library_card_presentation_delete),
            onDismiss = { deleteDialogVisible = false },
            onConfirm = {
                deleteDialogVisible = false
                isReviewingPage = false
                onDeleteSelectedPage()
            },
            confirmDestructive = true,
        )
    }

    if (previewPage != null) {
        ZoomableImageDialog(
            imagePath = previewPage.processedImagePath ?: previewPage.rawImagePath ?: previewPage.thumbnailPath,
            title = stringResource(R.string.trash_use_cases_page, previewPage.pageIndex + 1),
            onDismiss = { previewPageId = null },
        )
    }

    if (detailsOpen && !showInlineInspector && document != null) {
        DocumentSideSheet(onDismiss = { detailsOpen = false }) {
            DocumentWorkspaceInspector(
                document = document,
                uiState = uiState,
                selectedText = selectedText,
                onMoveToFolder = { detailsOpen = false; moveSheetVisible = true },
                onEditTags = { detailsOpen = false; tagSheetVisible = true },
                onRename = { detailsOpen = false; renameDialogVisible = true },
                onSplit = if (uiState.pages.size >= 2) ({ detailsOpen = false; onSplitDocument() }) else null,
                onDelete = { detailsOpen = false; deleteDocumentDialogVisible = true },
                onClose = { detailsOpen = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    if (sharePageSheetVisible && selectedPage != null) {
        SharePageSheet(
            pageNumber = selectedPage.pageIndex + 1,
            pageCount = uiState.pages.size,
            onDismiss = { sharePageSheetVisible = false },
            onSharePage = {
                sharePageSheetVisible = false
                onShareSelectedPage()
            },
            onShareDocument = {
                sharePageSheetVisible = false
                onSharePdf(defaultPdfExportOptions(uiState.pages))
            },
        )
    }

    if (exportSheetVisible && document != null) {
        ExportShareSheet(
            pageCount = uiState.pages.size,
            exportInProgress = uiState.isExporting,
            onDismiss = { exportSheetVisible = false },
            onExportPdf = {
                exportSheetVisible = false
                pdfExportVisible = true
            },
            onSaveImageArchive = {
                exportSheetVisible = false
                onExportImageArchive()
            },
            onShareImages = {
                exportSheetVisible = false
                onShareImages()
            },
        )
    }

    if (moveSheetVisible && document != null) {
        MoveToFolderSheet(
            currentGroupId = document.groupId,
            groups = uiState.availableGroups,
            onDismiss = { moveSheetVisible = false },
            onSelectFolder = { groupId ->
                moveSheetVisible = false
                onMoveToGroup(groupId)
            },
            onCreateFolderAndMove = { name ->
                moveSheetVisible = false
                onCreateFolderAndMove(name)
            },
            onSuggestFolderName = onSuggestGroupTitle,
        )
    }

    if (addPageSheetVisible) {
        AddPageSheet(
            onDismiss = { addPageSheetVisible = false },
            onCapture = {
                addPageSheetVisible = false
                onOpenCamera()
            },
            onUploadImage = {
                addPageSheetVisible = false
                onImportImage()
            },
        )
    }

    if (tagSheetVisible && document != null) {
        TagEditorSheet(
            allTags = uiState.allTags,
            selectedTagIds = uiState.tags.map { it.id }.toSet(),
            onDismiss = { tagSheetVisible = false },
            onSave = { tagIds, newTagNames ->
                tagSheetVisible = false
                onSaveTags(tagIds, newTagNames)
            },
        )
    }

    if (renameDialogVisible && document != null) {
        DocumentTitleDialog(
            title = stringResource(R.string.document_detail_rename_document),
            initialValue = document.title,
            confirmLabel = stringResource(R.string.document_detail_save),
            onDismiss = { renameDialogVisible = false },
            onConfirm = { value ->
                renameDialogVisible = false
                onRenameDocument(value)
            },
        )
    }

    if (deleteDocumentDialogVisible && document != null) {
        ScanlyConfirmDialog(
            title = stringResource(R.string.document_detail_delete_document_2),
            text = TrashCopy.document(document.title),
            confirmLabel = stringResource(R.string.library_card_presentation_delete),
            onDismiss = { deleteDocumentDialogVisible = false },
            onConfirm = {
                deleteDocumentDialogVisible = false
                onDeleteDocument()
            },
            confirmDestructive = true,
        )
    }

    if (uiState.isExporting) {
        ExportProgressOverlay(
            message = uiState.exportMessage ?: stringResource(R.string.document_detail_preparing_export),
            onCancel = onCancelExport.takeIf { uiState.canCancelExport },
        )
    }

    if (uiState.isImporting) {
        ScanlyImportProgressOverlay(
            current = uiState.importCurrent,
            total = uiState.importTotal,
            stageLabel = uiState.importStageLabel.ifBlank { stringResource(R.string.document_detail_working_on_your_photos) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewTopBar(
    title: String,
    pageCount: Int,
    onNavigateUp: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onDelete: () -> Unit,
    exportEnabled: Boolean,
    pageReviewActive: Boolean,
    onSharePage: () -> Unit,
    menuEnabled: Boolean,
    onOpenText: () -> Unit,
    onOpenDetails: (() -> Unit)?,
    showExport: Boolean,
    detailsActive: Boolean = false,
    textEnabled: Boolean,
    onOpenSign: () -> Unit,
    splitEnabled: Boolean,
    onSplitDocument: () -> Unit,
    onOpenTool: (PdfReaderTool) -> Unit,
    onOpenToolHelp: (PdfReaderTool) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showPdfTools by rememberSaveable { mutableStateOf(false) }

    TopAppBar(
        title = {
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pageCount.toPageCountLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            ChromeIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.zoomable_image_back),
                onClick = onNavigateUp,
            )
        },
            actions = {
                if (onOpenDetails != null) IconButton(
                    onClick = onOpenDetails,
                    colors = if (detailsActive) {
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    } else IconButtonDefaults.iconButtonColors(),
                    modifier = Modifier.semantics { selected = detailsActive },
                ) {
                    Icon(Icons.Outlined.Info, stringResource(R.string.qr_scan_details))
                }
                if (showExport) Button(
                    onClick = onOpenExportSheet,
                    enabled = exportEnabled,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Icon(ScanlyIcons.Export, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.document_detail_export_share))
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        enabled = menuEnabled,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.document_detail_document_options),
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        if (pageReviewActive) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.document_detail_share_page)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Share, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    onSharePage()
                                },
                            )
                        }
                        if (!showExport) DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_detail_export_share)) },
                            leadingIcon = {
                                Icon(ScanlyIcons.Export, contentDescription = null)
                            },
                            enabled = exportEnabled,
                            onClick = {
                                showMenu = false
                                onOpenExportSheet()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_detail_sign_document)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Draw, contentDescription = null)
                            },
                            enabled = textEnabled,
                            onClick = {
                                showMenu = false
                                onOpenSign()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_detail_extract_text)) },
                            leadingIcon = {
                                Icon(ScanlyIcons.RecognizeText, contentDescription = null)
                            },
                            enabled = textEnabled,
                            onClick = {
                                showMenu = false
                                onOpenText()
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_split_title)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.ContentCut, contentDescription = null)
                            },
                            enabled = splitEnabled,
                            onClick = {
                                showMenu = false
                                onSplitDocument()
                            },
                        )
                        // The PDF-only tools live in one sheet so the menu stays short.
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_menu_pdf_tools)) },
                            leadingIcon = {
                                Icon(ScanlyIcons.Tools, contentDescription = null)
                            },
                            trailingIcon = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            enabled = exportEnabled,
                            onClick = {
                                showMenu = false
                                showPdfTools = true
                            },
                            modifier = Modifier.testTag("document_menu_pdf_tools"),
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.document_detail_rename_document)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                showMenu = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.tags_document_edit)) },
                            leadingIcon = {
                                Icon(ScanlyIcons.Tag, contentDescription = null)
                            },
                            onClick = {
                                showMenu = false
                                onEditTags()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.document_detail_delete_document),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

    if (showPdfTools) {
        DocumentPdfToolsSheet(
            documentTitle = title,
            tools = DocumentMenuTools,
            onDismiss = { showPdfTools = false },
            onOpenTool = { tool ->
                showPdfTools = false
                onOpenTool(tool)
            },
            onOpenToolHelp = { tool ->
                showPdfTools = false
                onOpenToolHelp(tool)
            },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AddPageSheet(
    onDismiss: () -> Unit,
    onCapture: () -> Unit,
    onUploadImage: () -> Unit,
) {
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = { MaterialTheme.colorScheme.surface },
    ) {
        ScanlySheetContent {
            Text(
                text = stringResource(R.string.document_detail_add_page),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.document_detail_capture_a_new_scan_or, ImageImportSupport.MAX_IMAGES_PER_IMPORT),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExportActionRow(
                icon = Icons.Outlined.CameraAlt,
                title = stringResource(R.string.scan_session_capture),
                description = stringResource(R.string.document_detail_open_the_camera_to_scan),
                enabled = true,
                onClick = onCapture,
            )
            ExportActionRow(
                icon = Icons.Outlined.AddPhotoAlternate,
                title = stringResource(R.string.document_detail_choose_images),
                description = stringResource(R.string.document_detail_pick_up_to_images_from, ImageImportSupport.MAX_IMAGES_PER_IMPORT),
                enabled = true,
                onClick = onUploadImage,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ExportShareSheet(
    pageCount: Int,
    exportInProgress: Boolean,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onSaveImageArchive: () -> Unit,
    onShareImages: () -> Unit,
) {
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = { MaterialTheme.colorScheme.surface },
    ) {
        ScanlySheetContent {
            if (`in`.c1ph3rj.scanly.feature.pip.LocalPipPreferences.current.showCelebrations && pageCount > 0) {
                `in`.c1ph3rj.scanly.feature.pip.PipSays(
                    line = `in`.c1ph3rj.scanly.feature.pip.PipLines.exportReady(pageCount),
                    mood = `in`.c1ph3rj.scanly.feature.pip.PipMood.HAPPY,
                    size = 48.dp,
                    layout = `in`.c1ph3rj.scanly.feature.pip.PipLayout.BESIDE,
                    bubbleMaxWidth = 260.dp,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.document_detail_export_share),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            ExportActionRow(
                title = stringResource(R.string.pdf_export_title),
                enabled = !exportInProgress,
                onClick = onExportPdf,
            ) { tint ->
                ExportFileIcon(isArchive = false, modifier = Modifier.size(24.dp), tint = tint)
            }
            ExportActionRow(
                icon = Icons.Outlined.FolderZip,
                title = stringResource(R.string.document_detail_save_images_zip),
                enabled = !exportInProgress,
                onClick = onSaveImageArchive,
            )
            ExportActionRow(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.document_detail_share_pages),
                enabled = !exportInProgress,
                onClick = onShareImages,
            )
        }
    }
}

@Composable
internal fun ExportProgressOverlay(
    message: String,
    /** Shown as a Cancel button when the export can still be stopped. */
    onCancel: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.44f))
            // Nothing underneath reacts while the file is being made.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CircularProgressIndicator()
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(R.string.document_detail_please_wait_while_the_file),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onCancel != null) {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.export_share_cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentMasterDetailLayout(
    innerPadding: PaddingValues,
    document: ScanDocument?,
    uiState: DocumentDetailUiState,
    documentUpdatedDate: String?,
    selectedPage: ScanPage?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    listBounds: Rect?,
    onListBoundsChanged: (Rect) -> Unit,
    pageTileBounds: MutableMap<String, Rect>,
    draggedPageId: String?,
    dragStartBounds: Rect?,
    dragOffset: Offset,
    dragTargetPageId: String?,
    reorderEnabled: Boolean,
    onStartPageDrag: (String) -> Unit,
    onUpdatePageDrag: (Offset) -> Unit,
    onEndPageDrag: () -> Unit,
    onCancelPageDrag: () -> Unit,
    onNavigateUp: () -> Unit,
    onOpenCamera: () -> Unit,
    onImportImage: () -> Unit,
    onSelectPage: (String) -> Unit,
    onOpenPageEditor: (String) -> Unit,
    onReplacePage: (String) -> Unit,
    onShareSelectedPage: () -> Unit,
    onDeleteSelectedPage: () -> Unit,
    onAddPage: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onPreviewPage: (String) -> Unit,
    density: Density,
    onOpenText: (pageIndex: Int) -> Unit,
    onOpenSign: (pageIndex: Int) -> Unit,
    workspace: Boolean,
    showInspector: Boolean,
    selectedText: PageText?,
    showingText: Boolean,
    textContent: (@Composable () -> Unit)?,
    editingText: Boolean,
    onShowPages: () -> Unit,
    onMovePage: (String, Int) -> Unit,
    portrait: Boolean = false,
    onRename: () -> Unit = {},
    onSplit: (() -> Unit)? = null,
    onDeleteDocument: () -> Unit = {},
) {
    LaunchedEffect(workspace, selectedPage?.id) {
        if (workspace && draggedPageId == null && selectedPage != null &&
            listState.layoutInfo.visibleItemsInfo.none { it.key == selectedPage.id }
        ) {
            listState.scrollToItem(selectedPage.pageIndex)
        }
    }
    // pointerInput only restarts on reorderEnabled, so its lambdas must read the latest values
    // through these instead of the first composition's (listBounds is null then).
    val currentListBounds by rememberUpdatedState(listBounds)
    val currentDraggedPageId by rememberUpdatedState(draggedPageId)
    val currentOnStartPageDrag by rememberUpdatedState(onStartPageDrag)
    val currentOnUpdatePageDrag by rememberUpdatedState(onUpdatePageDrag)
    val currentOnEndPageDrag by rememberUpdatedState(onEndPageDrag)
    val currentOnCancelPageDrag by rememberUpdatedState(onCancelPageDrag)
    val stripTileWidth = if (portrait) 84.dp else 104.dp
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl

    val pageTile: @Composable (ScanPage, Modifier) -> Unit = { page, tileModifier ->
        DisposableEffect(page.id) {
            onDispose { pageTileBounds.remove(page.id) }
        }
        val isDragging = draggedPageId == page.id
        val pageLabel = stringResource(R.string.trash_use_cases_page, page.pageIndex + 1)
        val before = stringResource(R.string.pdf_merge_move_up, pageLabel)
        val after = stringResource(R.string.pdf_merge_move_down, pageLabel)
        PageOverviewTile(
            page = page,
            pageCount = uiState.pages.size,
            isDragging = isDragging,
            isDropTarget = dragTargetPageId == page.id,
            isSelected = draggedPageId == null && page.id == selectedPage?.id,
            compact = !workspace,
            reorderEnabled = reorderEnabled,
            modifier = tileModifier
                .semantics {
                    selected = page.id == selectedPage?.id
                    if (workspace && reorderEnabled) {
                        customActions = buildList {
                            if (page.pageIndex > 0) add(CustomAccessibilityAction(before) {
                                onMovePage(page.id, page.pageIndex - 1); true
                            })
                            if (page.pageIndex < uiState.pages.lastIndex) add(CustomAccessibilityAction(after) {
                                onMovePage(page.id, page.pageIndex + 1); true
                            })
                        }
                    }
                }
                .graphicsLayer { alpha = if (isDragging) 0.28f else 1f }
                .onGloballyPositioned { coordinates ->
                    pageTileBounds[page.id] = coordinates.boundsInRoot()
                },
            onClick = {
                if (draggedPageId == null && !editingText) {
                    onSelectPage(page.id)
                }
            },
        )
    }

    val strip: @Composable (Modifier) -> Unit = { stripModifier ->
        Box(
            modifier = stripModifier
                .background(MaterialTheme.colorScheme.background)
                .onGloballyPositioned { coordinates ->
                    onListBoundsChanged(coordinates.boundsInRoot())
                }
                .pointerInput(reorderEnabled) {
                    if (!reorderEnabled) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            val bounds = currentListBounds ?: return@detectDragGesturesAfterLongPress
                            val touchInRoot = bounds.topLeft + offset
                            val pressedPageId = pageTileBounds.entries.firstOrNull { it.value.contains(touchInRoot) }?.key
                            if (pressedPageId != null) {
                                currentOnStartPageDrag(pressedPageId)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (currentDraggedPageId != null) {
                                change.consume()
                                currentOnUpdatePageDrag(dragAmount)
                            }
                        },
                        onDragEnd = {
                            if (currentDraggedPageId != null) {
                                currentOnEndPageDrag()
                            }
                        },
                        onDragCancel = {
                            if (currentDraggedPageId != null) {
                                currentOnCancelPageDrag()
                            }
                        },
                    )
                },
        ) {
            if (portrait) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                    userScrollEnabled = draggedPageId == null,
                ) {
                    if (document != null) {
                        items(items = uiState.pages, key = { it.id }, contentType = { "page_tile" }) { page ->
                            pageTile(page, Modifier.width(stripTileWidth))
                        }
                        item(key = "add_page", contentType = "add_page") {
                            AddPageTile(
                                enabled = !uiState.isMutatingPage && draggedPageId == null && !editingText,
                                compact = false,
                                onClick = onAddPage,
                                modifier = Modifier.width(stripTileWidth),
                                narrow = true,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (workspace) 8.dp else 20.dp,
                        top = 4.dp,
                        end = if (workspace) 8.dp else 12.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = draggedPageId == null,
                ) {
                    if (document == null) {
                        item(key = "missing_document") {
                            MissingDocumentCard(onNavigateUp = onNavigateUp)
                        }
                        return@LazyColumn
                    }

                    if (!workspace) {
                        item(key = "document_metrics") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                DocumentMetricsRow(
                                    groupLabel = uiState.currentGroup?.title,
                                    updatedDate = documentUpdatedDate,
                                    onMoveToFolder = onMoveToFolder,
                                )
                                if (uiState.showTagsRow) {
                                    DocumentTagsRow(tags = uiState.tags, onEditTags = onEditTags)
                                }
                            }
                        }
                        item(key = "pages_header") {
                            DocumentPagesHeader(
                                compact = true,
                                showReorderHint = reorderEnabled,
                                actionsEnabled = !uiState.isMutatingPage && !editingText,
                                onAddPage = onAddPage,
                            )
                        }
                    }

                    if (uiState.pages.isEmpty() && !workspace) {
                        item(key = "empty_document_hint") {
                            Text(
                                text = stringResource(R.string.document_detail_use_scan_or_import_to),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    } else {
                        items(items = uiState.pages, key = { it.id }, contentType = { "page_tile" }) { page ->
                            pageTile(page, Modifier.fillMaxWidth())
                        }
                        item(key = "add_page", contentType = "add_page") {
                            AddPageTile(
                                enabled = !uiState.isMutatingPage && draggedPageId == null && !editingText,
                                compact = !workspace,
                                onClick = onAddPage,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            val draggedPage = draggedPageId?.let { pageId ->
                uiState.pages.firstOrNull { page -> page.id == pageId }
            }
            val startBounds = dragStartBounds
            val containerBounds = listBounds
            if (draggedPage != null && startBounds != null && containerBounds != null) {
                PageOverviewTile(
                    page = draggedPage,
                    pageCount = uiState.pages.size,
                    isDragging = true,
                    isDropTarget = false,
                    compact = !workspace,
                    modifier = Modifier
                        .width(with(density) { startBounds.width.toDp() })
                        .height(with(density) { startBounds.height.toDp() })
                        .absoluteOffset {
                            val rawX = startBounds.left - containerBounds.left + dragOffset.x
                            // The tile is laid out from the container's start, its right edge in RTL.
                            val origin = if (rightToLeft) containerBounds.width - startBounds.width else 0f
                            val rawY = startBounds.top - containerBounds.top + dragOffset.y
                            // Keep the lifted tile inside the strip along its scrolling axis.
                            IntOffset(
                                x = ((if (portrait) {
                                    rawX.coerceIn(0f, (containerBounds.width - startBounds.width).coerceAtLeast(0f))
                                } else rawX) - origin).roundToInt(),
                                y = (if (portrait) rawY else {
                                    rawY.coerceIn(0f, (containerBounds.height - startBounds.height).coerceAtLeast(0f))
                                }).roundToInt(),
                            )
                        }
                        .zIndex(10f)
                        .graphicsLayer {
                            scaleX = 1.02f
                            scaleY = 1.02f
                        },
                    onClick = {},
                )
            }
        }
    }

    val pagePane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .background(if (workspace) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.background)
                .padding(horizontal = if (workspace) 12.dp else 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (workspace && selectedPage != null) {
                // Pages | Text on the left, the one page counter on the right (Pages only: the
                // text view keeps its own pager next to its find bar).
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DocumentWorkspaceTabs(
                        showingText = showingText,
                        onShowPages = onShowPages,
                        onShowText = { onOpenText(selectedPage.pageIndex) },
                        enabled = !editingText,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.weight(0.01f))
                    if (!showingText) {
                        PagePreviewToolButton(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            stringResource(R.string.onboarding_previous_page),
                            selectedPage.pageIndex > 0,
                            { uiState.pages.getOrNull(selectedPage.pageIndex - 1)?.let { onSelectPage(it.id) } },
                        )
                        Text(
                            stringResource(R.string.document_detail_page_of, selectedPage.pageIndex + 1, uiState.pages.size),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                        )
                        PagePreviewToolButton(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            stringResource(R.string.sign_editor_next_page),
                            selectedPage.pageIndex < uiState.pages.lastIndex,
                            { uiState.pages.getOrNull(selectedPage.pageIndex + 1)?.let { onSelectPage(it.id) } },
                        )
                        PagePreviewToolButton(
                            Icons.Filled.OpenInFull,
                            stringResource(R.string.document_detail_open_zoom_view),
                            true,
                            { onPreviewPage(selectedPage.id) },
                        )
                    }
                }
            }
            when {
                textContent != null -> Box(Modifier.fillMaxWidth().weight(1f)) { textContent() }
                document == null -> {
                    MissingDocumentCard(onNavigateUp = onNavigateUp)
                }
                uiState.pages.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyDocumentCard(
                            actionsEnabled = !uiState.isMutatingPage,
                            onCapture = onOpenCamera,
                            onUploadImage = onImportImage,
                            modifier = Modifier.widthIn(max = 420.dp),
                        )
                    }
                }
                selectedPage != null -> {
                    val imagePath = selectedPage.processedImagePath ?: selectedPage.rawImagePath ?: selectedPage.thumbnailPath
                    val zoomState = rememberZoomableImageState(imagePath)
                    val resetZoom = rememberZoomReset(zoomState)
                    if (!workspace) {
                        // Phone landscape: title and actions in their own toolbar above the page.
                        PagePreviewToolbar(
                            title = stringResource(R.string.document_detail_page_of, selectedPage.pageIndex + 1, uiState.pages.size),
                            enabled = !uiState.isMutatingPage,
                            zoomActive = zoomState.isZoomActive,
                            onResetZoom = resetZoom,
                            onEdit = { onOpenPageEditor(selectedPage.id) },
                            onRetake = { onReplacePage(selectedPage.id) },
                            onText = { onOpenText(selectedPage.pageIndex) },
                            onSign = { onOpenSign(selectedPage.pageIndex) },
                            onShare = onShareSelectedPage,
                            onDelete = onDeleteSelectedPage,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraLarge),
                    ) {
                        ZoomableImageViewer(
                            imagePath = imagePath,
                            title = stringResource(R.string.document_detail_page_of, selectedPage.pageIndex + 1, uiState.pages.size),
                            onNavigateUp = null,
                            state = zoomState,
                            showTopBar = false,
                            canvasColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        if (workspace && zoomState.isZoomActive) {
                            ChromeIconButton(
                                icon = Icons.Filled.FitScreen,
                                contentDescription = stringResource(R.string.zoomable_image_reset_zoom),
                                onClick = resetZoom,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (workspace) {
                        PageActionBar(
                            enabled = !uiState.isMutatingPage && !editingText,
                            onEdit = { onOpenPageEditor(selectedPage.id) },
                            onRetake = { onReplacePage(selectedPage.id) },
                            onSign = { onOpenSign(selectedPage.pageIndex) },
                            onShare = onShareSelectedPage,
                            onDelete = onDeleteSelectedPage,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }
                else -> {
                    DocumentDetailPlaceholder(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }

    if (portrait) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            pagePane(Modifier.fillMaxWidth().weight(1f))
            // The filmstrip only belongs to the page view; Text keeps its full height.
            if (textContent == null && uiState.pages.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                strip(
                    Modifier
                        .fillMaxWidth()
                        .height(if (LocalDensity.current.fontScale > 1.3f) 172.dp else 152.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(MaterialTheme.colorScheme.background),
    ) {
        strip(
            Modifier
                .then(if (workspace) Modifier.width(stripTileWidth + 16.dp) else Modifier.weight(0.36f))
                .fillMaxHeight(),
        )
        VerticalDivider(
            modifier = Modifier.fillMaxHeight(),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
        pagePane(Modifier.weight(if (workspace) 1f else 0.64f).fillMaxHeight())
        if (showInspector && document != null) {
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DocumentWorkspaceInspector(
                document = document,
                uiState = uiState,
                selectedText = selectedText,
                onMoveToFolder = onMoveToFolder,
                onEditTags = onEditTags,
                onRename = onRename,
                onSplit = onSplit,
                onDelete = onDeleteDocument,
                modifier = Modifier.width(296.dp).fillMaxHeight(),
            )
        }
    }
}

/**
 * The page's own actions under the page, each with an icon and a label, so "Retake" and "Sign"
 * read as words instead of a camera and a pen.
 */
@Composable
private fun PageActionBar(
    enabled: Boolean,
    onEdit: () -> Unit,
    onRetake: () -> Unit,
    onSign: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        // The buttons share the width, so a long translation shrinks or wraps instead of pushing
        // Delete, the last one, off the end.
        Row(
            modifier = Modifier.padding(6.dp).widthIn(max = 460.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            PageActionButton(Icons.Outlined.Edit, stringResource(R.string.document_detail_edit), enabled, onEdit, highlighted = true)
            PageActionButton(Icons.Outlined.CameraAlt, stringResource(R.string.document_detail_retake), enabled, onRetake)
            PageActionButton(Icons.Outlined.Draw, stringResource(R.string.page_image_preview_sign), enabled, onSign)
            PageActionButton(Icons.Outlined.Share, stringResource(R.string.document_detail_share_2), enabled, onShare)
            PageActionButton(
                Icons.Outlined.Delete,
                stringResource(R.string.library_card_presentation_delete),
                enabled,
                onDelete,
                contentColor = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RowScope.PageActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val container = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        highlighted -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> contentColor
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = container,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.weight(1f).fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            EditorToolLabel(text = label, color = tint)
        }
    }
}

@Composable
private fun DocumentWorkspaceTabs(
    showingText: Boolean,
    onShowPages: () -> Unit,
    onShowText: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.widthIn(max = 280.dp).fillMaxWidth()) {
        SegmentedButton(
            selected = !showingText,
            onClick = onShowPages,
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            label = { Text(stringResource(R.string.document_detail_pages)) },
        )
        SegmentedButton(
            selected = showingText,
            onClick = onShowText,
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            label = { Text(stringResource(R.string.page_text_text)) },
        )
    }
}

@Composable
private fun DocumentWorkspaceInspector(
    document: ScanDocument,
    uiState: DocumentDetailUiState,
    selectedText: PageText?,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onRename: () -> Unit,
    onSplit: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier,
    onClose: (() -> Unit)? = null,
) {
    // Extracted text lives under Text only; this panel is about the document itself.
    Column(
        modifier.background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.qr_scan_details),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (onClose != null) IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.zoomable_image_close))
            }
        }
        selectedText?.kind?.let { Text(stringResource(it.labelRes), style = MaterialTheme.typography.labelLarge) }
        OutlinedButton(onClick = onMoveToFolder, modifier = Modifier.fillMaxWidth()) {
            Icon(
                if (uiState.currentGroup == null) Icons.Outlined.FolderOff else Icons.Outlined.Folder,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(uiState.currentGroup?.title ?: stringResource(R.string.shared_no_folder), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        DocumentTagsRow(tags = uiState.tags, onEditTags = onEditTags)
        HorizontalDivider()
        Text(uiState.pages.size.toPageCountLabel(), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.common_two_parts, stringResource(R.string.qr_history_created), document.createdAtMillis.toReadableDateTime()),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            stringResource(R.string.common_two_parts, stringResource(R.string.library_wide_column_modified), document.updatedAtMillis.toReadableDateTime()),
            style = MaterialTheme.typography.bodySmall,
        )
        HorizontalDivider()
        InspectorAction(Icons.Outlined.Edit, stringResource(R.string.library_card_presentation_rename), onRename)
        if (onSplit != null) {
            InspectorAction(Icons.Outlined.ContentCut, stringResource(R.string.document_split_title), onSplit)
        }
        InspectorAction(
            Icons.Outlined.Delete,
            stringResource(R.string.document_detail_delete_document),
            onDelete,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun InspectorAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.textButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DocumentMetricsRow(
    groupLabel: String?,
    updatedDate: String?,
    onMoveToFolder: () -> Unit,
) {
    // Date is measured first (no weight) so it never gets crushed. Folder may
    // use remaining space up to its content width only (weight fill=false) —
    // never stretch into an empty elongated pill.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MetricChip(
            label = groupLabel ?: stringResource(R.string.shared_no_folder),
            icon = if (groupLabel == null) Icons.Outlined.FolderOff else Icons.Outlined.Folder,
            onClick = onMoveToFolder,
            modifier = Modifier.weight(1f, fill = false),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
        )
        // Page count is already under the document title — no duplicate chip.
        updatedDate?.let { date ->
            MetricChip(label = date)
        }
    }
}

@Composable
private fun DocumentPagesHeader(
    compact: Boolean,
    showReorderHint: Boolean,
    actionsEnabled: Boolean,
    onAddPage: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
        ) {
            Text(
                text = stringResource(R.string.document_detail_pages),
                style = if (compact) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                fontWeight = FontWeight.SemiBold,
            )
            if (showReorderHint) {
                Text(
                    text = if (compact) {
                        stringResource(R.string.document_detail_long_press_and_drag_to)
                    } else {
                        stringResource(R.string.document_detail_tap_to_review_long_press)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ChromeIconButton(
            icon = Icons.Filled.Add,
            contentDescription = stringResource(R.string.document_detail_add_page),
            onClick = onAddPage,
            enabled = actionsEnabled,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun DocumentDetailPlaceholder(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.document_detail_select_a_page_to_preview),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MissingDocumentCard(
    onNavigateUp: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.document_detail_document_not_found),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.document_detail_return_to_the_library_and),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onNavigateUp) {
                Text(text = stringResource(R.string.zoomable_image_back))
            }
        }
    }
}

@Composable
private fun EmptyDocumentCard(
    actionsEnabled: Boolean,
    onCapture: () -> Unit,
    onUploadImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    `in`.c1ph3rj.scanly.feature.components.PipEmptyState(
        pipLine = `in`.c1ph3rj.scanly.feature.pip.PipLines.DOCUMENT_NO_PAGES,
        pipMood = `in`.c1ph3rj.scanly.feature.pip.PipMood.TALK,
        title = stringResource(R.string.document_detail_no_pages_yet),
        description = stringResource(R.string.document_detail_scan_a_page_or_import, ImageImportSupport.MAX_IMAGES_PER_IMPORT),
        actionLabel = stringResource(R.string.document_detail_scan_a_page),
        onAction = onCapture,
        actionIcon = Icons.Outlined.CameraAlt,
        actionEnabled = actionsEnabled,
        secondaryActionLabel = stringResource(R.string.document_detail_import_images),
        onSecondaryAction = onUploadImage,
        secondaryActionEnabled = actionsEnabled,
        modifier = modifier,
    )
}

@Composable
private fun SelectedPageCard(
    page: ScanPage,
    pageCount: Int,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val capturedDate = remember(page.createdAtMillis) {
        page.createdAtMillis.toReadableDateTime()
    }
    val previewMaxHeight = 280.dp
    // Surface(onClick) clips the ripple to the rounded shape; a clickable modifier did not.
    Surface(
        onClick = onPreview,
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expanded) Modifier.fillMaxHeight() else Modifier)
                .padding(if (expanded) 14.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 12.dp else 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.document_detail_page_of, page.pageIndex + 1, pageCount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = capturedDate,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MetricChip(
                    label = page.processingState.toDisplayLabel(),
                    containerColor = page.processingState.toContainerColor(),
                    contentColor = page.processingState.toContentColor(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (expanded) {
                            Modifier.weight(1f)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PagePreview(
                    page = page,
                    displaySize = PreviewDisplaySize.DETAIL,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (expanded) {
                                Modifier.fillMaxHeight()
                            } else {
                                Modifier
                            },
                        ),
                    minHeight = if (expanded) 140.dp else 100.dp,
                )
                ChromeIconButton(
                    icon = Icons.Filled.OpenInFull,
                    contentDescription = stringResource(R.string.document_detail_open_zoom_view),
                    onClick = onPreview,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ReviewActionDock(
    enabled: Boolean,
    onEdit: () -> Unit,
    onReplace: () -> Unit,
    onText: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReviewToolButton(
                icon = Icons.Outlined.Edit,
                label = stringResource(R.string.document_detail_edit),
                enabled = enabled,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
            ReviewToolButton(
                icon = Icons.Outlined.CameraAlt,
                label = stringResource(R.string.document_detail_retake),
                enabled = enabled,
                onClick = onReplace,
                modifier = Modifier.weight(1f),
            )
            ReviewToolButton(
                icon = ScanlyIcons.RecognizeText,
                label = stringResource(R.string.qr_payload_text),
                enabled = enabled,
                onClick = onText,
                modifier = Modifier.weight(1f),
            )
            ReviewToolButton(
                icon = Icons.Outlined.Share,
                label = stringResource(R.string.document_detail_share_2),
                enabled = enabled,
                onClick = onShare,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
            )
            ReviewToolButton(
                icon = Icons.Outlined.Delete,
                label = stringResource(R.string.library_card_presentation_delete),
                enabled = enabled,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun ReviewToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    val resolvedContainerColor = if (enabled) {
        containerColor
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val resolvedContentColor = if (enabled) {
        contentColor
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = resolvedContainerColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = label,
                tint = resolvedContentColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = resolvedContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PageOverviewTile(
    page: ScanPage,
    pageCount: Int,
    isDragging: Boolean,
    isDropTarget: Boolean,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    compact: Boolean = false,
    reorderEnabled: Boolean = false,
    onClick: () -> Unit,
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tileShape = MaterialTheme.shapes.large
    val paperShape = RoundedCornerShape(10.dp)
    val tileBorderWidth = if (isSelected || isDragging || isDropTarget) 1.5.dp else 1.dp
    val tileBorderColor = when {
        isDragging -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.42f else 0.34f)
        isDropTarget -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.72f else 0.64f)
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.72f else 0.64f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val indexLabel = formatDocumentPageIndexLabel(page.pageIndex, pageCount)
    // ID card pages say which side they are, so a front and back read as one card.
    val pageLabel = when (page.idCardSide.takeIf { page.scanMode == ScanMode.ID_CARD }) {
        IdCardSide.FRONT -> stringResource(R.string.document_page_label_id_front, indexLabel)
        IdCardSide.BACK -> stringResource(R.string.document_page_label_id_back, indexLabel)
        null -> indexLabel
    }
    val pageNumber = formatDocumentPageNumberLabel(page.pageIndex, pageCount)

    Surface(
        onClick = onClick,
        // No outer clip: it cut off the drag shadow. Surface(shape) already clips the ripple.
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(width = tileBorderWidth, color = tileBorderColor),
        shape = tileShape,
        shadowElevation = if (isDragging) 4.dp else 0.dp,
        tonalElevation = 0.dp,
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DocumentPagePaperPreview(
                    page = page,
                    pageNumber = pageNumber,
                    compact = true,
                    shape = paperShape,
                    modifier = Modifier.width(56.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = page.processingState.toShortLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DocumentPagePaperPreview(
                    page = page,
                    pageNumber = pageNumber,
                    compact = false,
                    shape = paperShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = pageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    // "Page 1 · Front" needs a second line in the workspace's narrow strip.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Dashed "next page" slot at the end of the pages grid: same geometry as a page tile, so it
 * reads as the place the new page will land. Opens the Scan / Import sheet.
 */
@Composable
private fun AddPageTile(
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Filmstrip tile: too small for words, so only the plus; the content description says the rest. */
    narrow: Boolean = false,
) {
    val tileShape = MaterialTheme.shapes.large
    val dashColor = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.7f else 0.35f)
    val accent = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    val dashed = Modifier.drawBehind {
        val stroke = 1.5.dp.toPx()
        drawRoundRect(
            color = dashColor,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(16.dp.toPx()),
            style = Stroke(
                width = stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
            ),
        )
    }
    val addBadge: @Composable (Dp) -> Unit = { size ->
        Box(
            modifier = Modifier
                .size(size)
                .background(accent.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = accent, modifier = Modifier.size(size * 0.55f))
        }
    }
    Box(
        modifier = modifier
            .clip(tileShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = stringResource(R.string.document_detail_add_page), onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = appString(R.string.document_detail_add_page_scan_or_import) }
            .then(dashed),
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.width(56.dp).aspectRatio(documentPageTileAspectRatio()),
                    contentAlignment = Alignment.Center,
                ) { addBadge(32.dp) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.document_detail_add_page), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = accent)
                    Text(
                        stringResource(R.string.document_detail_scan_or_import),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            // Mirrors PageOverviewTile's 8dp padding, paper area and centered label.
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().aspectRatio(documentPageTileAspectRatio()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    addBadge(if (narrow) 40.dp else 48.dp)
                    if (!narrow) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            stringResource(R.string.document_detail_scan_or_import),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (!narrow) {
                    Text(
                        text = stringResource(R.string.document_detail_add_page),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentPagePaperPreview(
    page: ScanPage,
    pageNumber: String,
    compact: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.aspectRatio(documentPageTileAspectRatio()),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val displaySize = if (compact) PreviewDisplaySize.COMPACT else PreviewDisplaySize.CARD
            CachedThumbnail(
                thumbnailPath = page.previewImagePath(displaySize),
                title = stringResource(R.string.trash_use_cases_page, page.pageIndex + 1),
                displaySize = displaySize,
                contentRevision = page.updatedAtMillis,
                modifier = Modifier.fillMaxSize(),
                shape = shape,
                contentScale = ContentScale.Fit,
                placeholderIcon = null,
                containerColor = Color.White,
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (compact) 4.dp else 6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = MaterialTheme.shapes.small,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
            ) {
                Text(
                    text = pageNumber,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

internal fun resolvePageReorderTargetIndex(
    pageIds: List<String>,
    pageBounds: Map<String, Rect>,
    draggedPageId: String,
    dragCenter: Offset,
    visibleBounds: Rect?,
    horizontal: Boolean = false,
    reversed: Boolean = false,
): Int? {
    if (draggedPageId !in pageIds || pageIds.size < 2) {
        return null
    }

    val remainingPageIds = pageIds.filter { pageId -> pageId != draggedPageId }

    // Keep each candidate's index within the *full* remaining list so the result
    // stays correct even when auto-scroll has pushed some pages off-screen and
    // they were filtered out below. The repository inserts at this same index in
    // the post-removal list, so the two coordinate spaces must match exactly.
    val visibleTargets = remainingPageIds.mapIndexedNotNull { remainingIndex, pageId ->
        val bounds = pageBounds[pageId] ?: return@mapIndexedNotNull null
        if (visibleBounds != null && !bounds.intersects(visibleBounds)) {
            return@mapIndexedNotNull null
        }
        remainingIndex to bounds
    }

    if (visibleTargets.isEmpty()) {
        if (visibleBounds != null) {
            val before = when {
                !horizontal -> dragCenter.y < visibleBounds.center.y
                reversed -> dragCenter.x > visibleBounds.center.x
                else -> dragCenter.x < visibleBounds.center.x
            }
            return if (before) 0 else remainingPageIds.size
        }
        return null
    }

    // Insert before the first visible page whose center is past the drag point.
    // If the drag point is below every visible page, append right after the last
    // visible one (any pages below it are further down and keep higher indices).
    val match = visibleTargets.firstOrNull { (_, bounds) ->
        dragCenter.isBeforePageCenter(bounds, horizontal, reversed)
    }
    val targetInRemaining = match?.first ?: (visibleTargets.last().first + 1)

    return targetInRemaining.coerceIn(0, remainingPageIds.size)
}

private fun resolvePageReorderTargetPageId(
    pageIds: List<String>,
    draggedPageId: String,
    targetIndex: Int?,
): String? {
    if (targetIndex == null) {
        return null
    }
    val remainingPageIds = pageIds.filter { pageId -> pageId != draggedPageId }
    return remainingPageIds.getOrNull(targetIndex) ?: remainingPageIds.lastOrNull()
}

private fun Offset.isBeforePageCenter(bounds: Rect, horizontal: Boolean, reversed: Boolean): Boolean {
    val center = bounds.center
    // A filmstrip is one row: only the position along it matters.
    if (horizontal) return if (reversed) x > center.x else x < center.x
    if (y < center.y) {
        return true
    }
    if (y > center.y) {
        return false
    }
    return x < center.x
}

private fun Rect.edgeScrollDelta(
    pointer: Float,
    thresholdPx: Float,
    maxScrollDeltaPx: Float,
    horizontal: Boolean = false,
    reversed: Boolean = false,
): Float {
    val direction = if (reversed) -1f else 1f
    val start = if (horizontal) left else top
    val end = if (horizontal) right else bottom
    val topRatio = ((start + thresholdPx - pointer) / thresholdPx).coerceIn(0f, 1f)
    if (topRatio > 0f) {
        return -maxScrollDeltaPx * topRatio * direction
    }

    val bottomRatio = ((pointer - (end - thresholdPx)) / thresholdPx).coerceIn(0f, 1f)
    if (bottomRatio > 0f) {
        return maxScrollDeltaPx * bottomRatio * direction
    }

    return 0f
}

private fun Rect.intersects(other: Rect): Boolean =
    left < other.right &&
        right > other.left &&
        top < other.bottom &&
        bottom > other.top

private fun Long.toReadableDateTime(): String = DateFormat.getDateTimeInstance(
    DateFormat.MEDIUM,
    DateFormat.SHORT,
).format(Date(this))

private fun Long.toShortDate(): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(this))

private fun PageProcessingState.toDisplayLabel(): String = when (this) {
    PageProcessingState.CAPTURED -> appString(R.string.document_detail_captured)
    PageProcessingState.PROCESSED -> appString(R.string.document_detail_ready)
    PageProcessingState.NEEDS_REVIEW -> appString(R.string.document_detail_review)
}

private fun PageProcessingState.toShortLabel(): String = when (this) {
    PageProcessingState.CAPTURED -> appString(R.string.document_detail_new)
    PageProcessingState.PROCESSED -> appString(R.string.document_detail_ready)
    PageProcessingState.NEEDS_REVIEW -> appString(R.string.document_detail_review)
}

@Composable
private fun PageProcessingState.toContainerColor() = when (this) {
    PageProcessingState.CAPTURED -> MaterialTheme.colorScheme.secondaryContainer
    PageProcessingState.PROCESSED -> MaterialTheme.colorScheme.primaryContainer
    PageProcessingState.NEEDS_REVIEW -> MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
private fun PageProcessingState.toContentColor() = when (this) {
    PageProcessingState.CAPTURED -> MaterialTheme.colorScheme.onSecondaryContainer
    PageProcessingState.PROCESSED -> MaterialTheme.colorScheme.onPrimaryContainer
    PageProcessingState.NEEDS_REVIEW -> MaterialTheme.colorScheme.onTertiaryContainer
}

private fun sharePreparedFiles(
    context: Context,
    artifact: ShareArtifact,
) {
    val uris = artifact.filePaths.map(context::exportUriFor)
    val shareIntent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = artifact.mimeType
            putExtra(Intent.EXTRA_STREAM, uris.first())
            putExtra(Intent.EXTRA_TITLE, artifact.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = artifact.mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            putExtra(Intent.EXTRA_TITLE, artifact.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    context.startActivity(Intent.createChooser(shareIntent, appString(R.string.document_detail_share, artifact.title)))
}

private fun Context.exportUriFor(path: String): Uri = FileProvider.getUriForFile(
    this,
    "$packageName.fileprovider",
    File(path),
)

/**
 * Toolbar over the two-pane page preview: page label on the start side, the primary Edit action
 * as a labelled button and the rest as icon buttons. Labels drop away when the pane is narrow.
 */
@Composable
private fun PagePreviewToolbar(
    title: String,
    enabled: Boolean,
    zoomActive: Boolean,
    onResetZoom: () -> Unit,
    onEdit: () -> Unit,
    onRetake: () -> Unit,
    onText: () -> Unit,
    onSign: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val roomy = maxWidth >= 560.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (zoomActive) {
                PagePreviewToolButton(Icons.Filled.FitScreen, stringResource(R.string.zoomable_image_reset_zoom), true, onResetZoom)
            }
            if (roomy) {
                androidx.compose.material3.FilledTonalButton(
                    onClick = onEdit,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.document_detail_edit))
                }
                Spacer(Modifier.width(4.dp))
            } else {
                PagePreviewToolButton(Icons.Outlined.Edit, stringResource(R.string.document_detail_edit_page), enabled, onEdit)
            }
            PagePreviewToolButton(Icons.Outlined.CameraAlt, stringResource(R.string.document_detail_retake_page), enabled, onRetake)
            PagePreviewToolButton(
                ScanlyIcons.RecognizeText, stringResource(R.string.document_detail_extract_text), enabled, onText,
            )
            PagePreviewToolButton(Icons.Outlined.Draw, stringResource(R.string.document_detail_sign_document), enabled, onSign)
            PagePreviewToolButton(Icons.Outlined.Share, stringResource(R.string.document_detail_share_page), enabled, onShare)
            PagePreviewToolButton(
                icon = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.document_detail_delete_page),
                enabled = enabled,
                onClick = onDelete,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun PagePreviewToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
        )
    }
}
