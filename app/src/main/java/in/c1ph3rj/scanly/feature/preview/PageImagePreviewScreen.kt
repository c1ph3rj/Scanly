package `in`.c1ph3rj.scanly.feature.preview

import `in`.c1ph3rj.scanly.feature.document.ExportProgressOverlay
import `in`.c1ph3rj.scanly.feature.components.SharePageSheet
import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.ChromeIconButton
import `in`.c1ph3rj.scanly.core.ui.MetricChip
import `in`.c1ph3rj.scanly.core.ui.ZoomableImageState
import `in`.c1ph3rj.scanly.core.ui.ZoomableImageViewer
import `in`.c1ph3rj.scanly.core.ui.rememberZoomReset
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.domain.model.ShareArtifact
import `in`.c1ph3rj.scanly.feature.components.ScanlyConfirmDialog
import `in`.c1ph3rj.scanly.feature.library.TrashCopy
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource

@Composable
fun PageImagePreviewRoute(
    onNavigateUp: () -> Unit,
    onEditPage: (String) -> Unit,
    onRetakePage: (documentId: String, pageId: String) -> Unit,
    onSignPage: (documentId: String, pageIndex: Int) -> Unit = { _, _ -> },
    viewModel: PageImagePreviewViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Deleting the last page both emits PageDeleted and flips missingPage; leave only once.
    var hasLeft by remember { mutableStateOf(false) }
    val leaveScreen: () -> Unit = {
        if (!hasLeft) {
            hasLeft = true
            onNavigateUp()
        }
    }

    // A page that is genuinely gone (not merely still loading) is a dead end, so go back.
    LaunchedEffect(uiState.isLoading, uiState.missingPage) {
        if (!uiState.isLoading && uiState.missingPage) leaveScreen()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is PageImagePreviewEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is PageImagePreviewEvent.ShareFiles -> sharePreparedFiles(context, event.artifact)
                is PageImagePreviewEvent.PageDeleted -> {
                    if (event.wasLastPage) leaveScreen()
                }
            }
        }
    }

    PageImagePreviewScreen(
        uiState = uiState,
        onNavigateUp = onNavigateUp,
        onEditPage = onEditPage,
        onRetakePage = onRetakePage,
        onSignPage = onSignPage,
        onSharePage = viewModel::sharePage,
        onShareDocument = viewModel::shareDocument,
        onCancelShare = viewModel::cancelShare,
        onDeletePage = viewModel::deletePage,
        onSelectPage = viewModel::selectPage,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageImagePreviewScreen(
    uiState: PageImagePreviewUiState,
    onNavigateUp: () -> Unit,
    onEditPage: (String) -> Unit,
    onRetakePage: (documentId: String, pageId: String) -> Unit,
    onSignPage: (documentId: String, pageIndex: Int) -> Unit,
    onSharePage: (String) -> Unit,
    onShareDocument: () -> Unit,
    onCancelShare: () -> Unit,
    onDeletePage: (String) -> Unit,
    onSelectPage: (String) -> Unit,
) {
    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
            )
        }
        return
    }

    val page = uiState.page
    if (uiState.missingPage || page == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.page_crop_page_not_found),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge,
            )
        }
        return
    }

    val pages = uiState.pages
    val initialPage = remember(pages, uiState.selectedPageId) {
        pages.indexOfFirst { it.id == uiState.selectedPageId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pages.size },
    )
    // Only retain controllers for composed pages, including the pager's neighbours.
    val zoomStates = remember { mutableStateMapOf<String, ZoomableImageState>() }
    val visiblePage = pages.getOrNull(pagerState.settledPage) ?: page
    val visibleZoomState = zoomStates[visiblePage.id]
    var chromeVisible by rememberSaveable { mutableStateOf(true) }
    var shareSheetVisible by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ScanPage?>(null) }
    val window = rememberWindowSizeInfo()

    LaunchedEffect(pagerState, pages) {
        snapshotFlow { pagerState.settledPage }
            .map(pages::getOrNull)
            .distinctUntilChanged()
            .collectLatest { selectedPage ->
                // A page left zoomed (by swiping past its edge) is back to fit on return.
                zoomStates.forEach { (id, state) -> if (id != selectedPage?.id) state.reset() }
                selectedPage?.let { onSelectPage(it.id) }
            }
    }

    LaunchedEffect(uiState.selectedPageId, pages) {
        val selectedIndex = pages.indexOfFirst { it.id == uiState.selectedPageId }
        if (selectedIndex >= 0 && selectedIndex != pagerState.currentPage) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Short landscape windows: dock the actions on the side, where the pillarboxed page
            // leaves room, instead of covering the bottom quarter of the page.
            val sideDock = window.isLandscape && window.isHeightConstrained
            // While the controls show, fit the page between them so the top bar and the dock never
            // sit on the page's text (on foldables and tablets it filled the whole height). Tapping
            // the page hides them and gives it the full screen again.
            var topChromeHeight by remember { mutableIntStateOf(0) }
            var dockHeight by remember { mutableIntStateOf(0) }
            var dockWidth by remember { mutableIntStateOf(0) }
            val top = animateIntAsState(if (chromeVisible && !sideDock) topChromeHeight else 0, label = "preview_inset_top")
            val bottom = animateIntAsState(if (chromeVisible && !sideDock) dockHeight else 0, label = "preview_inset_bottom")
            val end = animateIntAsState(if (chromeVisible && sideDock) dockWidth else 0, label = "preview_inset_end")
            HorizontalPager(
                state = pagerState,
                // Read the animated insets during measurement. The toolbar, actions and pager
                // content do not need to recompose for every pixel of the animation.
                modifier = Modifier.fillMaxSize().layout { measurable, constraints ->
                    val y = top.value.coerceIn(0, constraints.maxHeight)
                    val vertical = y + bottom.value.coerceIn(0, constraints.maxHeight - y)
                    val horizontal = end.value.coerceIn(0, constraints.maxWidth)
                    val child = measurable.measure(constraints.offset(-horizontal, -vertical))
                    layout(child.width + horizontal, child.height + vertical) {
                        child.placeRelative(0, y)
                    }
                },
                key = { index -> pages[index].id },
            ) { pageIndex ->
                val previewPage = pages[pageIndex]
                val zoom = remember(previewPage.id) { ZoomableImageState() }
                DisposableEffect(previewPage.id) {
                    zoomStates[previewPage.id] = zoom
                    onDispose { zoomStates.remove(previewPage.id) }
                }
                ZoomableImageViewer(
                    contentRevision = previewPage.updatedAtMillis,
                    imagePath = previewPage.processedImagePath
                        ?: previewPage.rawImagePath
                        ?: previewPage.thumbnailPath,
                    title = "",
                    state = zoom,
                    allowParentHorizontalGestures = true,
                    showTopBar = false,
                    showZoomBadge = false,
                    onSingleTap = { chromeVisible = !chromeVisible },
                )
            }

            AnimatedVisibility(
                visible = chromeVisible,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn() + slideInVertically { -it / 3 },
                exit = fadeOut() + slideOutVertically { -it / 3 },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { topChromeHeight = it.height }
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChromeIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.zoomable_image_back),
                            onClick = onNavigateUp,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        MetricChip(
                            label = stringResource(R.string.document_detail_page_of, visiblePage.pageIndex + 1, pages.size),
                            containerColor = Color.Black.copy(alpha = 0.42f),
                            contentColor = Color.White,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        )
                    }

                    if (visibleZoomState?.isZoomActive == true) {
                        PreviewActionButton(
                            icon = Icons.Filled.FitScreen,
                            contentDescription = stringResource(R.string.zoomable_image_reset_zoom),
                            onClick = rememberZoomReset(visibleZoomState),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                modifier = Modifier
                    .align(if (sideDock) Alignment.CenterEnd else Alignment.BottomCenter)
                    .onSizeChanged {
                        dockHeight = it.height
                        dockWidth = it.width
                    },
                enter = fadeIn() + if (sideDock) slideInHorizontally { it / 3 } else slideInVertically { it / 3 },
                exit = fadeOut() + if (sideDock) slideOutHorizontally { it / 3 } else slideOutVertically { it / 3 },
            ) {
                PreviewBottomActionBar(
                    enabled = !uiState.isDeleting,
                    vertical = sideDock,
                    // With one page, the page and the document are the same: nothing to ask.
                    onShare = { if (pages.size > 1) shareSheetVisible = true else onSharePage(visiblePage.id) },
                    onEdit = { onEditPage(visiblePage.id) },
                    onSign = { onSignPage(visiblePage.documentId, visiblePage.pageIndex) },
                    onRetake = { onRetakePage(visiblePage.documentId, visiblePage.id) },
                    onDelete = { deleteTarget = visiblePage },
                )
            }
        }
    }

    if (shareSheetVisible) {
        SharePageSheet(
            pageNumber = visiblePage.pageIndex + 1,
            pageCount = pages.size,
            onDismiss = { shareSheetVisible = false },
            onSharePage = {
                shareSheetVisible = false
                onSharePage(visiblePage.id)
            },
            onShareDocument = {
                shareSheetVisible = false
                onShareDocument()
            },
        )
    }

    uiState.shareMessage?.let { message ->
        // Back stops the part that can be stopped and otherwise waits, as in the document screen.
        BackHandler(onBack = onCancelShare)
        ExportProgressOverlay(message = message, onCancel = onCancelShare.takeIf { uiState.canCancelShare })
    }

    deleteTarget?.let { target ->
        ScanlyConfirmDialog(
            title = stringResource(R.string.page_image_preview_delete_page),
            text = TrashCopy.page(target.pageIndex + 1),
            confirmLabel = stringResource(R.string.library_card_presentation_delete),
            confirmDestructive = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                onDeletePage(target.id)
            },
            confirmEnabled = !uiState.isDeleting,
            dismissEnabled = !uiState.isDeleting,
        )
    }
}

@Composable
private fun PreviewBottomActionBar(
    enabled: Boolean,
    vertical: Boolean = false,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onSign: () -> Unit,
    onRetake: () -> Unit,
    onDelete: () -> Unit,
) {
    val actions: List<PreviewDockAction> = listOf(
        PreviewDockAction(Icons.Outlined.Share, stringResource(R.string.document_detail_share_2), onShare),
        PreviewDockAction(Icons.Outlined.Edit, stringResource(R.string.document_detail_edit), onEdit),
        PreviewDockAction(Icons.Outlined.Draw, stringResource(R.string.page_image_preview_sign), onSign),
        PreviewDockAction(Icons.Outlined.CameraAlt, stringResource(R.string.document_detail_retake), onRetake),
        PreviewDockAction(Icons.Outlined.Delete, stringResource(R.string.library_card_presentation_delete), onDelete, destructive = true),
    )
    // A floating dock: phone-wide on phones, a compact centred bar on tablets rather than five
    // actions spread across the whole screen; a vertical dock on short landscape windows.
    Surface(
        modifier = if (vertical) {
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        } else {
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        },
        color = Color.Black.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        if (vertical) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                actions.forEach { action ->
                    PreviewBottomAction(
                        icon = action.icon,
                        label = action.label,
                        enabled = enabled,
                        onClick = action.onClick,
                        modifier = Modifier.width(72.dp),
                        contentColor = if (action.destructive) MaterialTheme.colorScheme.error else Color.White,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                actions.forEach { action ->
                    PreviewBottomAction(
                        icon = action.icon,
                        label = action.label,
                        enabled = enabled,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f),
                        contentColor = if (action.destructive) MaterialTheme.colorScheme.error else Color.White,
                    )
                }
            }
        }
    }
}

private class PreviewDockAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
)

@Composable
private fun PreviewBottomAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
) {
    val resolvedColor = if (enabled) {
        contentColor
    } else {
        contentColor.copy(alpha = 0.42f)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = Color.Transparent,
        contentColor = resolvedColor,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = resolvedColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = resolvedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PreviewActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        color = Color.Black.copy(alpha = 0.42f),
        contentColor = Color.White,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
            )
        }
    }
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
