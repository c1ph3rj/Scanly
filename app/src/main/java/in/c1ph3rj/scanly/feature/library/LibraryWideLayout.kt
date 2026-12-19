package `in`.c1ph3rj.scanly.feature.library

import `in`.c1ph3rj.scanly.feature.components.ScanlyDropdownMenu
import `in`.c1ph3rj.scanly.navigation.GroupDetailDestination
import `in`.c1ph3rj.scanly.ui.ScanlyIcons
import `in`.c1ph3rj.scanly.feature.components.accentFilterChipColors
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AssistChip
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import `in`.c1ph3rj.scanly.feature.components.documentContextMenu
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import `in`.c1ph3rj.scanly.domain.model.DocumentKind
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.ui.PreviewDisplaySize
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.feature.components.CachedThumbnail
import `in`.c1ph3rj.scanly.feature.components.DocumentCard
import `in`.c1ph3rj.scanly.feature.components.LibraryCardStyle
import `in`.c1ph3rj.scanly.feature.components.formatLibraryModifiedDate
import `in`.c1ph3rj.scanly.core.common.DocumentPresentationFormatter

/** What the sidebar has picked: every document, the ones outside folders, or one folder. */
internal sealed interface LibraryWideScope {
    data object All : LibraryWideScope
    data object Unfiled : LibraryWideScope
    data class Kind(val kind: DocumentKind) : LibraryWideScope
    data class Folder(val groupId: String) : LibraryWideScope

    fun toKey(): String = when (this) {
        All -> "all"
        Unfiled -> "unfiled"
        is Kind -> "kind:${kind.storageValue}"
        is Folder -> "folder:$groupId"
    }

    companion object {
        fun fromKey(key: String): LibraryWideScope = when {
            key == "unfiled" -> Unfiled
            key.startsWith("kind:") -> DocumentKind.fromStorage(key.removePrefix("kind:"))?.let { Kind(it) } ?: All
            key.startsWith("folder:") -> Folder(key.removePrefix("folder:"))
            else -> All
        }
    }
}

/** The library needs this much width (beside the rail) for sidebar + list. */
internal val LibraryWideMinWidth = 760.dp

private val DefaultSidebarWidth = 236.dp
private val MinSidebarWidth = 168.dp
private val MaxSidebarWidth = 304.dp
private val ResizeHandleWidth = 16.dp
private val MinDocumentListWidth = 384.dp
/**
 * Large-screen Library: a sidebar of sections and folders (chips in narrower windows) and the
 * documents as a list with columns or a grid. A tap opens the document, whose own screen has the
 * Details panel. Dialogs and sheets stay with [LibraryScreen].
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LibraryWideLayout(
    uiState: LibraryUiState,
    availableWidth: Dp,
    documentKinds: Map<String, DocumentKind>,
    scopeKey: String,
    onScopeChange: (String) -> Unit,
    selectionMode: Boolean,
    onSelectionModeChange: (Boolean) -> Unit,
    checkedIds: List<String>,
    onCheckedChange: (List<String>) -> Unit,
    onMergeDocuments: (List<String>) -> Unit,
    gridState: LazyGridState,
    listState: LazyListState,
    gridLayout: Boolean,
    onLayoutChange: (Boolean) -> Unit,
    onOpenSearch: (LibraryWideScope) -> Unit,
    onOpenFolder: (groupId: String, action: String?) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onSort: () -> Unit,
    onNewDocument: (groupId: String?) -> Unit,
    onNewFolder: () -> Unit,
    onRenameDocument: (ScanDocument) -> Unit,
    onDeleteDocument: (ScanDocument) -> Unit,
    onMoveDocument: (ScanDocument) -> Unit,
    onRenameGroup: (DocumentGroup) -> Unit,
    onDeleteGroup: (DocumentGroup) -> Unit,
) {
    val groupsById = remember(uiState.groups) { uiState.groups.associateBy { it.id } }
    // A folder that was deleted (here or elsewhere) falls back to All documents.
    val scope = LibraryWideScope.fromKey(scopeKey).let {
        if (it is LibraryWideScope.Folder && it.groupId !in groupsById) LibraryWideScope.All else it
    }
    val sortedGroups = remember(uiState.groups) {
        uiState.groups.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }
    val kinds = remember(uiState.allDocuments, documentKinds) {
        uiState.allDocuments.mapNotNull { documentKinds[it.id] }.groupingBy { it }.eachCount()
    }
    val documents = remember(uiState.allDocuments, uiState.sortOption, scope, groupsById, documentKinds) {
        uiState.allDocuments
            .filter { document ->
                when (scope) {
                    LibraryWideScope.All -> true
                    LibraryWideScope.Unfiled -> document.groupId == null || document.groupId !in groupsById
                    is LibraryWideScope.Kind -> documentKinds[document.id] == scope.kind
                    is LibraryWideScope.Folder -> document.groupId == scope.groupId
                }
            }
            .sortedWith(documentComparator(uiState.sortOption))
    }
    // The date column shows what the list is sorted by.
    val byCreatedDate = uiState.sortOption == LibrarySortOption.NewestCreated ||
        uiState.sortOption == LibrarySortOption.OldestCreated
    val unfiledCount = remember(uiState.allDocuments, groupsById) {
        uiState.allDocuments.count { it.groupId == null || it.groupId !in groupsById }
    }
    var sidebarExpanded by rememberSaveable { mutableStateOf(true) }
    var preferredSidebarWidth by rememberSaveable { mutableStateOf(DefaultSidebarWidth.value) }
    val canShowSidebar = availableWidth >= LibraryWideMinWidth
    val showSidebar = canShowSidebar && sidebarExpanded
    val sidebarLimit = (availableWidth - MinDocumentListWidth - ResizeHandleWidth - 12.dp)
        .coerceIn(MinSidebarWidth, MaxSidebarWidth)
    val sidebarWidth = preferredSidebarWidth.dp.coerceIn(MinSidebarWidth, sidebarLimit)
    val eligibleIds = remember(documents) { documents.filter { it.pageCount > 0 }.map { it.id } }
    val eligibleSet = remember(eligibleIds) { eligibleIds.toHashSet() }
    val checked = remember(checkedIds, eligibleSet) { checkedIds.filter { it in eligibleSet } }
    val checkedSet = remember(checked) { checked.toHashSet() }
    var rangeAnchor by rememberSaveable { mutableStateOf<String?>(null) }
    var shiftPressed by remember { mutableStateOf(false) }
    val scopeGroup = (scope as? LibraryWideScope.Folder)?.let { groupsById[it.groupId] }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Document types load after the documents; an empty type list right after a restore must not
    // clear the selection.
    val scopeLoaded = scope !is LibraryWideScope.Kind || documentKinds.isNotEmpty()
    LaunchedEffect(checkedIds, checked, scopeLoaded) {
        if (scopeLoaded && checkedIds != checked) onCheckedChange(checked)
    }

    fun closeSelection() {
        onSelectionModeChange(false)
        onCheckedChange(emptyList())
        rangeAnchor = null
    }

    fun selectScope(next: LibraryWideScope) {
        if (next != scope) {
            closeSelection()
            onScopeChange(next.toKey())
        }
    }

    fun toggleDocument(id: String) {
        if (id !in eligibleSet) return
        val start = eligibleIds.indexOf(rangeAnchor)
        val end = eligibleIds.indexOf(id)
        val updated = when {
            shiftPressed && start >= 0 -> (checked + eligibleIds.subList(minOf(start, end), maxOf(start, end) + 1)).distinct()
            id in checkedSet -> checked - id
            else -> checked + id
        }
        shiftPressed = false
        rangeAnchor = id
        onCheckedChange(updated)
    }

    fun onDocumentTap(document: ScanDocument) {
        if (selectionMode) toggleDocument(document.id) else onOpenDocument(document.id)
    }

    BackHandler(enabled = selectionMode, onBack = ::closeSelection)
    Row(
        modifier = Modifier.fillMaxSize()
            .pointerInput(selectionMode) {
                if (!selectionMode) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) shiftPressed = event.keyboardModifiers.isShiftPressed
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return@onPreviewKeyEvent false
                when {
                    event.key == Key.K && !selectionMode -> {
                        onOpenSearch(scope)
                        true
                    }
                    event.key == Key.A && selectionMode -> {
                        onCheckedChange((checked + eligibleIds).distinct())
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        if (showSidebar) {
            LibrarySidebar(
                scope = scope,
                totalCount = uiState.allDocuments.size,
                totalPages = uiState.allDocuments.sumOf { it.pageCount },
                unfiledCount = unfiledCount,
                groups = sortedGroups,
                kinds = kinds,
                onSelectScope = ::selectScope,
                onNewDocument = { onNewDocument(scopeGroup?.id) },
                onNewFolder = onNewFolder,
                onOpenTrash = onOpenTrash,
                paneWidth = sidebarWidth,
            )
            LibraryPaneResizeHandle(
                label = stringResource(R.string.library_resize_sidebar),
                width = sidebarWidth,
                minWidth = MinSidebarWidth,
                maxWidth = sidebarLimit,
                expandsTowardEnd = true,
                onWidthChange = { preferredSidebarWidth = it.value },
                modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
            )
        }
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(top = 12.dp, end = 12.dp, bottom = 12.dp)
                .navigationBarsPadding(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    LibraryWideListHeader(
                        title = when (scope) {
                            LibraryWideScope.All -> stringResource(R.string.library_wide_all_documents)
                            LibraryWideScope.Unfiled -> stringResource(R.string.search_filters_not_in_a_folder)
                            is LibraryWideScope.Kind -> stringResource(scope.kind.labelRes)
                            is LibraryWideScope.Folder -> scopeGroup?.title.orEmpty()
                        },
                        documentCount = documents.size,
                        pageCount = documents.sumOf { it.pageCount },
                        sortOption = uiState.sortOption,
                        gridLayout = gridLayout,
                        folder = scopeGroup,
                        onOpenSearch = { onOpenSearch(scope) },
                        selectionMode = selectionMode,
                        onSelectDocuments = { onSelectionModeChange(true) },
                        canSelect = eligibleIds.isNotEmpty(),
                        // The sidebar and the empty card each have their own.
                        onNewDocument = if (showSidebar || documents.isEmpty()) null else ({ onNewDocument(scopeGroup?.id) }),
                        sidebarVisible = showSidebar,
                        onToggleSidebar = if (canShowSidebar) ({ sidebarExpanded = !sidebarExpanded }) else null,
                        onSort = onSort,
                        onLayoutChange = onLayoutChange,
                        onAddToFolder = { scopeGroup?.let { onOpenFolder(it.id, GroupDetailDestination.ADD_DOCUMENTS) } },
                        onExportFolder = { scopeGroup?.let { onOpenFolder(it.id, GroupDetailDestination.EXPORT) } },
                        onRenameFolder = { scopeGroup?.let(onRenameGroup) },
                        onDeleteFolder = { scopeGroup?.let(onDeleteGroup) },
                    )
                    if (!showSidebar) {
                        LibraryScopeChips(
                            scope, sortedGroups, kinds.keys.sortedBy { it.ordinal }, ::selectScope,
                            onNewFolder = onNewFolder,
                            onOpenTrash = onOpenTrash,
                        )
                    }
                    if (selectionMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = ::closeSelection) {
                                Icon(Icons.Filled.Close, stringResource(R.string.zoomable_image_close))
                            }
                            Text(
                                pluralStringResource(R.plurals.common_selected, checked.size, checked.size),
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { onMergeDocuments(checked) }, enabled = checked.size >= 2) {
                                Text(stringResource(R.string.pdf_merge_merge_pdfs))
                            }
                        }
                    }
                    if (documents.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(Modifier.widthIn(max = 480.dp)) {
                                EmptyLibraryTabCard(
                                    selectedTab = LibraryTab.Documents,
                                    onCreateDocument = { onNewDocument(scopeGroup?.id) },
                                    onCreateGroup = onNewFolder,
                                )
                            }
                        }
                    } else if (gridLayout) {
                        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = (if (showSidebar) 164.dp else 148.dp) * fontScale),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        ) {
                            items(documents, key = { it.id }) { document ->
                                val isSelected = selectionMode && document.id in checkedSet
                                Box(
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                        )
                                        .semantics { this.selected = isSelected },
                                ) {
                                    DocumentCard(
                                        document = document,
                                        onOpen = { onDocumentTap(document) },
                                        onRename = if (selectionMode) null else ({ onRenameDocument(document) }),
                                        onDelete = if (selectionMode) null else ({ onDeleteDocument(document) }),
                                        onMove = if (selectionMode) null else ({ onMoveDocument(document) }),
                                        style = LibraryCardStyle.Preview,
                                        fittedCover = true,
                                        enableContextMenu = !selectionMode,
                                    )
                                    if (selectionMode) Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { toggleDocument(document.id) },
                                        enabled = document.id in eligibleSet,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                                            .semantics { contentDescription = document.title },
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                        ) {
                            item(key = "columns") { LibraryWideColumnLabels(byCreatedDate) }
                            items(documents, key = { it.id }) { document ->
                                LibraryWideDocumentRow(
                                    document = document,
                                    folderTitle = document.groupId?.let { groupsById[it]?.title },
                                    showFolder = scope !is LibraryWideScope.Folder,
                                    selected = selectionMode && document.id in checkedSet,
                                    byCreatedDate = byCreatedDate,
                                    selectionMode = selectionMode,
                                    onClick = { onDocumentTap(document) },
                                    onOpen = { onOpenDocument(document.id) },
                                    onRename = { onRenameDocument(document) },
                                    onMove = { onMoveDocument(document) },
                                    onDelete = { onDeleteDocument(document) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryPaneResizeHandle(
    label: String,
    width: Dp,
    minWidth: Dp,
    maxWidth: Dp,
    expandsTowardEnd: Boolean,
    onWidthChange: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val leftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr
    val direction = if (expandsTowardEnd == leftToRight) 1 else -1
    val currentWidth by rememberUpdatedState(width)
    val currentMaximum by rememberUpdatedState(maxWidth)
    val update by rememberUpdatedState(onWidthChange)
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val handleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .width(ResizeHandleWidth)
            .fillMaxHeight()
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(width.value, minWidth.value..maxWidth.value)
                setProgress { requested ->
                    update(requested.dp.coerceIn(minWidth, maxWidth))
                    true
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val movement = when (event.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    else -> return@onPreviewKeyEvent false
                }
                update((width + (16 * movement * direction).dp).coerceIn(minWidth, maxWidth))
                true
            }
            .focusable()
            .pointerInput(density, direction, minWidth) {
                var dragWidth = 0.dp
                detectHorizontalDragGestures(
                    onDragStart = { dragWidth = currentWidth },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        dragWidth = (dragWidth + (delta * direction / density).dp).coerceIn(minWidth, currentMaximum)
                        update(dragWidth)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(lineColor))
        Box(Modifier.size(width = 4.dp, height = 32.dp).background(handleColor, RoundedCornerShape(2.dp)))
    }
}

// ─── Sidebar ──────────────────────────────────────────────────────────────────

@Composable
private fun LibrarySidebar(
    scope: LibraryWideScope,
    totalCount: Int,
    totalPages: Int,
    unfiledCount: Int,
    groups: List<DocumentGroup>,
    kinds: Map<DocumentKind, Int>,
    onSelectScope: (LibraryWideScope) -> Unit,
    onNewDocument: () -> Unit,
    onNewFolder: () -> Unit,
    onOpenTrash: () -> Unit,
    paneWidth: Dp,
) {
    Column(
        modifier = Modifier
            .width(paneWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.library_library),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 16.dp).semantics { heading() },
        )
        Button(
            onClick = onNewDocument,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.group_detail_new_document))
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            item(key = "all") {
                SidebarItem(
                    icon = Icons.Outlined.Description,
                    label = stringResource(R.string.library_wide_all_documents),
                    count = totalCount,
                    selected = scope == LibraryWideScope.All,
                    onClick = { onSelectScope(LibraryWideScope.All) },
                )
            }
            item(key = "unfiled") {
                SidebarItem(
                    icon = Icons.Outlined.FolderOff,
                    label = stringResource(R.string.search_filters_not_in_a_folder),
                    count = unfiledCount,
                    selected = scope == LibraryWideScope.Unfiled,
                    onClick = { onSelectScope(LibraryWideScope.Unfiled) },
                )
            }
            if (kinds.isNotEmpty()) {
                item(key = "kinds_label") {
                    Text(
                        stringResource(R.string.library_search_browse_by_type),
                        modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                items(kinds.keys.sortedBy { it.ordinal }, key = { "kind_${it.storageValue}" }) { kind ->
                    SidebarItem(
                        icon = kind.icon(),
                        label = stringResource(kind.labelRes),
                        count = kinds[kind],
                        selected = scope == LibraryWideScope.Kind(kind),
                        onClick = { onSelectScope(LibraryWideScope.Kind(kind)) },
                    )
                }
            }
            item(key = "folders_label") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 20.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.library_folders).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(onClick = onNewFolder) {
                        Icon(
                            Icons.Outlined.CreateNewFolder,
                            contentDescription = stringResource(R.string.library_folder_shelf_new_folder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (groups.isEmpty()) {
                item(key = "no_folders") {
                    TextButton(onClick = onNewFolder, modifier = Modifier.padding(start = 2.dp)) {
                        Text(stringResource(R.string.library_folder_shelf_new_folder))
                    }
                }
            }
            items(groups, key = { "folder_${it.id}" }) { group ->
                SidebarItem(
                    icon = Icons.Outlined.Folder,
                    label = group.title,
                    count = group.documentCount,
                    selected = (scope as? LibraryWideScope.Folder)?.groupId == group.id,
                    onClick = { onSelectScope(LibraryWideScope.Folder(group.id)) },
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
        SidebarItem(
            icon = ScanlyIcons.RecentlyDeleted,
            label = stringResource(R.string.recently_deleted_recently_deleted),
            count = null,
            selected = false,
            onClick = onOpenTrash,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun SidebarItem(
    icon: ImageVector,
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val content = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ─── List ─────────────────────────────────────────────────────────────────────

@Composable
private fun LibraryScopeChips(
    scope: LibraryWideScope,
    groups: List<DocumentGroup>,
    kinds: List<DocumentKind>,
    select: (LibraryWideScope) -> Unit,
    onNewFolder: () -> Unit,
    onOpenTrash: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(scope == LibraryWideScope.All, { select(LibraryWideScope.All) },
                label = { Text(stringResource(R.string.library_wide_all_documents)) },
                colors = accentFilterChipColors(),
            )
        }
        item {
            FilterChip(scope == LibraryWideScope.Unfiled, { select(LibraryWideScope.Unfiled) },
                label = { Text(stringResource(R.string.search_filters_not_in_a_folder)) },
                colors = accentFilterChipColors(),
            )
        }
        items(kinds, key = { "kind_${it.storageValue}" }) { kind ->
            val target = LibraryWideScope.Kind(kind)
            FilterChip(scope == target, { select(target) }, label = { Text(stringResource(kind.labelRes)) },
                colors = accentFilterChipColors())
        }
        items(groups, key = { "folder_${it.id}" }) { group ->
            val target = LibraryWideScope.Folder(group.id)
            FilterChip(scope == target, { select(target) }, label = { Text(group.title, maxLines = 1) },
                colors = accentFilterChipColors())
        }
        item {
            AssistChip(
                onClick = onNewFolder,
                label = { Text(stringResource(R.string.library_folder_shelf_new_folder)) },
                leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null, Modifier.size(18.dp)) },
            )
        }
        item {
            AssistChip(
                onClick = onOpenTrash,
                label = { Text(stringResource(R.string.recently_deleted_recently_deleted)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp)) },
            )
        }
    }
}

@Composable
private fun LibraryWideListHeader(
    title: String,
    documentCount: Int,
    pageCount: Int,
    sortOption: LibrarySortOption,
    gridLayout: Boolean,
    folder: DocumentGroup?,
    onOpenSearch: () -> Unit,
    selectionMode: Boolean,
    onSelectDocuments: () -> Unit,
    canSelect: Boolean,
    onNewDocument: (() -> Unit)?,
    sidebarVisible: Boolean,
    onToggleSidebar: (() -> Unit)?,
    onSort: () -> Unit,
    onLayoutChange: (Boolean) -> Unit,
    onAddToFolder: () -> Unit,
    onExportFolder: () -> Unit,
    onRenameFolder: () -> Unit,
    onDeleteFolder: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onToggleSidebar != null) IconToggleButton(
                checked = sidebarVisible,
                onCheckedChange = { onToggleSidebar() },
            ) {
                Icon(Icons.Filled.Menu, stringResource(R.string.library_side_navigation))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(
                        R.string.common_two_parts,
                        pluralStringResource(R.plurals.common_documents, documentCount, documentCount),
                        pluralStringResource(R.plurals.common_pages, pageCount, pageCount),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onNewDocument != null && !selectionMode) IconButton(onClick = onNewDocument) {
                Icon(Icons.Outlined.Add, stringResource(R.string.group_detail_new_document))
            }
            if (canSelect && !selectionMode) TextButton(onClick = onSelectDocuments) {
                Text(stringResource(R.string.recently_deleted_select))
            }
            if (folder != null) {
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.shared_more_options))
                    }
                    ScanlyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.group_detail_add_documents_2)) },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onAddToFolder()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.group_detail_export_and_share)) },
                            leadingIcon = { Icon(ScanlyIcons.Export, contentDescription = null) },
                            enabled = documentCount > 0,
                            onClick = {
                                menuOpen = false
                                onExportFolder()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.group_detail_rename_folder)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRenameFolder()
                            },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(R.string.group_detail_delete_folder), color = MaterialTheme.colorScheme.error)
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuOpen = false
                                onDeleteFolder()
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LibrarySearchLauncher(onClick = onOpenSearch, modifier = Modifier.weight(1f).widthIn(max = 520.dp))
            Spacer(Modifier.width(8.dp))
            LibrarySortButton(sortOption, onSort)
            Spacer(Modifier.width(4.dp))
            LibraryLayoutToggle(gridLayout, onLayoutChange)
        }
    }
}

@Composable
private fun LibraryWideColumnLabels(byCreatedDate: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.library_wide_column_name),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(start = 54.dp),
        )
        Text(
            text = stringResource(if (byCreatedDate) R.string.qr_history_created else R.string.library_wide_column_modified),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(ModifiedColumnWidth + 24.dp).padding(start = 12.dp),
        )
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 24.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
    Spacer(Modifier.height(4.dp))
}

private val ModifiedColumnWidth = 96.dp

@Composable
private fun LibraryWideDocumentRow(
    document: ScanDocument,
    folderTitle: String?,
    showFolder: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    byCreatedDate: Boolean,
    onClick: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val contextMenuModifier = documentContextMenu(!selectionMode) { menuOpen = true }
    val shownMillis = if (byCreatedDate) document.createdAtMillis else document.updatedAtMillis
    val shownDate = remember(shownMillis) { formatLibraryModifiedDate(shownMillis) }
    val pages = pluralStringResource(R.plurals.common_pages, document.pageCount, document.pageCount)
    val subtitle = if (showFolder && folderTitle != null) {
        stringResource(R.string.common_two_parts, pages, folderTitle)
    } else {
        pages
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .then(contextMenuModifier)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .then(
                if (selectionMode) Modifier.toggleable(
                    value = selected,
                    enabled = document.pageCount > 0,
                    role = Role.Checkbox,
                    onValueChange = { onClick() },
                ) else Modifier.clickable(onClick = onClick).semantics { this.selected = selected },
            )
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryWideCover(document = document, modifier = Modifier.width(40.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = shownDate,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(ModifiedColumnWidth).padding(start = 12.dp),
        )
        // Same 48 dp slot as the menu button, so the date column stays put in selection mode.
        if (selectionMode) Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Checkbox(checked = selected, onCheckedChange = null, enabled = document.pageCount > 0)
        } else DocumentMoreMenu(
            open = menuOpen,
            onOpenChange = { menuOpen = it },
            onOpen = onOpen,
            onRename = onRename,
            onMove = onMove,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun DocumentMoreMenu(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
) {
    Box {
        IconButton(onClick = { onOpenChange(true) }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.shared_more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ScanlyDropdownMenu(expanded = open, onDismissRequest = { onOpenChange(false) }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_wide_open)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                onClick = { onOpenChange(false); onOpen() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_card_presentation_rename)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = { onOpenChange(false); onRename() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_card_presentation_move_to_folder)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                onClick = { onOpenChange(false); onMove() },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_card_presentation_delete), color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { onOpenChange(false); onDelete() },
            )
        }
    }
}

@Composable
private fun LibraryWideCover(
    document: ScanDocument,
    modifier: Modifier = Modifier,
    displaySize: PreviewDisplaySize = PreviewDisplaySize.COMPACT,
    contentScale: ContentScale = ContentScale.Crop,
    cornerRadius: Dp = 6.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.aspectRatio(3f / 4f),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
    ) {
        CachedThumbnail(
            thumbnailPath = document.coverThumbnailPath,
            title = document.title,
            displaySize = displaySize,
            contentRevision = document.updatedAtMillis,
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            contentScale = contentScale,
            alignment = Alignment.TopCenter,
            placeholderIcon = {
                Text(
                    text = DocumentPresentationFormatter.initials(document.title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}
