package `in`.c1ph3rj.scanly.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.favoriteToolActions
import `in`.c1ph3rj.scanly.core.common.buildTitleSuggestionOptions
import `in`.c1ph3rj.scanly.domain.model.TitleSuggestionOption
import `in`.c1ph3rj.scanly.domain.usecase.ObserveNamingTemplatesUseCase
import `in`.c1ph3rj.scanly.domain.usecase.CreateDocumentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.CreateGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.DeleteDocumentUseCase
import `in`.c1ph3rj.scanly.domain.model.GroupTitleFormat
import `in`.c1ph3rj.scanly.domain.usecase.SuggestDocumentTitleUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SuggestGroupTitleUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ImportImagesUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveFavoriteToolIdsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveRecentDocumentsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveRecentGroupsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveShouldShowRatingPromptUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MarkRatingPromptShownUseCase
import `in`.c1ph3rj.scanly.domain.usecase.DismissRatingPromptUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MarkAppRatedUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

data class HomeUiState(
    val recentGroups: List<DocumentGroup> = emptyList(),
    val hasMoreGroups: Boolean = false,
    val recentDocuments: List<ScanDocument> = emptyList(),
    val isLoading: Boolean = false,
    val isImporting: Boolean = false,
    val importCurrent: Int = 0,
    val importTotal: Int = 0,
    val importStageLabel: String = "",
)

internal const val HOME_RECENT_GROUPS_MAX = 8
internal const val HOME_RECENT_DOCUMENTS_MAX = 8

/** Phone-width Home keeps its short launcher lists: three folders and four documents. */
internal fun HomeUiState.trimmedForCompactWidth(): HomeUiState = copy(
    recentGroups = recentGroups.take(3),
    hasMoreGroups = hasMoreGroups || recentGroups.size > 3,
    recentDocuments = recentDocuments.take(4),
)

sealed interface HomeEvent {
    data class OpenDocument(val documentId: String) : HomeEvent
    data class OpenGroup(val groupId: String) : HomeEvent
    data class ShowMessage(val message: String) : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeRecentGroupsUseCase: ObserveRecentGroupsUseCase,
    observeRecentDocumentsUseCase: ObserveRecentDocumentsUseCase,
    private val createDocumentUseCase: CreateDocumentUseCase,
    private val createGroupUseCase: CreateGroupUseCase,
    private val importImagesUseCase: ImportImagesUseCase,
    private val deleteDocumentUseCase: DeleteDocumentUseCase,
    private val suggestDocumentTitleUseCase: SuggestDocumentTitleUseCase,
    private val suggestGroupTitleUseCase: SuggestGroupTitleUseCase,
    private val observeShouldShowRatingPromptUseCase: ObserveShouldShowRatingPromptUseCase,
    private val markRatingPromptShownUseCase: MarkRatingPromptShownUseCase,
    private val dismissRatingPromptUseCase: DismissRatingPromptUseCase,
    private val markAppRatedUseCase: MarkAppRatedUseCase,
    observeNamingTemplatesUseCase: ObserveNamingTemplatesUseCase,
    observeFavoriteToolIdsUseCase: ObserveFavoriteToolIdsUseCase,
) : ViewModel() {

    private val _events = MutableSharedFlow<HomeEvent>()
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()
    private val importProgress = MutableStateFlow(ImportProgressSnapshot())

    private val ratingPromptPresentedInThisSession = MutableStateFlow(ratingPromptPresentedThisProcess)

    /**
     * True when the rating nudge is allowed and has not yet been presented in this process. The
     * screen waits a short moment on Home before presenting it.
     */
    val showRatingPrompt: StateFlow<Boolean> = combine(
        observeShouldShowRatingPromptUseCase(),
        ratingPromptPresentedInThisSession,
    ) { shouldShow, presented -> shouldShow && !presented }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    /** Called once the rating sheet is actually on screen. */
    fun onRatingPromptPresented() {
        ratingPromptPresentedThisProcess = true
        ratingPromptPresentedInThisSession.value = true
        viewModelScope.launch { markRatingPromptShownUseCase() }
    }

    /** "Not now" or swipe-away on the rating sheet. */
    fun onRatingPromptDismissed() {
        viewModelScope.launch { dismissRatingPromptUseCase() }
    }

    /** Any rating action on the sheet (the stars and the primary button share one path). */
    fun onRatingPromptRated() {
        viewModelScope.launch { markAppRatedUseCase() }
    }

    // Enough recents for a tablet's two-column layout; phones trim to the first few (see HomeScreen).
    val uiState: StateFlow<HomeUiState> = combine(
        observeRecentGroupsUseCase(limit = HOME_RECENT_GROUPS_MAX + 1),
        observeRecentDocumentsUseCase(limit = HOME_RECENT_DOCUMENTS_MAX),
        importProgress,
    ) { groups, docs, progress ->
        HomeUiState(
            recentGroups = groups.take(HOME_RECENT_GROUPS_MAX),
            hasMoreGroups = groups.size > HOME_RECENT_GROUPS_MAX,
            recentDocuments = docs,
            isLoading = false,
            isImporting = progress.active,
            importCurrent = progress.current,
            importTotal = progress.total,
            importStageLabel = progress.stageLabel,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        // Loading until Room's first emission, so Home never flashes its empty state.
        initialValue = HomeUiState(isLoading = true),
    )

    /**
     * The tools offered on Home; null until they are read. Started eagerly so that it is already
     * up to date when Home comes back from a tool (see [HomeRoute], which shows a steady copy).
     */
    val tools: StateFlow<List<ToolActionId>?> = observeFavoriteToolIdsUseCase()
        .map(::favoriteToolActions)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun createDocument(title: String, scanMode: ScanMode = ScanMode.DOCUMENT) {
        viewModelScope.launch {
            when (val result = createDocumentUseCase(title, scanMode = scanMode)) {
                is ScanlyResult.Success -> _events.emit(HomeEvent.OpenDocument(result.value))
                is ScanlyResult.Failure -> _events.emit(HomeEvent.ShowMessage(result.error.message))
            }
        }
    }

    /** "Suggest name" cycle: the default option first, so auto-fill uses it. */
    val titleSuggestionOptions: StateFlow<List<TitleSuggestionOption>> =
        observeNamingTemplatesUseCase()
            .map(::buildTitleSuggestionOptions)
            .stateIn(viewModelScope, SharingStarted.Eagerly, buildTitleSuggestionOptions(emptyList()))

    suspend fun suggestDocumentTitle(option: TitleSuggestionOption): String =
        suggestDocumentTitleUseCase(option)

    suspend fun suggestGroupTitle(format: GroupTitleFormat): String =
        suggestGroupTitleUseCase(format)

    fun createGroup(title: String) {
        viewModelScope.launch {
            when (val result = createGroupUseCase(title)) {
                is ScanlyResult.Success -> _events.emit(HomeEvent.OpenGroup(result.value))
                is ScanlyResult.Failure -> _events.emit(HomeEvent.ShowMessage(result.error.message))
            }
        }
    }

    fun importImagesAsDocument(imageUris: List<Uri>) {
        if (imageUris.isEmpty() || importProgress.value.active) {
            return
        }

        val cappedSelection = ImageImportSupport.capSelection(imageUris)
        val total = cappedSelection.items.size

        viewModelScope.launch {
            importProgress.value = ImportProgressSnapshot(
                active = true,
                current = 0,
                total = total,
                stageLabel = appString(R.string.document_detail_starting_import),
            )
            try {
                when (val createResult = createDocumentUseCase.createImported()) {
                    is ScanlyResult.Success -> {
                        when (
                            val importResult = importImagesUseCase(
                                documentId = createResult.value,
                                imageUris = cappedSelection.items,
                                onProgress = { progress ->
                                    importProgress.value = ImportProgressSnapshot(
                                        active = true,
                                        current = progress.currentIndex,
                                        total = progress.totalCount,
                                        stageLabel = progress.stageLabel,
                                    )
                                },
                            )
                        ) {
                            is ScanlyResult.Success -> {
                                _events.emit(HomeEvent.OpenDocument(createResult.value))
                                _events.emit(
                                    HomeEvent.ShowMessage(
                                        ImageImportSupport.importResultMessage(
                                            importedCount = importResult.value.importedCount,
                                            truncated = cappedSelection.truncated,
                                            skippedCount = importResult.value.skippedCount,
                                        ),
                                    ),
                                )
                            }

                            is ScanlyResult.Failure -> {
                                // No page was saved, so drop the empty "Imported" document.
                                deleteDocumentUseCase(createResult.value)
                                _events.emit(HomeEvent.ShowMessage(importResult.error.message))
                            }
                        }
                    }

                    is ScanlyResult.Failure -> {
                        _events.emit(HomeEvent.ShowMessage(createResult.error.message))
                    }
                }
            } finally {
                importProgress.value = ImportProgressSnapshot()
            }
        }
    }
}

/** Process-wide: the rating nudge is shown at most once per app process. */
private var ratingPromptPresentedThisProcess = false

private data class ImportProgressSnapshot(
    val active: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val stageLabel: String = "",
)
