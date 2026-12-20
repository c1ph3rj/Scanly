package `in`.c1ph3rj.scanly.feature.tools

import `in`.c1ph3rj.scanly.navigation.LocalTabBarSpace
import `in`.c1ph3rj.scanly.core.ui.rowCount
import `in`.c1ph3rj.scanly.core.ui.visibleRow
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import `in`.c1ph3rj.scanly.core.ui.adaptiveColumnCount
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.core.ui.ScanlyTestTags
import `in`.c1ph3rj.scanly.core.ui.WindowWidthClass
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.TitleSuggestionOption
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.feature.components.ScanlyImportProgressOverlay
import kotlinx.coroutines.flow.collectLatest
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource

@Composable
fun ToolsRoute(
    onOpenDocument: (String) -> Unit,
    onOpenScanSession: (String) -> Unit,
    onOpenTool: (String) -> Unit,
    onOpenToolHelp: (ToolActionId) -> Unit = {},
) {
    val viewModel: ToolsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val titleSuggestionOptions by viewModel.titleSuggestionOptions.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val importImagesLauncher = rememberLauncherForActivityResult(
        contract = ImageImportSupport.pickImagesContract(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importImagesAsDocument(uris)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ToolsEvent.OpenDocument -> onOpenDocument(event.documentId)
                is ToolsEvent.OpenScanSession -> onOpenScanSession(event.documentId)
                is ToolsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    ToolsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onScan = viewModel::createDocumentForScan,
        onImport = {
            importImagesLauncher.launch(ImageImportSupport.createPickRequest())
        },
        onOpenTool = onOpenTool,
        onOpenToolHelp = onOpenToolHelp,
        onSuggestTitle = viewModel::suggestDocumentTitle,
        titleSuggestionOptions = titleSuggestionOptions,
    )
}

@Composable
fun ToolsScreen(
    uiState: ToolsUiState,
    snackbarHostState: SnackbarHostState,
    onScan: (String, ScanMode) -> Unit,
    onImport: () -> Unit,
    onOpenTool: (String) -> Unit,
    onSuggestTitle: suspend (TitleSuggestionOption) -> String,
    titleSuggestionOptions: List<TitleSuggestionOption> = emptyList(),
    /** Holding a tile opens Help & FAQ at that tool, also while the tile is disabled. */
    onOpenToolHelp: (ToolActionId) -> Unit = {},
) {
    // The mode of the scan whose title dialog is open; null when closed. Survives rotation.
    var pendingScanMode by rememberSaveable { mutableStateOf<ScanMode?>(null) }
    val windowSizeInfo = rememberWindowSizeInfo()
    val isCompactWidth = windowSizeInfo.widthClass == WindowWidthClass.Compact
    // Illustrated cards (picture over title and caption) wherever there is room; short windows
    // keep the compact row tiles so everything stays above the fold.
    val richCards = !windowSizeInfo.isHeightConstrained
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val scrollState = rememberScrollState()
    val gridCellWidth = if (richCards) 150.dp * fontScale else 100.dp + 64.dp * fontScale
    val onTool: (ToolItem) -> Unit = { tool ->
        onHubTool(tool, onScan = { mode -> pendingScanMode = mode }, onImport = onImport, onOpenTool = onOpenTool)
    }
    val onToolHelp: (ToolItem) -> Unit = { tool -> onOpenToolHelp(tool.id) }
    val pdfEnabled: (ToolItem) -> Boolean = { tool -> tool.id != ToolActionId.Import || !uiState.isImporting }

    BackHandler(enabled = uiState.isImporting) { /* block back while processing */ }

    val tabBarSpace = LocalTabBarSpace.current
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(ScanlyTestTags.TOOLS_SCREEN),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = tabBarSpace)) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            val horizontalPadding = windowSizeInfo.horizontalPadding
            val wideWidth = if (isCompactWidth) maxWidth else minOf(maxWidth, windowSizeInfo.wideContentMaxWidth)
            val rowWidth = wideWidth - horizontalPadding * 2
            val startPaneWidth = (rowWidth * 0.32f).coerceIn(240.dp, 380.dp)
            val gridWidth = rowWidth - startPaneWidth - ToolsPaneSpacing
            if (windowSizeInfo.useTwoPaneLayout && gridWidth >= gridCellWidth * 2) {
                // Wide: Scan and Utilities on the start side, the PDF toolkit grid beside them.
                val pdfColumns = adaptiveColumnCount(
                    availableWidth = gridWidth,
                    minCellWidth = gridCellWidth,
                    minColumns = 2,
                    maxColumns = 3,
                )
                Column(
                    modifier = Modifier
                        .width(wideWidth)
                        .fillMaxHeight()
                        .verticalScroll(scrollState)
                        .padding(horizontal = horizontalPadding)
                        .padding(bottom = 24.dp + tabBarSpace),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    ToolsHeader()
                    Row(horizontalArrangement = Arrangement.spacedBy(ToolsPaneSpacing)) {
                        Column(
                            modifier = Modifier.width(startPaneWidth),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            ToolsSection(label = stringResource(R.string.home_scan)) {
                                ToolsScanHero(
                                    tool = scanTools.first(),
                                    // A narrow start pane (phone landscape) can't fit art, title and arrow
                                    // in one row: "Scan a docu…". Stack them there too.
                                    tall = richCards || startPaneWidth < ToolsHeroRowMinWidth,
                                    onClick = { onTool(scanTools.first()) },
                                    onLongClick = { onToolHelp(scanTools.first()) },
                                )
                                ToolsTileGrid(
                                    tools = scanModeTools,
                                    columns = 1,
                                    enabled = { true },
                                    onClick = onTool,
                                    onLongClick = onToolHelp,
                                )
                            }
                            ToolsSection(label = stringResource(R.string.tools_utilities)) {
                                ToolsTileGrid(tools = utilityTools, columns = 1, enabled = { true }, onClick = onTool, onLongClick = onToolHelp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            ToolsSection(label = "PDF") {
                                ToolsTileGrid(
                                    tools = pdfTools,
                                    columns = pdfColumns,
                                    enabled = pdfEnabled,
                                    onClick = onTool,
                                    onLongClick = onToolHelp,
                                    rich = richCards,
                                )
                            }
                        }
                    }
                }
            } else {
                // Phones: two columns of row tiles. Tablet and foldable portrait: three columns of
                // taller cards under a prominent Scan card, filling the column.
                val contentWidth = if (isCompactWidth) maxWidth else minOf(maxWidth, windowSizeInfo.contentMaxWidth)
                val availableWidth = contentWidth - horizontalPadding * 2
                val gridColumns = adaptiveColumnCount(
                    availableWidth = availableWidth,
                    minCellWidth = gridCellWidth,
                    maxColumns = if (isCompactWidth) 2 else 3,
                )
                val scanModeColumns = adaptiveColumnCount(
                    availableWidth = availableWidth,
                    minCellWidth = if (richCards) 144.dp * fontScale else gridCellWidth,
                    maxColumns = 2,
                )
                LazyColumn(
                    modifier = Modifier.width(contentWidth).fillMaxHeight(),
                    contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, bottom = 24.dp + tabBarSpace),
                ) {
                    item(key = "header") { ToolsHeader() }
                    item(key = "scan") {
                        Spacer(Modifier.height(20.dp))
                        ToolsSection(label = stringResource(R.string.home_scan)) {
                            if (!richCards) {
                                ToolsTileGrid(tools = scanTools, columns = 1, enabled = { true }, onClick = onTool, onLongClick = onToolHelp)
                            } else {
                                ToolsScanHero(
                                    tool = scanTools.first(),
                                    tall = false,
                                    onClick = { onTool(scanTools.first()) },
                                    onLongClick = { onToolHelp(scanTools.first()) },
                                )
                            }
                            ToolsTileGrid(
                                tools = scanModeTools,
                                columns = scanModeColumns,
                                enabled = { true },
                                onClick = onTool,
                                onLongClick = onToolHelp,
                                rich = richCards && scanModeColumns == 2,
                            )
                        }
                    }
                    // Keep off-screen illustrations and text out of the tab's first frame.
                    fun LazyListScope.tileRows(
                        section: String,
                        tools: List<ToolItem>,
                        enabled: (ToolItem) -> Boolean,
                    ) {
                        items(
                            count = rowCount(tools.size, gridColumns),
                            key = { index -> "${section}_$index" },
                            contentType = { "tool_row" },
                        ) { index ->
                            Spacer(Modifier.height(if (index == 0 || !richCards) 10.dp else 12.dp))
                            ToolsTileGrid(
                                tools = tools.visibleRow(index, gridColumns),
                                columns = gridColumns,
                                enabled = enabled,
                                onClick = onTool,
                                onLongClick = onToolHelp,
                                rich = richCards,
                            )
                        }
                    }
                    item(key = "pdf", contentType = "heading") {
                        Spacer(Modifier.height(20.dp))
                        ToolSectionLabel(text = "PDF", modifier = Modifier.semantics { heading() })
                    }
                    tileRows("pdf", pdfTools, pdfEnabled)
                    item(key = "utilities", contentType = "heading") {
                        Spacer(Modifier.height(20.dp))
                        ToolSectionLabel(text = stringResource(R.string.tools_utilities), modifier = Modifier.semantics { heading() })
                    }
                    tileRows("utilities", utilityTools) { true }
                }
            }

            if (uiState.isImporting) {
                ScanlyImportProgressOverlay(
                    current = uiState.importCurrent,
                    total = uiState.importTotal,
                    stageLabel = uiState.importStageLabel.ifBlank { stringResource(R.string.document_detail_working_on_your_photos) },
                )
            }
        }
    }

    val dialogScanMode = pendingScanMode
    if (dialogScanMode != null && !uiState.isImporting) {
        ScanTitleDialog(
            scanMode = dialogScanMode,
            onDismiss = { pendingScanMode = null },
            onConfirm = { value ->
                pendingScanMode = null
                onScan(value, dialogScanMode)
            },
            onSuggestTitle = onSuggestTitle,
            suggestionOptions = titleSuggestionOptions,
        )
    }
}

/** Routes a tapped tool, here or on Home: Scan opens the title dialog, Import the gallery, others a route. */
internal fun onHubTool(
    tool: ToolItem,
    onScan: (ScanMode) -> Unit,
    onImport: () -> Unit,
    onOpenTool: (String) -> Unit,
) {
    when (tool.id) {
        ToolActionId.Scan -> onScan(ScanMode.DOCUMENT)
        ToolActionId.ScanIdCard -> onScan(ScanMode.ID_CARD)
        ToolActionId.ScanBook -> onScan(ScanMode.BOOK)
        ToolActionId.Import -> onImport()
        else -> tool.route?.let(onOpenTool)
    }
}

@Composable
private fun ToolsHeader() {
    val compact = rememberWindowSizeInfo().isHeightConstrained
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = if (compact) 8.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_hub_sub_screens_tools),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.6).sp,
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.tools_everything_runs_offline_on_this),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Short windows keep the space for the tiles.
        if (!compact) {
            Text(
                text = stringResource(R.string.help_hold_hint),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ToolsSection(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToolSectionLabel(
            text = label,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** Lays [tools] out in rows of [columns] equal-width tiles; a short last row keeps its widths. */
@Composable
private fun ToolsTileGrid(
    tools: List<ToolItem>,
    columns: Int,
    enabled: (ToolItem) -> Boolean,
    onClick: (ToolItem) -> Unit,
    onLongClick: (ToolItem) -> Unit,
    /** Stacked art, title and caption cards instead of compact row tiles. */
    rich: Boolean = false,
) {
    val gap = if (rich) 12.dp else 10.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        tools.chunked(columns.coerceAtLeast(1)).forEach { rowTools ->
            Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                rowTools.forEach { tool ->
                    if (rich) {
                        ToolsFeatureCard(
                            tool = tool,
                            enabled = enabled(tool),
                            onClick = { onClick(tool) },
                            onLongClick = { onLongClick(tool) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        ToolsHubTile(
                            tool = tool,
                            enabled = enabled(tool),
                            onClick = { onClick(tool) },
                            onLongClick = { onLongClick(tool) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(columns - rowTools.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Hub tile grows with translated titles and keeps both rows aligned. */
@Composable
private fun ToolsHubTile(
    tool: ToolItem,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToolCard(
        modifier = modifier
            .heightIn(min = 76.dp)
            .fillMaxHeight()
            .alpha(if (enabled) 1f else 0.5f),
        onClick = if (enabled) onClick else null,
        onLongClick = onLongClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolArtStage(id = tool.id, modifier = Modifier.size(width = 64.dp, height = 52.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tool.caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val ToolsPaneSpacing = 28.dp

/**
 * Illustrated tool card: inset tactile artwork, then the title and caption on one neutral surface.
 * Used on phones and tablets; cards in a row share one height.
 */
@Composable
private fun ToolsFeatureCard(
    tool: ToolItem,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToolCard(
        modifier = modifier
            .fillMaxHeight()
            .alpha(if (enabled) 1f else 0.5f),
        onClick = if (enabled) onClick else null,
        onLongClick = onLongClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
        ) {
            ToolArtStage(
                id = tool.id,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
            )
            Column(
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tool.caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Narrowest pane where the hero's art, two-line title and arrow still fit side by side. */
private val ToolsHeroRowMinWidth = 300.dp

/**
 * The camera action as a highlighted card on tablets: it is the tool people come here for most.
 * [tall] stacks the icon over the text for the narrow start pane, so the title never truncates.
 */
@Composable
private fun ToolsScanHero(
    tool: ToolItem,
    tall: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val title: @Composable () -> Unit = {
        Text(
            text = tool.title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = if (tall) 20.sp else 17.sp, lineHeight = 22.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    val caption: @Composable () -> Unit = {
        Text(
            text = tool.caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val arrow: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    ToolCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (tall) 184.dp else 104.dp),
        onClick = onClick,
        onLongClick = onLongClick,
        color = MaterialTheme.colorScheme.surface,
    ) {
        if (tall) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    ToolArtStage(
                        id = tool.id,
                        modifier = Modifier.size(width = 112.dp, height = 84.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    arrow()
                }
                Spacer(Modifier.height(12.dp))
                title()
                caption()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ToolArtStage(
                    id = tool.id,
                    modifier = Modifier.size(width = 104.dp, height = 80.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    title()
                    caption()
                }
                arrow()
            }
        }
    }
}
