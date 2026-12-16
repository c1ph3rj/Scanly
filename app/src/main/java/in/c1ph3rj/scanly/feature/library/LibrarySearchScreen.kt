package `in`.c1ph3rj.scanly.feature.library

import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.feature.components.PagePreview
import `in`.c1ph3rj.scanly.core.ui.WindowWidthClass
import `in`.c1ph3rj.scanly.feature.components.accentFilterChipColors
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.ripple
import androidx.compose.ui.platform.LocalDensity
import `in`.c1ph3rj.scanly.domain.search.SearchQuery
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.draw.clip
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.SuggestionChip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.PreviewDisplaySize
import `in`.c1ph3rj.scanly.core.ui.ScanlyTestTags
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.DocumentKind
import `in`.c1ph3rj.scanly.domain.model.DocumentTag
import `in`.c1ph3rj.scanly.domain.model.DocumentSearchResult
import `in`.c1ph3rj.scanly.domain.model.FolderSearchResult
import `in`.c1ph3rj.scanly.domain.model.MatchTier
import `in`.c1ph3rj.scanly.domain.model.PageTextHit
import `in`.c1ph3rj.scanly.domain.model.SearchFilters
import `in`.c1ph3rj.scanly.domain.search.Completion
import `in`.c1ph3rj.scanly.domain.search.SearchCompletion
import `in`.c1ph3rj.scanly.domain.model.SearchScope
import `in`.c1ph3rj.scanly.feature.components.DocumentThumbnail
import `in`.c1ph3rj.scanly.feature.components.LibraryFolderArt
import `in`.c1ph3rj.scanly.feature.components.LibraryIconButton
import `in`.c1ph3rj.scanly.feature.components.LibraryListItem
import `in`.c1ph3rj.scanly.feature.components.formatGroupCardMeta
import `in`.c1ph3rj.scanly.feature.components.toRelativeDate
import `in`.c1ph3rj.scanly.feature.text.matchHighlightStyle
import `in`.c1ph3rj.scanly.feature.text.toAnnotatedString
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource
import `in`.c1ph3rj.scanly.core.common.appPluralString
import androidx.compose.ui.res.pluralStringResource

@Composable
fun LibrarySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    placeholder: String = stringResource(R.string.home_search_names_and_text_in),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    // Typing keeps the field's own cursor and IME composition; a query set from outside (a
    // completion, a recent search) puts the cursor at its end, so typing carries on there.
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    val fieldValue = if (field.text == query) field else TextFieldValue(query, TextRange(query.length))
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth().testTag(ScanlyTestTags.SEARCH_FIELD),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 18.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { value ->
                        field = value
                        if (value.text != query) onQueryChange(value.text)
                    },
                    modifier = inputModifier
                        .fillMaxWidth()
                        .semantics { contentDescription = placeholder },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    singleLine = true,
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                )
            }
            if (query.isNotEmpty()) {
                LibraryIconButton(onClear, Icons.Filled.Clear, stringResource(R.string.library_search_clear_search))
            }
        }
    }
}

@Composable
fun LibrarySearchRoute(
    onBack: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenPageText: (documentId: String, pageIndex: Int, query: String, pageId: String) -> Unit,
    viewModel: LibrarySearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val completions by viewModel.completions.collectAsStateWithLifecycle()
    LibrarySearchScreen(
        uiState = uiState,
        query = query,
        completions = completions.completions.takeIf { completions.query == query }.orEmpty(),
        onBack = onBack,
        onOpenDocument = onOpenDocument,
        onOpenGroup = onOpenGroup,
        onOpenPageText = onOpenPageText,
        onQueryChange = viewModel::setQuery,
        onClear = viewModel::clearQuery,
        onScopeChange = viewModel::setScope,
        onKindChange = viewModel::setKindFilter,
        onFiltersChange = viewModel::setFilters,
        onQuerySubmitted = viewModel::rememberCurrentQuery,
        onRemoveRecent = viewModel::removeRecentSearch,
        onClearRecent = viewModel::clearRecentSearches,
        previewPage = { pageId ->
            remember(viewModel, pageId) { viewModel.observePreviewPage(pageId) }
                .collectAsStateWithLifecycle(initialValue = null).value
        },
    )
}

@Composable
fun LibrarySearchScreen(
    uiState: LibrarySearchUiState,
    onBack: () -> Unit,
    query: String = uiState.query,
    /** Words finishing the one being typed; shown under the field while it has focus. */
    completions: List<Completion> = emptyList(),
    onOpenDocument: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenPageText: (documentId: String, pageIndex: Int, query: String, pageId: String) -> Unit,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onScopeChange: (SearchScope) -> Unit,
    onKindChange: (DocumentKind?) -> Unit,
    onFiltersChange: (SearchFilters) -> Unit = {},
    onQuerySubmitted: () -> Unit = {},
    onRemoveRecent: (String) -> Unit = {},
    onClearRecent: () -> Unit = {},
    previewPage: @Composable (String) -> ScanPage? = { null },
) {
    val window = rememberWindowSizeInfo()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Focus (and raise the keyboard) only on first entry with an empty box. Returning from a
    // result re-enters composition, and re-focusing then would pop the keyboard over the results.
    var initialFocusDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialFocusDone && query.isEmpty()) focusRequester.requestFocus()
        initialFocusDone = true
    }
    val results = uiState.results
    val listState = rememberLazyListState()
    var focusedDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedPageId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val focusedDocument = remember(results, focusedDocumentId, focusedQuery, query) {
        if (focusedQuery != query || results.query != uiState.query) null else
            sequenceOf(results.textMatches, results.nameMatches, results.closeMatches)
                .flatten().firstOrNull { it.document.id == focusedDocumentId }
    }
    val focusedHit = focusedDocument?.pageHits?.firstOrNull { it.pageId == focusedPageId }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var fieldFocused by remember { mutableStateOf(false) }
    val openDocument: (String) -> Unit = { focusManager.clearFocus(); onQuerySubmitted(); onOpenDocument(it) }
    val openPage: (PageTextHit) -> Unit = { hit ->
        focusManager.clearFocus()
        onQuerySubmitted()
        // A close match has none of the typed words; hand the similar ones over so the page
        // opens with what actually matched highlighted.
        val pageQuery = when (hit.tier) {
            MatchTier.CLOSE -> (listOf(uiState.query) + results.closeTerms).joinToString(" ")
            MatchTier.OCR_VARIANT -> (listOf(uiState.query) + hit.snippet.highlightedParts).distinct().joinToString(" ")
            else -> uiState.query
        }
        onOpenPageText(hit.documentId, hit.pageIndex, pageQuery, hit.pageId)
    }

    if (showFilters) {
        SearchFiltersSheet(
            filters = uiState.filters,
            availableKinds = uiState.availableKinds,
            kindCounts = uiState.kindCounts,
            folders = uiState.folders,
            resultCount = results.documentCount + results.folders.size,
            hasQuery = !SearchQuery.parse(uiState.query).isBlank,
            searching = !results.isTextSearchComplete,
            showsResults = uiState.isSearchActive,
            onFiltersChange = onFiltersChange,
            onDismiss = { showFilters = false },
            tags = uiState.tags,
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag(ScanlyTestTags.SEARCH_SCREEN).imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .statusBarsPadding(),
            ) {
                // Field and filters share the results' centred column on wide windows.
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = window.contentMaxWidth)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = window.horizontalPadding, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LibraryIconButton(onBack, Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.zoomable_image_back))
                        Spacer(Modifier.width(4.dp))
                        LibrarySearchBar(
                            query = query,
                            onQueryChange = onQueryChange,
                            onClear = onClear,
                            modifier = Modifier.weight(1f),
                            inputModifier = Modifier
                                .focusRequester(focusRequester)
                                .onFocusChanged { fieldFocused = it.isFocused }
                                .testTag(ScanlyTestTags.SEARCH_INPUT),
                            onSearch = { focusManager.clearFocus(); onQuerySubmitted() },
                        )
                    }
                    val typedWord = SearchCompletion.typedWord(query)
                    if (fieldFocused && typedWord != null && completions.isNotEmpty()) {
                        CompletionRow(
                            completions = completions,
                            onPick = { word -> onQueryChange(SearchCompletion.apply(query, typedWord, word)) },
                            horizontalPadding = window.horizontalPadding,
                        )
                    }
                    SearchFilterRow(
                        scope = uiState.scope,
                        filters = uiState.filters,
                        folders = uiState.folders,
                        tags = uiState.tags,
                        onScopeChange = onScopeChange,
                        onOpenFilters = { focusManager.clearFocus(); showFilters = true },
                        onFiltersChange = onFiltersChange,
                        horizontalPadding = window.horizontalPadding,
                    )
                }
                Box(Modifier.fillMaxWidth().height(2.dp)) {
                    if (uiState.isSearchActive && !results.isTextSearchComplete) {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
                    } else {
                        HorizontalDivider(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val split = window.widthClass == WindowWidthClass.Expanded && !window.isHeightConstrained &&
                maxWidth >= 720.dp && LocalDensity.current.fontScale < 1.6f && uiState.isSearchActive
            val selectDocument: (String) -> Unit = { id ->
                if (split) {
                    focusManager.clearFocus()
                    focusedDocumentId = id
                    focusedPageId = null
                    focusedQuery = query
                } else openDocument(id)
            }
            val selectHit: (PageTextHit) -> Unit = { hit ->
                if (split) {
                    focusManager.clearFocus()
                    focusedDocumentId = hit.documentId
                    focusedPageId = hit.pageId
                    focusedQuery = query
                } else openPage(hit)
            }
            val previewWidth = if (maxWidth >= 1020.dp) 356.dp else 292.dp
            Row(Modifier.widthIn(max = if (split) 1240.dp else window.contentMaxWidth).fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(
                        start = window.horizontalPadding,
                        end = window.horizontalPadding,
                        top = 16.dp,
                        bottom = 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        uiState.isLoading -> Unit
                        !uiState.isSearchActive -> item(key = "landing") {
                            SearchLanding(
                                uiState = uiState,
                                onRecent = { recent -> onQueryChange(recent); focusManager.clearFocus() },
                                onRemoveRecent = onRemoveRecent,
                                onClearRecent = onClearRecent,
                                onBrowseKind = { kind -> focusManager.clearFocus(); onKindChange(kind) },
                            )
                        }
                        results.isEmpty && results.isTextSearchComplete -> item(key = "empty") {
                            NoResultsCard(
                                query = uiState.query,
                                onResetFilters = if (uiState.filters.narrows) ({ onFiltersChange(SearchFilters()) }) else null,
                                stillReading = uiState.isIndexing && uiState.scope != SearchScope.NAMES,
                                suggestion = uiState.suggestion,
                                onApplySuggestion = onQueryChange,
                            )
                        }
                        else -> {
                            item(key = "summary") {
                                ResultSummary(uiState, Modifier.animateItem())
                            }
                            if (uiState.isIndexing && uiState.scope != SearchScope.NAMES) {
                                item(key = "indexing") {
                                    IndexingNotice(uiState.indexProgress?.pendingPages ?: 0, Modifier.animateItem())
                                }
                            }
                            if (results.textMatches.isNotEmpty() && results.nameMatches.isNotEmpty()) {
                                item(key = "text_heading") {
                                    ResultSectionTitle(stringResource(R.string.library_search_found_in_pages), Modifier.animateItem())
                                }
                            }
                            results.textMatches.forEach { result ->
                                // Same key as in the names section, so a document that turns out to
                                // match inside its pages visibly slides up rather than popping in.
                                item(key = "doc_${result.document.id}") {
                                    TextResultCard(
                                        result = result,
                                        onOpenDocument = { selectDocument(result.document.id) },
                                        onOpenPage = selectHit,
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                            if (results.nameMatches.isNotEmpty()) {
                                item(key = "name_heading") {
                                    ResultSectionTitle(
                                        when {
                                            uiState.isBrowsing -> browseTitle(uiState.filters)
                                            results.textMatches.isEmpty() -> stringResource(R.string.library_documents)
                                            else -> stringResource(R.string.library_search_matching_names)
                                        },
                                        Modifier.animateItem().padding(top = if (results.textMatches.isEmpty()) 0.dp else 8.dp),
                                    )
                                }
                                itemsIndexed(results.nameMatches, key = { _, result -> "doc_${result.document.id}" }) { index, result ->
                                    LibraryListItem(
                                        first = index == 0,
                                        last = index == results.nameMatches.lastIndex,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        NameResultRow(result, onOpen = { selectDocument(result.document.id) })
                                    }
                                }
                            }
                            if (results.closeMatches.isNotEmpty()) {
                                val hasExactResults = results.textMatches.isNotEmpty() || results.nameMatches.isNotEmpty()
                                item(key = "close_heading") {
                                    CloseMatchesHeading(
                                        closeTerms = results.closeTerms,
                                        modifier = Modifier.animateItem().padding(top = if (hasExactResults) 8.dp else 0.dp),
                                    )
                                }
                                results.closeMatches.forEach { result ->
                                    item(key = "doc_${result.document.id}") {
                                        TextResultCard(
                                            result = result,
                                            onOpenDocument = { selectDocument(result.document.id) },
                                            onOpenPage = selectHit,
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                            if (results.folders.isNotEmpty()) {
                                item(key = "folder_heading") {
                                    ResultSectionTitle(stringResource(R.string.library_folders), Modifier.animateItem().padding(top = 8.dp))
                                }
                                itemsIndexed(results.folders, key = { _, folder -> "folder_${folder.group.id}" }) { index, folder ->
                                    LibraryListItem(
                                        first = index == 0,
                                        last = index == results.folders.lastIndex,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        FolderResultRow(folder, onOpen = { focusManager.clearFocus(); onOpenGroup(folder.group.id) })
                                    }
                                }
                            }
                            item(key = "privacy") {
                                PrivacyFootnote(Modifier.animateItem())
                            }
                        }
                    }
                }
                if (split) {
                    VerticalDivider()
                    SearchResultPreview(
                        result = focusedDocument?.takeIf { focusedPageId == null || focusedHit != null },
                        hit = focusedHit,
                        page = focusedHit?.let { previewPage(it.pageId) },
                        onSelectHit = selectHit,
                        onOpen = {
                            if (focusedHit != null) openPage(focusedHit)
                            else focusedDocument?.let { openDocument(it.document.id) }
                        },
                        modifier = Modifier.width(previewWidth).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultPreview(
    result: DocumentSearchResult?,
    hit: PageTextHit?,
    page: ScanPage?,
    onSelectHit: (PageTextHit) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier,
) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        if (result == null) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.library_wide_no_selection_title), textAlign = TextAlign.Center)
            }
        } else {
            val document = result.document
            val index = result.pageHits.indexOf(hit)
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    document.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hit != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { result.pageHits.getOrNull(index - 1)?.let(onSelectHit) },
                            enabled = index > 0,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.onboarding_previous_page))
                        }
                        Text(
                            stringResource(R.string.document_detail_page_of, hit.pageIndex + 1, document.pageCount),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                        )
                        IconButton(
                            onClick = { result.pageHits.getOrNull(index + 1)?.let(onSelectHit) },
                            enabled = index < result.pageHits.lastIndex,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.sign_editor_next_page))
                        }
                    }
                }
                val previewModifier = Modifier.weight(1f).fillMaxWidth()
                val highlightStyle = matchHighlightStyle()
                if (hit == null) {
                    DocumentThumbnail(
                        thumbnailPath = document.coverThumbnailPath,
                        title = document.title,
                        contentRevision = document.updatedAtMillis,
                        displaySize = PreviewDisplaySize.DETAIL,
                        modifier = previewModifier,
                        minHeight = 0.dp,
                        aspectRatio = null,
                    )
                } else if (page != null) {
                    PagePreview(page, PreviewDisplaySize.DETAIL, previewModifier, minHeight = 0.dp)
                } else {
                    Box(previewModifier, contentAlignment = Alignment.Center) {
                        Text(hit.snippet.toAnnotatedString(highlightStyle), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (hit != null && page != null) Text(
                    hit.snippet.toAnnotatedString(highlightStyle),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Button(
                    onClick = onOpen,
                    enabled = hit == null || page != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(
                        if (hit == null) R.string.library_search_open_document else R.string.library_wide_open,
                    ))
                }
            }
        }
    }
}

@Composable
private fun SearchFilterRow(
    scope: SearchScope,
    filters: SearchFilters,
    folders: List<DocumentGroup>,
    tags: List<DocumentTag>,
    onScopeChange: (SearchScope) -> Unit,
    onOpenFilters: () -> Unit,
    onFiltersChange: (SearchFilters) -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp,
) {
    val active = filters.activeCount
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = horizontalPadding, end = horizontalPadding, top = 6.dp,
            bottom = if (active == 0) 6.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SearchScope.entries.forEach { option ->
                val selected = option == scope
                val colors = MaterialTheme.colorScheme
                val interactionSource = remember { MutableInteractionSource() }
                // 48 dp hit area, but the ripple is drawn only on the visible pill.
                Box(
                    Modifier.heightIn(min = 48.dp).selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onScopeChange(option) },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) colors.primaryContainer else Color.Transparent)
                            .indication(interactionSource, ripple())
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
            }
        }
        FilterChip(
            selected = active > 0,
            onClick = onOpenFilters,
            label = { Text(if (active > 0) stringResource(R.string.library_search_filters, active) else stringResource(R.string.filter_picker_filters)) },
            leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, Modifier.size(18.dp)) },
            shape = CircleShape,
            colors = accentFilterChipColors(),
            modifier = Modifier.semantics {
                contentDescription = if (active > 0) appString(R.string.library_search_filters_on, active) else appString(R.string.filter_picker_filters)
            },
        )
    }
    if (active > 0) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActiveFilterChips(filters = filters, folders = folders, onFiltersChange = onFiltersChange, tags = tags)
        }
    }
}

/** Words finishing the one being typed, each with how many documents contain it. */
@Composable
private fun CompletionRow(
    completions: List<Completion>,
    onPick: (String) -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = horizontalPadding, end = horizontalPadding, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        completions.forEach { completion ->
            val count = completion.documentCount
            SuggestionChip(
                onClick = { onPick(completion.word) },
                label = {
                    Text(
                        if (count != null) "${completion.word}  ·  $count" else completion.word,
                        maxLines = 1,
                    )
                },
                shape = CircleShape,
                modifier = Modifier.semantics {
                    contentDescription = buildString {
                        append(appString(R.string.library_search_complete_to)).append(completion.word)
                        if (count != null) append(appPluralString(R.plurals.library_search_in_documents, count, count))
                    }
                },
            )
        }
    }
}

/** Heading for browsing without a query: the type's plural when only a type is chosen. */
private fun browseTitle(filters: SearchFilters): String {
    val onlyKind = filters.kind != null && !filters.copy(kind = null).narrows
    return if (onlyKind) filters.kind.pluralLabel() else appString(R.string.library_documents)
}

@Composable
private fun ResultSummary(uiState: LibrarySearchUiState, modifier: Modifier = Modifier) {
    val results = uiState.results
    val documents = results.documentCount
    val text = when {
        results.totalTextMatches > 0 -> {
            val matches = results.totalTextMatches
            val inDocs = results.textMatches.size
            stringResource(
                R.string.library_search_matches_in_documents,
                pluralStringResource(R.plurals.common_matches, matches, matches),
                pluralStringResource(R.plurals.common_documents, inDocs, inDocs),
            ) +
                if (results.nameMatches.isNotEmpty()) stringResource(R.string.library_search_by_name, results.nameMatches.size) else ""
        }
        results.textMatches.isEmpty() && results.nameMatches.isEmpty() && results.closeMatches.isNotEmpty() -> {
            val close = results.closeMatches.size
            pluralStringResource(R.plurals.library_search_no_exact_matches, close, close)
        }
        documents > 0 -> pluralStringResource(R.plurals.common_documents, documents, documents)
        results.folders.isNotEmpty() -> pluralStringResource(R.plurals.common_folders, results.folders.size, results.folders.size)
        else -> stringResource(R.string.library_search_searching_text_in_pages)
    }
    Text(
        text = text,
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Heads the near-miss results and says which words of the user's pages they matched. */
@Composable
private fun CloseMatchesHeading(closeTerms: List<String>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ResultSectionTitle(stringResource(R.string.library_search_close_matches))
        if (closeTerms.isNotEmpty()) {
            Text(
                text = stringResource(R.string.library_search_similar_words) + closeTerms.joinToString(", ") { "“$it”" },
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ResultSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun TextResultCard(
    result: DocumentSearchResult,
    onOpenDocument: () -> Unit,
    onOpenPage: (PageTextHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val highlight = matchHighlightStyle()
    var expanded by rememberSaveable(result.document.id) { mutableStateOf(false) }
    val visibleHits = if (expanded) result.pageHits else result.pageHits.take(COLLAPSED_PAGE_HITS)
    val hiddenPages = result.pageHits.size - COLLAPSED_PAGE_HITS

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.animateContentSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.library_search_open_document), onClick = onOpenDocument)
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ResultThumbnail(result, Modifier.width(52.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = result.title.toAnnotatedString(highlight),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = resultMeta(result),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Column {
                visibleHits.forEach { hit ->
                    SnippetRow(hit, onClick = { onOpenPage(hit) })
                }
            }
            if (hiddenPages > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                ) {
                    Text(
                        if (expanded) {
                            stringResource(R.string.library_search_show_fewer_pages)
                        } else {
                            pluralStringResource(R.plurals.library_search_show_more_pages, hiddenPages, hiddenPages)
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SnippetRow(hit: PageTextHit, onClick: () -> Unit) {
    val highlight = matchHighlightStyle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.library_search_show_page_text), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.trash_use_cases_page, hit.pageIndex + 1),
            modifier = Modifier.width(52.dp).padding(top = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = hit.snippet.toAnnotatedString(highlight),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            // Say why a page without the typed word showed up.
            val matched = hit.snippet.highlightedParts.firstOrNull()
            val reason = when (hit.tier) {
                MatchTier.OCR_VARIANT -> matched?.let { stringResource(R.string.library_search_scanned_as, it) }
                MatchTier.TRANSLITERATED -> matched?.let { stringResource(R.string.library_search_matched, it) }
                else -> null
            }
            if (reason != null) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NameResultRow(result: DocumentSearchResult, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ResultThumbnail(result, Modifier.width(44.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = result.title.toAnnotatedString(matchHighlightStyle()),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = resultMeta(result),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultThumbnail(result: DocumentSearchResult, modifier: Modifier) {
    DocumentThumbnail(
        thumbnailPath = result.document.coverThumbnailPath,
        title = result.document.title,
        contentRevision = result.document.updatedAtMillis,
        displaySize = PreviewDisplaySize.COMPACT,
        modifier = modifier,
        minHeight = 0.dp,
    )
}

@Composable
private fun FolderResultRow(
    folder: FolderSearchResult,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LibraryFolderArt(folder.group, Modifier.size(width = 48.dp, height = 48.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = folder.title.toAnnotatedString(matchHighlightStyle()),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.library_search_folder) + formatGroupCardMeta(folder.group.documentCount, folder.group.totalPageCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IndexingNotice(pendingPages: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
                text = pluralStringResource(R.plurals.library_search_still_reading, pendingPages, pendingPages),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/**
 * What the search screen shows before anything is typed: recent searches, one-tap
 * browsing by document type, and short tips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchLanding(
    uiState: LibrarySearchUiState,
    onRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onBrowseKind: (DocumentKind) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (uiState.recentSearches.isNotEmpty()) {
            LandingSection(
                title = stringResource(R.string.library_search_recent),
                action = { TextButton(onClick = onClearRecent) { Text(stringResource(R.string.document_split_clear)) } },
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.recentSearches.forEach { recent ->
                        RecentSearchPill(
                            text = recent,
                            onSearch = { onRecent(recent) },
                            onRemove = { onRemoveRecent(recent) },
                        )
                    }
                }
            }
        }

        if (uiState.kindCounts.isNotEmpty()) {
            LandingSection(title = stringResource(R.string.library_search_browse_by_type)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.kindCounts.entries.sortedBy { it.key.ordinal }.forEach { (kind, count) ->
                        AssistChip(
                            onClick = { onBrowseKind(kind) },
                            label = { Text("${kind.pluralLabel()} · $count") },
                            leadingIcon = {
                                Icon(kind.icon(), contentDescription = null, Modifier.size(18.dp))
                            },
                            shape = CircleShape,
                        )
                    }
                }
            }
        }

        if (uiState.hasLibrary) {
            LandingSection(title = stringResource(R.string.library_search_search_tips)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        SearchTip(Icons.AutoMirrored.Outlined.ShortText, stringResource(R.string.library_search_type_part_of_a_word), stringResource(R.string.library_search_lea_finds_lease_and_leasing))
                        SearchTip(Icons.Outlined.FormatQuote, stringResource(R.string.library_search_use_quotes_for_a_phrase), stringResource(R.string.library_search_security_deposit_in_that_order))
                        SearchTip(Icons.Outlined.Spellcheck, stringResource(R.string.library_search_small_typos_are_fine), stringResource(R.string.library_search_you_ll_get_the_closest))
                        SearchTip(Icons.Outlined.Block, stringResource(R.string.library_search_leave_a_word_out), stringResource(R.string.library_search_lease_draft_skips_anything_that))
                        SearchTip(Icons.AutoMirrored.Outlined.AltRoute, stringResource(R.string.library_search_either_word), stringResource(R.string.library_search_rent_or_lease_finds_pages))
                    }
                }
            }
        }

        PrivacyFootnote()
    }
}

@Composable
private fun LandingSection(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            action?.invoke()
        }
        content()
    }
}

@Composable
private fun SearchTip(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, example: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun DocumentKind.pluralLabel(): String = "${label}s"

internal fun DocumentKind.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    DocumentKind.INVOICE -> Icons.Outlined.RequestQuote
    DocumentKind.RECEIPT -> Icons.AutoMirrored.Outlined.ReceiptLong
    DocumentKind.CONTRACT -> Icons.Outlined.Gavel
    DocumentKind.STATEMENT -> Icons.Outlined.AccountBalance
    DocumentKind.LETTER -> Icons.Outlined.MailOutline
    DocumentKind.CERTIFICATE -> Icons.Outlined.WorkspacePremium
    DocumentKind.ID_DOCUMENT -> Icons.Outlined.Badge
    DocumentKind.FORM -> Icons.AutoMirrored.Outlined.Assignment
    DocumentKind.RESUME -> Icons.Outlined.Person
}

@Composable
fun NoResultsCard(
    query: String,
    onResetFilters: (() -> Unit)? = null,
    stillReading: Boolean = false,
    suggestion: String? = null,
    onApplySuggestion: (String) -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onResetFilters == null && `in`.c1ph3rj.scanly.feature.pip.LocalPipPreferences.current.enabled) {
                `in`.c1ph3rj.scanly.feature.pip.PipSays(
                    line = if (stillReading) {
                        `in`.c1ph3rj.scanly.feature.pip.PipLines.SEARCH_STILL_READING
                    } else {
                        `in`.c1ph3rj.scanly.feature.pip.PipLines.searchNoResults(query)
                    },
                    mood = if (stillReading) {
                        `in`.c1ph3rj.scanly.feature.pip.PipMood.TALK
                    } else {
                        `in`.c1ph3rj.scanly.feature.pip.PipMood.DIZZY
                    },
                    size = 80.dp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.library_search_no_results_found),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            if (onResetFilters != null) {
                FilledTonalButton(onClick = onResetFilters) { Text(stringResource(R.string.search_clear_filters)) }
            } else Text(
                text = stringResource(R.string.library_search_nothing_matches_try_fewer_words, query.trim()),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (suggestion != null) {
                FilledTonalButton(
                    onClick = { onApplySuggestion(suggestion) },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.library_search_search_for_instead, suggestion))
                }
            }
            if (stillReading) {
                Text(
                    text = stringResource(R.string.library_search_some_pages_are_still_being),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PrivacyFootnote(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.library_search_text_is_read_on_this),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun resultMeta(result: DocumentSearchResult): String = listOfNotNull(
    // Say why a document matched when it was through a tag, not its name.
    result.matchedTags.takeIf { it.isNotEmpty() }
        ?.let { appString(R.string.tags_search_filter_chip, it.joinToString(", ")) },
    result.kind?.label,
    result.folderTitle,
    when {
        result.textMatchCount > 0 -> appPluralString(R.plurals.common_matches, result.textMatchCount, result.textMatchCount)
        else -> appPluralString(R.plurals.common_pages, result.document.pageCount, result.document.pageCount)
    },
    result.document.updatedAtMillis.toRelativeDate().takeIf { result.textMatchCount == 0 },
).joinToString(" · ")

private const val COLLAPSED_PAGE_HITS = 3

/**
 * A recent search: tapping the text searches again, the × removes it. Two separate touch targets,
 * each with its ripple clipped to its own shape, inside one 44dp outlined pill.
 */
@Composable
private fun RecentSearchPill(
    text: String,
    onSearch: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.library_search_search_again), onClick = onSearch)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.History,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.library_search_remove_from_recent_searches, text),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
