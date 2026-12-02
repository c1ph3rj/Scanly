package `in`.c1ph3rj.scanly.feature.library

import `in`.c1ph3rj.scanly.domain.model.DocumentKind
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import `in`.c1ph3rj.scanly.core.ui.ScanlyTestTags
import `in`.c1ph3rj.scanly.feature.components.ScanlyModalBottomSheet
import `in`.c1ph3rj.scanly.feature.pip.PipLines
import `in`.c1ph3rj.scanly.feature.pip.PipLook
import `in`.c1ph3rj.scanly.feature.pip.PipMood
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.WindowWidthClass
import `in`.c1ph3rj.scanly.core.ui.adaptiveColumnCount
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import androidx.compose.ui.unit.takeOrElse
import `in`.c1ph3rj.scanly.core.common.buildTitleSuggestionOptions
import `in`.c1ph3rj.scanly.core.common.stableKey
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.TitleSuggestionOption
import `in`.c1ph3rj.scanly.domain.model.GroupTitleFormat
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.feature.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.pluralStringResource

private data class LibraryContent(
    val groups: List<DocumentGroup>,
    val documentCount: Int,
    val sections: List<LibraryDocumentSection>,
)

@Composable
fun LibraryRoute(
    onOpenDocument: (String) -> Unit,
    onOpenScanSession: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenSearch: (String?) -> Unit,
    onMergeDocuments: (List<String>) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
    tabRequest: LibraryTab? = null,
    onTabRequestHandled: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val titleSuggestionOptions by viewModel.titleSuggestionOptions.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(tabRequest) {
        if (tabRequest != null) {
            viewModel.selectTab(tabRequest)
            onTabRequestHandled()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is LibraryEvent.OpenDocument -> onOpenDocument(event.documentId)
                is LibraryEvent.OpenGroup -> onOpenGroup(event.groupId)
                is LibraryEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    LibraryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onCreateDocument = { title, groupId -> viewModel.createDocument(title, groupId) },
        onRenameDocument = viewModel::renameDocument,
        onDeleteDocument = viewModel::deleteDocument,
        onCreateGroup = viewModel::createGroup,
        onRenameGroup = viewModel::renameGroup,
        onDeleteGroup = viewModel::deleteGroup,
        onMoveDocumentToGroup = viewModel::moveDocumentToGroup,
        onMoveDocumentToNewGroup = viewModel::moveDocumentToNewGroup,
        onOpenDocument = onOpenDocument,
        onOpenScanSession = onOpenScanSession,
        onOpenGroup = onOpenGroup,
        onOpenSearch = { onOpenSearch(null) },
        onSearchFolder = { onOpenSearch(it) },
        tabRequest = tabRequest,
        onMergeDocuments = onMergeDocuments,
        documentKinds = if (rememberWindowSizeInfo().useNavigationRail) {
            viewModel.documentKinds.collectAsStateWithLifecycle().value
        } else emptyMap(),
        onOpenTrash = onOpenTrash,
        onGroupSelected = viewModel::selectGroup,
        onTabSelected = viewModel::selectTab,
        onSortSelected = viewModel::selectSortOption,
        onSuggestTitle = viewModel::suggestDocumentTitle,
        titleSuggestionOptions = titleSuggestionOptions,
        onSuggestGroupTitle = viewModel::suggestGroupTitle,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    snackbarHostState: SnackbarHostState,
    onCreateDocument: (String, String?) -> Unit,
    onRenameDocument: (String, String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onDeleteGroup: (groupId: String, includeDocuments: Boolean) -> Unit,
    onMoveDocumentToGroup: (String, String?) -> Unit,
    onMoveDocumentToNewGroup: (String, String) -> Unit,
    onOpenDocument: (String) -> Unit,
    onOpenScanSession: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onGroupSelected: (String) -> Unit,
    onTabSelected: (LibraryTab) -> Unit,
    onSortSelected: (LibrarySortOption) -> Unit,
    onSuggestTitle: suspend (TitleSuggestionOption) -> String,
    titleSuggestionOptions: List<TitleSuggestionOption> = emptyList(),
    onSuggestGroupTitle: suspend (GroupTitleFormat) -> String,
    onOpenTrash: () -> Unit = {},
    onSearchFolder: (String) -> Unit = { onOpenSearch() },
    tabRequest: LibraryTab? = null,
    onMergeDocuments: (List<String>) -> Unit = {},
    documentKinds: Map<String, DocumentKind> = emptyMap(),
) {
    var workspaceScope by rememberSaveable { mutableStateOf(LibraryWideScope.All.toKey()) }
    var focusedDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var inspectorOpen by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var checkedDocumentIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val workspaceGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val workspaceListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val workspaceState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var createDocDialogVisible by rememberSaveable { mutableStateOf(false) }
    // Folder a new document starts in when it is created from a folder in the wide sidebar.
    var newDocGroupId by rememberSaveable { mutableStateOf<String?>(null) }
    var createGroupDialogVisible by rememberSaveable { mutableStateOf(false) }
    var renameDocTarget by remember { mutableStateOf<ScanDocument?>(null) }
    var deleteDocTarget by remember { mutableStateOf<ScanDocument?>(null) }
    var renameGroupTarget by remember { mutableStateOf<DocumentGroup?>(null) }
    var deleteGroupTarget by remember { mutableStateOf<DocumentGroup?>(null) }
    var moveDocTarget by remember { mutableStateOf<ScanDocument?>(null) }
    val windowSizeInfo = rememberWindowSizeInfo()
    var gridLayout by rememberSaveable { mutableStateOf(windowSizeInfo.widthClass != WindowWidthClass.Expanded) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(tabRequest) {
        if (tabRequest != null) {
            workspaceScope = LibraryWideScope.All.toKey()
            focusedDocumentId = null
            inspectorOpen = false
            selectionMode = false
            checkedDocumentIds = arrayListOf()
        }
    }
    val showingFolders = uiState.selectedTab == LibraryTab.Folders && uiState.groups.isNotEmpty()
    val locale = LocalConfiguration.current.locales[0]
    val content by produceState<LibraryContent?>(null, uiState, locale) {
        if (!uiState.isLoading) {
            value = withContext(Dispatchers.Default) {
                val documents = uiState.visibleDocuments
                LibraryContent(
                    groups = uiState.visibleGroups,
                    documentCount = documents.size,
                    sections = libraryDocumentSections(documents, uiState.sortOption, locale = locale),
                )
            }
        }
    }
    val visibleGroups = content?.groups.orEmpty()
    val documentSections = content?.sections.orEmpty()
    val visibleDocumentCount = content?.documentCount ?: 0
    val isCompactWidth = windowSizeInfo.widthClass == WindowWidthClass.Compact
    val folderShelfTileWidth = if (isCompactWidth || windowSizeInfo.isHeightConstrained) {
        FolderShelfTileWidth
    } else {
        FolderShelfTileWidthLarge
    }
    val inset = Modifier.padding(horizontal = windowSizeInfo.horizontalPadding)
    // Grid cards carry their own press inset; pull rows out so covers align with the labels.
    val gridRowInset = (windowSizeInfo.horizontalPadding - LibraryPreviewCardInset).coerceAtLeast(0.dp)
    val folderRowInset = (windowSizeInfo.horizontalPadding - LibraryFolderTileInset).coerceAtLeast(0.dp)

    BackHandler(enabled = showingFolders) { onTabSelected(LibraryTab.All) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(ScanlyTestTags.LIBRARY_SCREEN),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Columns follow the width this screen really has (beside the rail, in split screen),
            // so covers stay a comfortable size instead of growing with the window.
            val listWidth = minOf(maxWidth, windowSizeInfo.wideContentMaxWidth.takeOrElse { maxWidth })
            val rowWidth = listWidth - windowSizeInfo.horizontalPadding * 2
            // Tablets get roomier cells so a title like "Invoice 2026-11-25 4" fits on two lines
            // instead of being cut to the part every invoice shares.
            val gridCellMinWidth = if (windowSizeInfo.isTablet) LibraryTabletGridCellMinWidth else LibraryGridCellMinWidth
            val documentColumns = adaptiveColumnCount(rowWidth, gridCellMinWidth, minColumns = 2)
            val listColumns = adaptiveColumnCount(rowWidth, LibraryListCellMinWidth, minColumns = 1, maxColumns = 2)
            val folderColumns = adaptiveColumnCount(rowWidth, LibraryFolderCellMinWidth, minColumns = 3, maxColumns = 8)
            val folderGridRows = remember(visibleGroups, folderColumns, showingFolders) {
                if (showingFolders) (listOf<DocumentGroup?>(null) + visibleGroups).chunked(folderColumns) else emptyList()
            }
            // Shelf: as many recent folders as fit beside the "New folder" and "View all" tiles.
            val shelfSlots = adaptiveColumnCount(rowWidth, folderShelfTileWidth + 4.dp, minColumns = 5, maxColumns = 12)
            val previewGroups = remember(visibleGroups, shelfSlots) {
                visibleGroups.sortedByDescending { it.updatedAtMillis }.take(shelfSlots - 2)
            }
            val useWorkspace = windowSizeInfo.useNavigationRail && !showingFolders &&
                !windowSizeInfo.isHeightConstrained
            if (uiState.isLoading || content == null) {
                FullScreenLoader(modifier = Modifier.fillMaxSize())
            } else if (useWorkspace) {
                workspaceState.SaveableStateProvider("libraryWorkspace") {
                    LibraryWideLayout(
                        uiState = uiState,
                        availableWidth = maxWidth,
                        documentKinds = documentKinds,
                        scopeKey = workspaceScope,
                        onScopeChange = { workspaceScope = it },
                        focusedId = focusedDocumentId,
                        onFocusDocument = { focusedDocumentId = it },
                        inspectorOpen = inspectorOpen,
                        onInspectorOpen = { inspectorOpen = it },
                        selectionMode = selectionMode,
                        onSelectionModeChange = { selectionMode = it },
                        checkedIds = checkedDocumentIds,
                        onCheckedChange = { checkedDocumentIds = ArrayList(it) },
                        onMergeDocuments = onMergeDocuments,
                        gridState = workspaceGridState,
                        listState = workspaceListState,
                        gridLayout = gridLayout,
                        onLayoutChange = { gridLayout = it },
                        onOpenSearch = { id -> if (id == null) onOpenSearch() else onSearchFolder(id) },
                        onOpenTrash = onOpenTrash,
                        onOpenDocument = onOpenDocument,
                        onAddPages = onOpenScanSession,
                        onSort = { showSortSheet = true },
                        onNewDocument = { groupId ->
                            newDocGroupId = groupId
                            createDocDialogVisible = true
                        },
                        onNewFolder = { createGroupDialogVisible = true },
                        onRenameDocument = { renameDocTarget = it },
                        onDeleteDocument = { deleteDocTarget = it },
                        onMoveDocument = { moveDocTarget = it },
                        onRenameGroup = { renameGroupTarget = it },
                        onDeleteGroup = { deleteGroupTarget = it },
                    )
                }
            } else {
                // Items carry their own horizontal inset so the folder shelf can scroll edge to edge.
                LazyColumn(
                    modifier = if (isCompactWidth) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.widthIn(max = windowSizeInfo.wideContentMaxWidth).fillMaxHeight()
                    },
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item(key = "header") {
                        LibraryHeader(
                            documentCount = uiState.allDocuments.size,
                            pageCount = uiState.allDocuments.sumOf { it.pageCount },
                            modifier = inset.padding(bottom = 16.dp),
                        )
                    }

                    item(key = "search") {
                        LibrarySearchLauncher(
                            onClick = onOpenSearch,
                            modifier = inset.padding(bottom = 16.dp),
                        )
                    }

                    if (!uiState.hasAnyItems) {
                        item(key = "empty_library") {
                            Box(inset) {
                                EmptyLibraryCard(
                                    onCreateDocument = { createDocDialogVisible = true },
                                    onCreateGroup = { createGroupDialogVisible = true },
                                )
                            }
                        }
                    } else {
                        item(key = "folders_header") {
                            if (showingFolders) {
                                LibraryFoldersExpandedHeader(
                                    folderCount = visibleGroups.size,
                                    sortOption = uiState.sortOption,
                                    onBack = { onTabSelected(LibraryTab.All) },
                                    onSort = { showSortSheet = true },
                                    modifier = inset,
                                )
                            } else {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.library_folders),
                                    count = visibleGroups.size,
                                    actionLabel = if (visibleGroups.isNotEmpty()) stringResource(R.string.home_see_all) else null,
                                    onAction = { onTabSelected(LibraryTab.Folders) },
                                    modifier = inset,
                                )
                            }
                        }
                        if (showingFolders) {
                            // Expanded in place: the shelf becomes a grid and documents are hidden.
                            items(
                                items = folderGridRows,
                                key = { rowItems -> "folder_row_${rowItems.first()?.id ?: "new"}" },
                                contentType = { "folder_row" },
                            ) { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .padding(horizontal = folderRowInset)
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .animateItem(),
                                ) {
                                    rowItems.forEach { group ->
                                        if (group == null) {
                                            LibraryNewFolderTile(
                                                onClick = { createGroupDialogVisible = true },
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            LibraryFolderTile(
                                                group = group,
                                                onOpen = { onOpenGroup(group.id) },
                                                onRename = { renameGroupTarget = group },
                                                onDelete = { deleteGroupTarget = group },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                    repeat(folderColumns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            item(key = "folders_shelf") {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                                    contentPadding = PaddingValues(horizontal = folderRowInset),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    item(key = "new_folder") {
                                        LibraryNewFolderTile(
                                            onClick = { createGroupDialogVisible = true },
                                            modifier = Modifier.width(folderShelfTileWidth),
                                        )
                                    }
                                    items(previewGroups, key = { it.id }) { group ->
                                        LibraryFolderTile(
                                            group = group,
                                            onOpen = { onOpenGroup(group.id) },
                                            onRename = { renameGroupTarget = group },
                                            onDelete = { deleteGroupTarget = group },
                                            modifier = Modifier.width(folderShelfTileWidth),
                                        )
                                    }
                                    if (visibleGroups.size > previewGroups.size) {
                                        item(key = "view_all_folders") {
                                            LibraryViewAllFoldersTile(
                                                onClick = { onTabSelected(LibraryTab.Folders) },
                                                modifier = Modifier.width(folderShelfTileWidth),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!showingFolders) {
                            item(key = "documents_header") {
                                LibraryDocumentsHeader(
                                    documentCount = visibleDocumentCount,
                                    sortOption = uiState.sortOption,
                                    gridLayout = gridLayout,
                                    onSort = { showSortSheet = true },
                                    onLayoutChange = { gridLayout = it },
                                    modifier = inset.padding(bottom = 4.dp),
                                )
                            }

                            if (visibleDocumentCount == 0) {
                                item(key = "empty_documents") {
                                    Box(inset) {
                                        EmptyLibraryTabCard(
                                            selectedTab = LibraryTab.Documents,
                                            onCreateDocument = { createDocDialogVisible = true },
                                            onCreateGroup = { createGroupDialogVisible = true },
                                        )
                                    }
                                }
                            }

                            documentSections.forEach { section ->
                                section.title?.let { title ->
                                    item(key = "section_${section.key}", contentType = "section_label") {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = inset
                                                .padding(top = 8.dp, bottom = 8.dp)
                                                .semantics { heading() }
                                                .animateItem(),
                                        )
                                    }
                                }
                                if (gridLayout) {
                                    items(
                                        items = section.documents.chunked(documentColumns),
                                        key = { rowItems -> "document_row_${rowItems.first().id}" },
                                        contentType = { "document_row" },
                                    ) { rowItems ->
                                        Row(
                                            modifier = Modifier
                                                .padding(horizontal = gridRowInset)
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                                .animateItem(),
                                        ) {
                                            rowItems.forEach { document ->
                                                DocumentCard(
                                                    document = document,
                                                    onOpen = { onOpenDocument(document.id) },
                                                    onRename = { renameDocTarget = document },
                                                    onDelete = { deleteDocTarget = document },
                                                    onMove = { moveDocTarget = document },
                                                    style = LibraryCardStyle.Preview,
                                                    sectionedDate = section.title != null,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            repeat(documentColumns - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else if (listColumns > 1) {
                                    // Wide windows: rounded rows side by side, so a row never stretches
                                    // a short title across a 1000 dp tablet.
                                    val rows = section.documents.chunked(listColumns)
                                    itemsIndexed(
                                        items = rows,
                                        key = { _, rowItems -> "document_list_row_${rowItems.first().id}" },
                                        contentType = { _, _ -> "document_list_row" },
                                    ) { index, rowItems ->
                                        Row(
                                            modifier = inset
                                                .padding(bottom = if (index == rows.lastIndex) 20.dp else 8.dp)
                                                .animateItem(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            rowItems.forEach { document ->
                                                LibraryListItem(
                                                    first = true,
                                                    last = true,
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    DocumentCard(
                                                        document = document,
                                                        onOpen = { onOpenDocument(document.id) },
                                                        onRename = { renameDocTarget = document },
                                                        onDelete = { deleteDocTarget = document },
                                                        onMove = { moveDocTarget = document },
                                                        style = LibraryCardStyle.PreviewList,
                                                        sectionedDate = section.title != null,
                                                    )
                                                }
                                            }
                                            repeat(listColumns - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else {
                                    itemsIndexed(
                                        items = section.documents,
                                        key = { _, document -> "document_${document.id}" },
                                        contentType = { _, _ -> "document" },
                                    ) { index, document ->
                                        LibraryListItem(
                                            first = index == 0,
                                            last = index == section.documents.lastIndex,
                                            modifier = inset
                                                .padding(bottom = if (index == section.documents.lastIndex) 20.dp else 0.dp)
                                                .animateItem(),
                                        ) {
                                            DocumentCard(
                                                document = document,
                                                onOpen = { onOpenDocument(document.id) },
                                                onRename = { renameDocTarget = document },
                                                onDelete = { deleteDocTarget = document },
                                                onMove = { moveDocTarget = document },
                                                style = LibraryCardStyle.PreviewList,
                                                sectionedDate = section.title != null,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }
    }

    if (createDocDialogVisible) {
        NewDocumentDialog(
            groups = uiState.groups,
            initialGroupId = newDocGroupId ?: uiState.selectedGroupId,
            onDismiss = {
                createDocDialogVisible = false
                newDocGroupId = null
            },
            onConfirm = { title, groupId ->
                // Ignore a second tap that lands before the dialog leaves composition.
                if (createDocDialogVisible) {
                    createDocDialogVisible = false
                    newDocGroupId = null
                    onCreateDocument(title, groupId)
                }
            },
            onSuggestTitle = onSuggestTitle,
            suggestionOptions = titleSuggestionOptions,
        )
    }

    if (createGroupDialogVisible) {
        GroupNameDialog(
            title = stringResource(R.string.library_folder_shelf_new_folder),
            initialValue = "",
            onDismiss = { createGroupDialogVisible = false },
            onConfirm = { title ->
                if (createGroupDialogVisible) {
                    createGroupDialogVisible = false
                    onCreateGroup(title)
                }
            },
            onSuggestTitle = onSuggestGroupTitle,
            autoFillSuggestedName = true,
        )
    }

    renameDocTarget?.let { doc ->
        DocumentTitleDialog(
            title = stringResource(R.string.document_detail_rename_document),
            initialValue = doc.title,
            confirmLabel = stringResource(R.string.document_detail_save),
            onDismiss = { renameDocTarget = null },
            onConfirm = { value ->
                renameDocTarget = null
                onRenameDocument(doc.id, value)
            },
        )
    }

    deleteDocTarget?.let { doc ->
        ScanlyConfirmDialog(
            title = stringResource(R.string.document_detail_delete_document_2),
            text = TrashCopy.document(doc.title),
            confirmLabel = stringResource(R.string.library_card_presentation_delete),
            onDismiss = { deleteDocTarget = null },
            onConfirm = {
                deleteDocTarget = null
                onDeleteDocument(doc.id)
            },
            confirmDestructive = true,
        )
    }

    renameGroupTarget?.let { group ->
        GroupNameDialog(
            title = stringResource(R.string.group_detail_rename_folder),
            initialValue = group.title,
            confirmLabel = stringResource(R.string.document_detail_save),
            onDismiss = { renameGroupTarget = null },
            onConfirm = { value ->
                renameGroupTarget = null
                onRenameGroup(group.id, value)
            },
        )
    }

    deleteGroupTarget?.let { group ->
        FolderDeleteDialog(
            title = group.title,
            documentCount = group.documentCount,
            onDismiss = { deleteGroupTarget = null },
            onDelete = { includeDocuments ->
                deleteGroupTarget = null
                onDeleteGroup(group.id, includeDocuments)
            },
        )
    }

    moveDocTarget?.let { doc ->
        MoveToFolderSheet(
            currentGroupId = doc.groupId,
            groups = uiState.groups,
            onDismiss = { moveDocTarget = null },
            onSelectFolder = { groupId ->
                moveDocTarget = null
                onMoveDocumentToGroup(doc.id, groupId)
            },
            onCreateFolderAndMove = { name ->
                moveDocTarget = null
                onMoveDocumentToNewGroup(doc.id, name)
            },
            onSuggestFolderName = onSuggestGroupTitle,
        )
    }

    if (showSortSheet) {
        LibrarySortSheet(
            selectedTab = uiState.selectedTab,
            selectedOption = uiState.sortOption,
            onSelect = { option ->
                onSortSelected(option)
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }
}

/** Includes the tile's press inset; leaves the next tile peeking on a 360 dp phone. */
private val FolderShelfTileWidth = 104.dp

/** Shelf tiles on tablet widths, matching Home's folder row. */
private val FolderShelfTileWidthLarge = 132.dp

/** Smallest comfortable paper-preview card; two still fit on a 360 dp phone. */
private val LibraryGridCellMinWidth = 148.dp
private val LibraryTabletGridCellMinWidth = 196.dp

/** List rows split into two columns once each can be this wide. */
private val LibraryListCellMinWidth = 340.dp

/** Folder tiles in the expanded "All folders" grid. */
private val LibraryFolderCellMinWidth = 124.dp

@Composable
private fun LibraryHeader(
    documentCount: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    // Short windows (phone landscape) keep the title tight so documents show above the fold.
    val compact = rememberWindowSizeInfo().isHeightConstrained
    Column(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(top = if (compact) 8.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.library_library),
            style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(
                R.string.common_two_parts,
                pluralStringResource(R.plurals.common_documents, documentCount, documentCount),
                pluralStringResource(R.plurals.common_pages, pageCount, pageCount),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Looks like a search field but routes to the dedicated search screen. */
@Composable
internal fun LibrarySearchLauncher(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag(ScanlyTestTags.LIBRARY_SEARCH)
            .semantics { contentDescription = appString(R.string.library_search_library) },
        shape = RoundedCornerShape(26.dp),
        // Same card-style pill as Home's search, so both entry points look identical.
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 52.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                stringResource(R.string.home_search_names_and_text_in),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LibraryDocumentsHeader(
    documentCount: Int,
    sortOption: LibrarySortOption,
    gridLayout: Boolean,
    onSort: () -> Unit,
    onLayoutChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LibrarySectionTitle(stringResource(R.string.library_documents), documentCount, modifier = Modifier.weight(1f))
        LibrarySortButton(sortOption, onSort)
        Spacer(Modifier.width(4.dp))
        LibraryLayoutToggle(gridLayout, onLayoutChange)
    }
}

/**
 * Header while folders are expanded in place. The back arrow sits beside "Folders" (not
 * "Library", which is a tab) because it only collapses this section, like system back.
 */
@Composable
private fun LibraryFoldersExpandedHeader(
    folderCount: Int,
    sortOption: LibrarySortOption,
    onBack: () -> Unit,
    onSort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LibraryIconButton(
            onBack,
            Icons.AutoMirrored.Filled.ArrowBack,
            stringResource(R.string.library_back_to_library),
            modifier = Modifier.offset(x = (-12).dp),
        )
        LibrarySectionTitle(stringResource(R.string.library_folders), folderCount, modifier = Modifier.weight(1f).offset(x = (-8).dp))
        LibrarySortButton(sortOption, onSort)
    }
}

@Composable
internal fun LibrarySortButton(sortOption: LibrarySortOption, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { contentDescription = appString(R.string.library_sort_library) },
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(sortOption.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Slim 40 dp segmented track; each segment keeps a 48 dp touch target. */
@Composable
internal fun LibraryLayoutToggle(gridLayout: Boolean, onLayoutChange: (Boolean) -> Unit) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        modifier = Modifier
            .testTag(ScanlyTestTags.LIBRARY_LAYOUT_SWITCH)
            .drawBehind {
                val inset = 4.dp.toPx()
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, inset),
                    size = Size(size.width, size.height - inset * 2),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                )
            }
            .selectableGroup(),
    ) {
        listOf(true, false).forEach { grid ->
            val selected = gridLayout == grid
            val interactionSource = remember { MutableInteractionSource() }
            // 48 dp hit area, but the ripple is drawn only on the visible 40 dp pill.
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onLayoutChange(grid) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .indication(interactionSource, ripple())
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (grid) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.List,
                        if (grid) stringResource(R.string.library_grid_view) else stringResource(R.string.library_list_view),
                        modifier = Modifier.size(20.dp),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmptyLibraryTabCard(
    selectedTab: LibraryTab,
    onCreateDocument: () -> Unit,
    onCreateGroup: () -> Unit,
) {
    val isFolders = selectedTab == LibraryTab.Folders
    PipEmptyState(
        pipLine = if (isFolders) PipLines.LIBRARY_NO_FOLDERS else PipLines.LIBRARY_NO_DOCUMENTS,
        pipMood = PipMood.IDLE,
        pipLook = if (isFolders) PipLook.RIGHT else PipLook.AHEAD,
        title = if (isFolders) stringResource(R.string.library_no_folders_yet) else stringResource(R.string.home_no_documents_yet),
        description = if (isFolders) {
            stringResource(R.string.library_create_a_folder_to_keep)
        } else {
            stringResource(R.string.library_create_a_document_then_scan)
        },
        actionLabel = if (isFolders) stringResource(R.string.library_folder_shelf_new_folder) else stringResource(R.string.group_detail_new_document),
        onAction = if (isFolders) onCreateGroup else onCreateDocument,
        actionIcon = if (isFolders) Icons.Outlined.CreateNewFolder else Icons.Outlined.Add,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySortSheet(
    selectedTab: LibraryTab,
    selectedOption: LibrarySortOption,
    onSelect: (LibrarySortOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = when (selectedTab) {
        LibraryTab.All -> stringResource(R.string.library_folders_and_documents)
        LibraryTab.Folders -> "folders"
        LibraryTab.Documents -> "documents"
    }
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = { MaterialTheme.colorScheme.surfaceContainerLow },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.library_sort_library),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.library_choose_how_are_ordered, scope),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            LibrarySortOption.entries.forEach { option ->
                val selected = option == selectedOption
                Surface(
                    onClick = { onSelect(option) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(
                        1.dp,
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.sortIcon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    }
                }
            }
        }
    }
}

private fun LibrarySortOption.sortIcon(): ImageVector = when (this) {
    LibrarySortOption.RecentlyUpdated -> Icons.Filled.Update
    LibrarySortOption.OldestUpdated -> Icons.Filled.History
    LibrarySortOption.NameAscending,
    LibrarySortOption.NameDescending -> Icons.Filled.SortByAlpha
    LibrarySortOption.NewestCreated -> Icons.Filled.Event
    LibrarySortOption.OldestCreated -> Icons.Filled.DateRange
}

@Composable
fun NewDocumentDialog(
    groups: List<DocumentGroup>,
    initialGroupId: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (title: String, groupId: String?) -> Unit,
    onSuggestTitle: (suspend (TitleSuggestionOption) -> String)? = null,
    suggestionOptions: List<TitleSuggestionOption> = emptyList(),
) {
    val options = suggestionOptions.ifEmpty { buildTitleSuggestionOptions(emptyList()) }
    var title by rememberSaveable { mutableStateOf("") }
    var selectedGroupId by rememberSaveable { mutableStateOf(initialGroupId) }
    var isFillingName by remember {
        mutableStateOf(title.isBlank() && onSuggestTitle != null)
    }
    var suggestFormatIndex by rememberSaveable { mutableIntStateOf(0) }
    // Saved templates load in the background: if the default option changes after the dialog
    // opened, an untouched auto-filled name is suggested again (see DocumentTitleDialog).
    var autoFilledName by rememberSaveable { mutableStateOf<String?>(null) }
    var autoFilledFrom by rememberSaveable { mutableStateOf<String?>(null) }
    val defaultOption = options.first()

    LaunchedEffect(defaultOption.stableKey) {
        val untouched = title.isBlank() || title == autoFilledName
        if (onSuggestTitle == null || !untouched || autoFilledFrom == defaultOption.stableKey) {
            isFillingName = false
            return@LaunchedEffect
        }
        isFillingName = true
        val suggested = runCatching { onSuggestTitle(defaultOption) }.getOrNull()
        if ((title.isBlank() || title == autoFilledName) && !suggested.isNullOrBlank()) {
            title = suggested
            autoFilledName = suggested
            autoFilledFrom = defaultOption.stableKey
            suggestFormatIndex = 1 % options.size
        }
        isFillingName = false
    }

    var confirmed by remember { mutableStateOf(false) }
    val confirm = {
        val name = title.trim()
        if (name.isNotEmpty() && !confirmed) {
            confirmed = true
            onConfirm(name, selectedGroupId)
        }
    }

    ScanlyFormDialogShell(onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.group_detail_new_document),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        NameTextField(
            value = title,
            onValueChange = { title = it },
            label = stringResource(R.string.shared_title),
            isLoading = isFillingName,
            onKeyboardDone = confirm,
        )
        if (onSuggestTitle != null) {
            DocumentTitleSuggestRow(
                suggestionOptions = options,
                onSuggestTitle = onSuggestTitle,
                onSuggested = { title = it },
                initialOptionIndex = suggestFormatIndex,
                enabled = !isFillingName,
            )
        }

        if (groups.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.library_save_to),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DestinationRow(
                    label = stringResource(R.string.shared_no_folder),
                    icon = Icons.Filled.FolderOff,
                    selected = selectedGroupId == null,
                    onClick = { selectedGroupId = null },
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(groups, key = { it.id }) { group ->
                        DestinationRow(
                            label = group.title,
                            icon = Icons.Filled.Folder,
                            selected = selectedGroupId == group.id,
                            onClick = { selectedGroupId = group.id },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.export_share_cancel)) }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = confirm,
                enabled = title.isNotBlank() && !isFillingName,
            ) { Text(stringResource(R.string.shared_create)) }
        }
    }
}

@Composable
private fun DestinationRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val selectedAccentColor = MaterialTheme.colorScheme.primary
    val rowShape = MaterialTheme.shapes.large
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = rowShape,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                selectedAccentColor.copy(alpha = 0.64f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (selected) {
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(4.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(selectedAccentColor),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (selected) 18.dp else 14.dp,
                        top = 12.dp,
                        end = 14.dp,
                        bottom = 12.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        selectedAccentColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.shared_selected),
                        tint = selectedAccentColor,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLibraryCard(
    onCreateDocument: () -> Unit,
    onCreateGroup: () -> Unit,
) {
    PipEmptyState(
        pipLine = PipLines.LIBRARY_EMPTY,
        pipMood = PipMood.HAPPY,
        title = stringResource(R.string.library_your_library_is_ready),
        description = stringResource(R.string.library_create_a_folder_to_stay),
        actionLabel = stringResource(R.string.library_folder_shelf_new_folder),
        onAction = onCreateGroup,
        actionIcon = Icons.Outlined.CreateNewFolder,
        secondaryActionLabel = stringResource(R.string.group_detail_new_document),
        onSecondaryAction = onCreateDocument,
    )
}
