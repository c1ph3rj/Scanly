package `in`.c1ph3rj.scanly.feature.editor

import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Tune
import `in`.c1ph3rj.scanly.feature.library.TrashCopy
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ui.ChromeIconButton
import `in`.c1ph3rj.scanly.core.ui.MetricChip
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.feature.components.ScanlyConfirmDialog
import kotlinx.coroutines.flow.collectLatest
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource

@Composable
fun PageEditorRoute(
    onNavigateUp: () -> Unit,
    onOpenCrop: (pageId: String) -> Unit,
    onRetakePage: (documentId: String, pageId: String) -> Unit,
    onOpenSign: ((documentId: String, pageIndex: Int) -> Unit)? = null,
    viewModel: PageEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is PageEditorEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                PageEditorEvent.Saved -> onNavigateUp()
                PageEditorEvent.PageDeleted -> onNavigateUp()
            }
        }
    }

    PageEditorScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateUp = onNavigateUp,
        onOpenCrop = {
            uiState.page?.let { page ->
                onOpenCrop(page.id)
            }
        },
        onSelectFilter = viewModel::selectFilter,
        onApplyFilterToAllPagesChange = viewModel::setApplyFilterToAllPages,
        onAiToolsChange = viewModel::setAiTools,
        onApplyAiToAllPagesChange = viewModel::setApplyAiToAllPages,
        onFilterAdjustmentsChange = viewModel::updateFilterAdjustments,
        onResetFilterAdjustments = viewModel::resetFilterAdjustments,
        onSave = viewModel::saveEdits,
        onRetakePage = {
            uiState.page?.let { page ->
                onRetakePage(page.documentId, page.id)
            }
        },
        onDeletePage = viewModel::deletePage,
        onOpenSign = onOpenSign?.let { open ->
            {
                uiState.page?.let { page -> open(page.documentId, page.pageIndex) }
                Unit
            }
        },
    )
}

@Composable
fun PageEditorScreen(
    uiState: PageEditorUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onOpenCrop: () -> Unit,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    onAiToolsChange: (AiPageTools) -> Unit,
    onApplyAiToAllPagesChange: (Boolean) -> Unit,
    onFilterAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    onResetFilterAdjustments: () -> Unit,
    onSave: () -> Unit,
    onRetakePage: () -> Unit,
    onDeletePage: () -> Unit,
    onOpenSign: (() -> Unit)? = null,
) {
    var aiToolsVisible by remember { mutableStateOf(false) }
    var filtersVisible by remember { mutableStateOf(false) }
    var tabletTool by rememberSaveable { mutableStateOf(TabletEditorTool.Filters) }
    var customizeVisible by remember { mutableStateOf(false) }
    var deleteDialogVisible by remember { mutableStateOf(false) }
    var discardDialogVisible by rememberSaveable { mutableStateOf(false) }
    // Leaving with unsaved filter/adjustment edits asks first; otherwise navigate straight away.
    val requestNavigateUp: () -> Unit = {
        if (uiState.hasUnsavedChanges) discardDialogVisible = true else onNavigateUp()
    }
    BackHandler(
        enabled = uiState.isSaving || aiToolsVisible || filtersVisible || customizeVisible || uiState.hasUnsavedChanges,
    ) {
        if (!uiState.isSaving) {
            if (aiToolsVisible) {
                // Opened from Filters, it goes back there.
                aiToolsVisible = false
            } else if (filtersVisible || customizeVisible) {
                filtersVisible = false
                customizeVisible = false
            } else {
                discardDialogVisible = true
            }
        }
    }
    val showBulkApplyLoader = uiState.isSaving && (uiState.applyFilterToAllPages || uiState.applyAiToAllPages)
    val statusLabel = when {
        showBulkApplyLoader -> stringResource(R.string.page_crop_processing)
        uiState.isSaving -> stringResource(R.string.page_crop_processing)
        else -> stringResource(R.string.page_editor_editor)
    }

    if (aiToolsVisible && uiState.page != null && uiState.cropQuad != null) {
        AiToolsScreen(
            page = uiState.page,
            cropQuad = uiState.cropQuad,
            rotationDegrees = uiState.rotationDegrees,
            selectedFilter = uiState.selectedFilter,
            filterAdjustments = uiState.filterAdjustments,
            applyToAllPages = uiState.applyAiToAllPages,
            isSaving = uiState.isSaving,
            onChange = onAiToolsChange,
            onApplyToAllPagesChange = onApplyAiToAllPagesChange,
            onDone = { aiToolsVisible = false },
            onNavigateUp = { aiToolsVisible = false },
        )
        return
    }

    if (filtersVisible && uiState.page != null && uiState.cropQuad != null) {
        FilterPickerScreen(
            page = uiState.page,
            cropQuad = uiState.cropQuad,
            rotationDegrees = uiState.rotationDegrees,
            selectedFilter = uiState.selectedFilter,
            filterAdjustments = uiState.filterAdjustments,
            applyFilterToAllPages = uiState.applyFilterToAllPages,
            isSaving = uiState.isSaving,
            onSelectFilter = onSelectFilter,
            onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
            onOpenAiTools = { aiToolsVisible = true },
            onDone = { filtersVisible = false },
            onNavigateUp = { filtersVisible = false },
        )
        return
    }

    if (customizeVisible && uiState.page != null && uiState.cropQuad != null) {
        FilterCustomizeScreen(
            page = uiState.page,
            cropQuad = uiState.cropQuad,
            rotationDegrees = uiState.rotationDegrees,
            selectedFilter = uiState.selectedFilter,
            filterAdjustments = uiState.filterAdjustments,
            onAdjustmentsChange = onFilterAdjustmentsChange,
            onReset = onResetFilterAdjustments,
            onDone = { customizeVisible = false },
            onNavigateUp = { customizeVisible = false },
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                EditorTopBar(
                    statusLabel = statusLabel,
                    onNavigateUp = requestNavigateUp,
                    onSave = onSave,
                    isSaving = uiState.isSaving,
                )
            },
        ) { innerPadding ->
            val windowSizeInfo = rememberWindowSizeInfo()
            val twoPane = rememberEditorTwoPaneSpec(windowSizeInfo)

            if (uiState.missingPage || uiState.page == null || uiState.cropQuad == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.page_crop_page_not_found),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            } else if (windowSizeInfo.isTablet) {
                TabletEditorBody(
                    page = uiState.page,
                    cropQuad = uiState.cropQuad,
                    rotationDegrees = uiState.rotationDegrees,
                    selectedFilter = uiState.selectedFilter,
                    filterAdjustments = uiState.filterAdjustments,
                    applyFilterToAllPages = uiState.applyFilterToAllPages,
                    isSaving = uiState.isSaving,
                    landscape = windowSizeInfo.isLandscape,
                    activeTool = tabletTool,
                    onActiveToolChange = { tabletTool = it },
                    onSelectFilter = onSelectFilter,
                    onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
                    applyAiToAllPages = uiState.applyAiToAllPages,
                    onAiToolsChange = onAiToolsChange,
                    onApplyAiToAllPagesChange = onApplyAiToAllPagesChange,
                    onFilterAdjustmentsChange = onFilterAdjustmentsChange,
                    onResetFilterAdjustments = onResetFilterAdjustments,
                    onOpenCrop = onOpenCrop,
                    onOpenSign = onOpenSign,
                    onRetake = onRetakePage,
                    onDelete = { deleteDialogVisible = true },
                    preview = { previewModifier, filterOnly ->
                        Surface(
                            modifier = previewModifier,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.extraLarge,
                        ) {
                            PageEditorPreview(
                                page = uiState.page,
                                cropQuad = uiState.cropQuad,
                                rotationDegrees = uiState.rotationDegrees,
                                selectedFilter = uiState.selectedFilter,
                                filterAdjustments = if (filterOnly) uiState.filterAdjustments.reset() else uiState.filterAdjustments,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    },
                    modifier = Modifier.padding(innerPadding).navigationBarsPadding(),
                )
            } else if (twoPane != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = twoPane.contentMaxWidth)
                            .padding(horizontal = twoPane.horizontalPadding)
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(twoPane.paneSpacing),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(twoPane.previewWeight)
                                .fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.extraLarge,
                        ) {
                            PageEditorPreview(
                                page = uiState.page,
                                cropQuad = uiState.cropQuad,
                                rotationDegrees = uiState.rotationDegrees,
                                selectedFilter = uiState.selectedFilter,
                                filterAdjustments = uiState.filterAdjustments,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        EditorToolPanel(
                            title = stringResource(R.string.page_editor_edit_tools),
                            subtitle = stringResource(R.string.page_editor_crop_filter_and_adjust_this),
                            modifier = Modifier
                                .weight(twoPane.controlsWeight)
                                .fillMaxHeight()
                                .widthIn(max = twoPane.controlsMaxWidth),
                        ) {
                            EditorSideBadge(text = stringResource(R.string.trash_use_cases_page, uiState.page.pageIndex + 1))
                            Spacer(modifier = Modifier.height(4.dp))
                            EditorRailAction(
                                icon = Icons.Filled.Crop,
                                label = stringResource(R.string.page_crop_crop),
                                subtitle = stringResource(R.string.page_editor_ai_detect_rotate_handles),
                                onClick = onOpenCrop,
                                enabled = !uiState.isSaving,
                            )
                            if (showsAiTools(uiState.filterAdjustments.ai)) {
                                val summary = uiState.filterAdjustments.ai.inUseOn(uiState.page, uiState.cropQuad).summary()
                                EditorRailAction(
                                    icon = Icons.Outlined.AutoAwesome,
                                    label = stringResource(R.string.ai_tools_title),
                                    subtitle = summary,
                                    onClick = { aiToolsVisible = true },
                                    enabled = !uiState.isSaving,
                                    emphasized = summary != null,
                                )
                            }
                            EditorRailAction(
                                icon = Icons.Outlined.PhotoFilter,
                                label = stringResource(R.string.filter_picker_filters),
                                subtitle = uiState.selectedFilter.toEditorLabel(),
                                onClick = { filtersVisible = true },
                                enabled = !uiState.isSaving,
                            )
                            EditorRailAction(
                                icon = Icons.Outlined.Tune,
                                label = if (uiState.filterAdjustments.isDefault) {
                                    stringResource(R.string.filter_customize_adjust)
                                } else {
                                    stringResource(R.string.filter_customize_adjusted)
                                },
                                subtitle = stringResource(R.string.page_editor_brightness_contrast_more),
                                onClick = { customizeVisible = true },
                                enabled = !uiState.isSaving,
                                emphasized = !uiState.filterAdjustments.isDefault,
                            )
                            EditorRailAction(
                                icon = Icons.Outlined.CameraAlt,
                                label = stringResource(R.string.document_detail_retake),
                                subtitle = stringResource(R.string.page_editor_capture_this_page_again),
                                onClick = onRetakePage,
                                enabled = !uiState.isSaving,
                            )
                            EditorRailAction(
                                icon = Icons.Outlined.Delete,
                                label = stringResource(R.string.document_detail_delete_page),
                                subtitle = stringResource(R.string.page_editor_remove_from_document),
                                onClick = { deleteDialogVisible = true },
                                enabled = !uiState.isSaving,
                                destructive = true,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding(),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.extraLarge,
                    ) {
                        PageEditorPreview(
                            page = uiState.page,
                            cropQuad = uiState.cropQuad,
                            rotationDegrees = uiState.rotationDegrees,
                            selectedFilter = uiState.selectedFilter,
                            filterAdjustments = uiState.filterAdjustments,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        EditorPageBadge(pageIndex = uiState.page.pageIndex)
                        EditorActionRow(
                            onOpenCrop = onOpenCrop,
                            onOpenAiTools = { aiToolsVisible = true }.takeIf { showsAiTools(uiState.filterAdjustments.ai) },
                            onOpenFilters = { filtersVisible = true },
                            onOpenCustomize = { customizeVisible = true },
                            onRetake = onRetakePage,
                            onDelete = { deleteDialogVisible = true },
                            enabled = !uiState.isSaving,
                            customizeActive = !uiState.filterAdjustments.isDefault,
                        )
                    }
                }
            }
        }

        if (showBulkApplyLoader) {
            BulkFilterApplyOverlay(appliesFilter = uiState.applyFilterToAllPages)
        }
    }

    if (discardDialogVisible) {
        ScanlyConfirmDialog(
            title = stringResource(R.string.page_crop_discard_changes),
            text = stringResource(R.string.page_editor_your_edits_to_this_page),
            confirmLabel = stringResource(R.string.page_crop_discard),
            dismissLabel = stringResource(R.string.page_crop_keep_editing),
            onDismiss = { discardDialogVisible = false },
            onConfirm = {
                discardDialogVisible = false
                onNavigateUp()
            },
            confirmDestructive = true,
        )
    }

    if (deleteDialogVisible && uiState.page != null) {
        ScanlyConfirmDialog(
            title = stringResource(R.string.document_detail_delete_page),
            text = TrashCopy.page(uiState.page.pageIndex + 1),
            confirmLabel = stringResource(R.string.library_card_presentation_delete),
            onDismiss = { deleteDialogVisible = false },
            onConfirm = {
                deleteDialogVisible = false
                onDeletePage()
            },
            confirmDestructive = true,
        )
    }
}

@Composable
private fun EditorTopBar(
    statusLabel: String,
    onNavigateUp: () -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ChromeIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.zoomable_image_back),
            onClick = onNavigateUp,
            enabled = !isSaving,
            containerColor = colorScheme.surfaceContainerHighest,
            contentColor = colorScheme.onSurface,
        )
        MetricChip(
            label = statusLabel,
            containerColor = colorScheme.surfaceContainerHighest,
            contentColor = colorScheme.onSurface,
        )
        ChromeIconButton(
            icon = Icons.Filled.Check,
            contentDescription = stringResource(R.string.camera_capture_chrome_done),
            onClick = onSave,
            enabled = !isSaving,
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
        )
    }
}

@Composable
private fun PageEditorPreview(
    page: ScanPage,
    cropQuad: DocumentCornerQuad,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    modifier: Modifier = Modifier,
) {
    val preview = rememberEditorPreview(
        rawImagePath = page.rawImagePath,
        fallbackImagePath = page.processedImagePath,
        rotationDegrees = rotationDegrees,
        selectedFilter = selectedFilter,
        cropQuad = cropQuad,
        filterAdjustments = filterAdjustments,
        scanMode = page.scanMode,
    )

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        EditorPreviewContent(preview, stringResource(R.string.page_editor_page_editor_preview))
    }
}

@Composable
private fun BulkFilterApplyOverlay(appliesFilter: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CircularProgressIndicator(
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceContainerHighest,
                )
                Text(
                    text = stringResource(R.string.page_editor_processing_image_data_for_all),
                    color = colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (appliesFilter) Text(
                    text = stringResource(R.string.page_editor_please_wait_while_scanly_adapts),
                    color = colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun EditorPageBadge(
    pageIndex: Int,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
        ) {
            Text(
                text = stringResource(R.string.trash_use_cases_page, pageIndex + 1),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun EditorActionRow(
    onOpenCrop: () -> Unit,
    /** Null leaves the button out. */
    onOpenAiTools: (() -> Unit)?,
    onOpenFilters: () -> Unit,
    onOpenCustomize: () -> Unit,
    onRetake: () -> Unit,
    onDelete: () -> Unit,
    enabled: Boolean,
    customizeActive: Boolean,
) {
    val actions: List<@Composable (Modifier) -> Unit> = listOfNotNull(
        { m -> EditorActionButton(label = stringResource(R.string.page_crop_crop), icon = Icons.Filled.Crop, onClick = onOpenCrop, enabled = enabled, modifier = m) },
        onOpenAiTools?.let { open ->
            { m -> EditorActionButton(label = stringResource(R.string.ai_tools_title), icon = Icons.Outlined.AutoAwesome, onClick = open, enabled = enabled, modifier = m) }
        },
        { m -> EditorActionButton(label = stringResource(R.string.filter_picker_filters), icon = Icons.Outlined.PhotoFilter, onClick = onOpenFilters, enabled = enabled, modifier = m) },
        { m ->
            EditorActionButton(
                label = if (customizeActive) stringResource(R.string.filter_customize_adjusted) else stringResource(R.string.filter_customize_adjust),
                icon = Icons.Outlined.Tune,
                onClick = onOpenCustomize,
                enabled = enabled,
                modifier = m,
            )
        },
        { m -> EditorActionButton(label = stringResource(R.string.document_detail_retake), icon = Icons.Outlined.CameraAlt, onClick = onRetake, enabled = enabled, modifier = m) },
        { m ->
            EditorActionButton(
                label = stringResource(R.string.library_card_presentation_delete),
                icon = Icons.Outlined.Delete,
                onClick = onDelete,
                enabled = enabled,
                contentColor = MaterialTheme.colorScheme.error,
                modifier = m,
            )
        },
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        val gap = 8.dp
        val fits = maxWidth >= EditorActionMinWidth * actions.size + gap * (actions.size - 1)
        if (fits) {
            // They share the width, so none is cut off at the edge (and tablets don't stretch them).
            Row(
                // One height for all, so a label that wraps doesn't leave its button taller than the rest.
                modifier = Modifier
                    .widthIn(max = EditorActionMaxWidth * actions.size + gap * (actions.size - 1))
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                actions.forEach { action -> action(Modifier.weight(1f).fillMaxHeight()) }
            }
        } else {
            // Full-size buttons that scroll, wide enough that the last visible one is cut off and shows it.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                actions.forEach { action -> action(Modifier.width(EditorActionScrollWidth).fillMaxHeight()) }
            }
        }
    }
}

private val EditorActionMinWidth = 64.dp
private val EditorActionScrollWidth = 76.dp
private val EditorActionMaxWidth = 112.dp

@Composable
private fun EditorActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val resolvedContentColor = contentColor ?: colorScheme.primary
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) resolvedContentColor else colorScheme.onSurface.copy(alpha = 0.28f),
            )
            EditorToolLabel(
                text = label,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.38f),
            )
        }
    }
}

/**
 * Label under an editor or crop tool icon. The tools share the screen width, so translations that
 * are longer than the English label shrink to fit, and wrap between words, before being cut off.
 */
@Composable
internal fun EditorToolLabel(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        // A single word never wraps: two lines would break it in the middle instead of shrinking it.
        maxLines = if (text.any(Char::isWhitespace)) 2 else 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 9.sp,
            maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
            stepSize = 0.5.sp,
        ),
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

private fun PageFilterPreset.toEditorLabel(): String = when (this) {
    PageFilterPreset.ORIGINAL -> appString(R.string.filter_none)
    PageFilterPreset.AUTO -> appString(R.string.filter_customize_auto)
    PageFilterPreset.MAGIC_COLOR -> appString(R.string.filter_customize_magic_color)
    PageFilterPreset.NATURAL_COLOR -> appString(R.string.filter_customize_natural)
    PageFilterPreset.VIVID_COLOR -> appString(R.string.filter_customize_vivid)
    PageFilterPreset.SCREEN -> appString(R.string.filter_customize_screen)
    PageFilterPreset.GRAYSCALE -> appString(R.string.filter_customize_grayscale)
    PageFilterPreset.BLACK_AND_WHITE -> "B&W"
    PageFilterPreset.WHITEBOARD -> appString(R.string.filter_customize_whiteboard)
    PageFilterPreset.FADED -> appString(R.string.filter_customize_faded_text)
}
