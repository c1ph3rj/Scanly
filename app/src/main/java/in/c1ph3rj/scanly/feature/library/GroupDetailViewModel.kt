package `in`.c1ph3rj.scanly.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.ExportDestination
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.model.ShareArtifact
import `in`.c1ph3rj.scanly.core.common.buildTitleSuggestionOptions
import `in`.c1ph3rj.scanly.domain.model.TitleSuggestionOption
import `in`.c1ph3rj.scanly.domain.usecase.ObserveNamingTemplatesUseCase
import `in`.c1ph3rj.scanly.domain.usecase.CreateDocumentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SuggestDocumentTitleUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MoveGroupToTrashUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ExportGroupPdfUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ExportGroupZippedPdfsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveGroupDocumentsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveUngroupedDocumentsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.PrepareGroupPdfShareUseCase
import `in`.c1ph3rj.scanly.domain.usecase.PrepareGroupZippedPdfsShareUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveExportDestinationUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ReadTextForSearchablePdfUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RecordPositiveMomentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RenameGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SetDocumentGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SaveExportArtifactUseCase
import kotlinx.coroutines.Job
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

data class GroupDetailUiState(
    val group: DocumentGroup? = null,
    val documents: List<ScanDocument> = emptyList(),
    val ungroupedDocuments: List<ScanDocument> = emptyList(),
    val exportProgress: ExportProgress? = null,
    val isLoading: Boolean = true,
)

data class ExportProgress(
    val current: Int,
    val total: Int,
    val label: String,
)

sealed interface GroupDetailEvent {
    data class ShareFiles(val artifact: ShareArtifact) : GroupDetailEvent
    data class ShowMessage(val message: String) : GroupDetailEvent
    data class OpenDocument(val documentId: String) : GroupDetailEvent
    data object GroupDeleted : GroupDetailEvent
}

@HiltViewModel
class GroupDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeGroupUseCase: ObserveGroupUseCase,
    observeGroupDocumentsUseCase: ObserveGroupDocumentsUseCase,
    observeUngroupedDocumentsUseCase: ObserveUngroupedDocumentsUseCase,
    private val renameGroupUseCase: RenameGroupUseCase,
    private val moveGroupToTrashUseCase: MoveGroupToTrashUseCase,
    private val setDocumentGroupUseCase: SetDocumentGroupUseCase,
    private val createDocumentUseCase: CreateDocumentUseCase,
    private val exportGroupPdfUseCase: ExportGroupPdfUseCase,
    private val exportGroupZippedPdfsUseCase: ExportGroupZippedPdfsUseCase,
    private val saveExportArtifactUseCase: SaveExportArtifactUseCase,
    private val prepareGroupPdfShareUseCase: PrepareGroupPdfShareUseCase,
    private val prepareGroupZippedPdfsShareUseCase: PrepareGroupZippedPdfsShareUseCase,
    private val suggestDocumentTitleUseCase: SuggestDocumentTitleUseCase,
    private val recordPositiveMomentUseCase: RecordPositiveMomentUseCase,
    observeNamingTemplatesUseCase: ObserveNamingTemplatesUseCase,
    private val readTextForSearchablePdfUseCase: ReadTextForSearchablePdfUseCase,
    observeExportDestinationUseCase: ObserveExportDestinationUseCase,
) : ViewModel() {

    val groupId: String = checkNotNull(savedStateHandle["groupId"])

    private val _exportProgress = MutableStateFlow<ExportProgress?>(null)
    private val _events = MutableSharedFlow<GroupDetailEvent>()
    val events: SharedFlow<GroupDetailEvent> = _events.asSharedFlow()

    val exportDestination: StateFlow<ExportDestination?> = observeExportDestinationUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private var exportJob: Job? = null

    // In-flight guards so a fast double-tap can't delete the folder or create a document twice.
    private var isDeleting = false
    private var isCreatingDocument = false

    val uiState: StateFlow<GroupDetailUiState> = combine(
        observeGroupUseCase(groupId),
        observeGroupDocumentsUseCase(groupId),
        observeUngroupedDocumentsUseCase(),
        _exportProgress,
    ) { group, documents, ungrouped, progress ->
        GroupDetailUiState(
            group = group,
            documents = documents,
            ungroupedDocuments = ungrouped,
            exportProgress = progress,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroupDetailUiState(),
    )

    fun renameGroup(title: String) {
        viewModelScope.launch {
            when (val result = renameGroupUseCase(groupId, title)) {
                is ScanlyResult.Success -> _events.emit(GroupDetailEvent.ShowMessage(appString(R.string.group_detail_folder_renamed)))
                is ScanlyResult.Failure -> _events.emit(GroupDetailEvent.ShowMessage(result.error.message))
            }
        }
    }

    fun deleteGroup(includeDocuments: Boolean) {
        if (isDeleting) return
        isDeleting = true
        viewModelScope.launch {
            val title = uiState.value.group?.title ?: appString(R.string.home_folder)
            when (val result = moveGroupToTrashUseCase(groupId, title, includeDocuments)) {
                // Stay latched on success: the folder is gone and the screen is about to close.
                is ScanlyResult.Success -> _events.emit(GroupDetailEvent.GroupDeleted)
                is ScanlyResult.Failure -> {
                    isDeleting = false
                    _events.emit(GroupDetailEvent.ShowMessage(result.error.message))
                }
            }
        }
    }

    fun createDocumentInGroup(title: String) {
        if (isCreatingDocument) return
        isCreatingDocument = true
        viewModelScope.launch {
            try {
                when (val result = createDocumentUseCase(title, groupId)) {
                    is ScanlyResult.Success -> _events.emit(GroupDetailEvent.OpenDocument(result.value))
                    is ScanlyResult.Failure -> _events.emit(GroupDetailEvent.ShowMessage(result.error.message))
                }
            } finally {
                isCreatingDocument = false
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

    /** Move one or more ungrouped documents into this folder. */
    fun addDocumentsToGroup(documentIds: Collection<String>) {
        if (documentIds.isEmpty()) return
        viewModelScope.launch {
            var successCount = 0
            var lastError: String? = null
            for (documentId in documentIds) {
                when (val result = setDocumentGroupUseCase(documentId, groupId)) {
                    is ScanlyResult.Success -> successCount++
                    is ScanlyResult.Failure -> lastError = result.error.message
                }
            }
            when {
                lastError != null && successCount == 0 ->
                    _events.emit(GroupDetailEvent.ShowMessage(lastError))
                lastError != null ->
                    _events.emit(
                        GroupDetailEvent.ShowMessage(
                            appString(R.string.group_detail_added_of_documents, successCount, documentIds.size, lastError),
                        ),
                    )
                successCount == 1 ->
                    _events.emit(GroupDetailEvent.ShowMessage(appString(R.string.group_detail_added_1_document_to_folder)))
                successCount > 1 ->
                    _events.emit(GroupDetailEvent.ShowMessage(appString(R.string.group_detail_added_documents_to_folder, successCount)))
            }
        }
    }

    fun removeDocumentFromGroup(documentId: String) {
        viewModelScope.launch {
            when (val result = setDocumentGroupUseCase(documentId, null)) {
                is ScanlyResult.Success ->
                    _events.emit(GroupDetailEvent.ShowMessage(appString(R.string.group_detail_document_removed_from_folder)))
                is ScanlyResult.Failure ->
                    _events.emit(GroupDetailEvent.ShowMessage(result.error.message))
            }
        }
    }

    /** Save all documents merged into one PDF. */
    fun saveMergedPdf(options: PdfExportOptions = PdfExportOptions()) {
        runGroupExport(
            progressLabel = { current, total -> appString(R.string.group_detail_generating_page_of, current, total) },
            action = { onProgress ->
                readTextForPdf(options)
                when (val generated = exportGroupPdfUseCase(groupId, options, onProgress)) {
                    is ScanlyResult.Success -> saveExportArtifactUseCase(generated.value)
                    is ScanlyResult.Failure -> generated
                }
            },
            onSuccess = { saved ->
                _events.emit(
                    GroupDetailEvent.ShowMessage(
                        appString(R.string.document_detail_saved_to, saved.fileName, saved.destinationLabel),
                    ),
                )
            },
        )
    }

    /** Share all documents merged into one PDF. */
    fun shareMergedPdf(options: PdfExportOptions = PdfExportOptions()) {
        runGroupExport(
            progressLabel = { current, total -> appString(R.string.group_detail_generating_page_of, current, total) },
            action = { onProgress ->
                readTextForPdf(options)
                prepareGroupPdfShareUseCase(groupId, options, onProgress)
            },
            onSuccess = { artifact -> _events.emit(GroupDetailEvent.ShareFiles(artifact)) },
        )
    }

    /** Save each document as its own PDF, bundled in a ZIP. */
    fun saveZippedPdfs(options: PdfExportOptions = PdfExportOptions()) {
        runGroupExport(
            progressLabel = { current, total -> appString(R.string.group_detail_generating_pdf_of, current, total) },
            action = { onProgress ->
                readTextForPdf(options)
                when (val generated = exportGroupZippedPdfsUseCase(groupId, options, onProgress)) {
                    is ScanlyResult.Success -> saveExportArtifactUseCase(generated.value)
                    is ScanlyResult.Failure -> generated
                }
            },
            onSuccess = { saved ->
                _events.emit(
                    GroupDetailEvent.ShowMessage(
                        appString(R.string.document_detail_saved_to, saved.fileName, saved.destinationLabel),
                    ),
                )
            },
        )
    }

    /** Share each document as its own PDF, bundled in a ZIP. */
    fun shareZippedPdfs(options: PdfExportOptions = PdfExportOptions()) {
        runGroupExport(
            progressLabel = { current, total -> appString(R.string.group_detail_generating_pdf_of, current, total) },
            action = { onProgress ->
                readTextForPdf(options)
                prepareGroupZippedPdfsShareUseCase(groupId, options, onProgress)
            },
            onSuccess = { artifact -> _events.emit(GroupDetailEvent.ShareFiles(artifact)) },
        )
    }

    fun cancelExport() {
        exportJob?.cancel()
        _exportProgress.value = null
    }

    /**
     * For a searchable PDF, reads the folder's pages that have no up-to-date text first, showing
     * which page (Cancel stays available). A page that cannot be read is exported without text.
     */
    private suspend fun readTextForPdf(options: PdfExportOptions) {
        readTextForSearchablePdfUseCase.forGroup(groupId, options) { done, total ->
            if (done < total) {
                _exportProgress.value = ExportProgress(
                    current = done,
                    total = total,
                    label = appString(R.string.page_text_reading_page_of, done + 1, total),
                )
            }
        }
    }

    private fun <T> runGroupExport(
        progressLabel: (current: Int, total: Int) -> String,
        action: suspend (onProgress: (Int, Int) -> Unit) -> ScanlyResult<T>,
        onSuccess: suspend (T) -> Unit,
    ) {
        if (exportJob?.isActive == true) return
        exportJob = viewModelScope.launch {
            try {
                val result = action { current, total ->
                    _exportProgress.value = ExportProgress(
                        current = current,
                        total = total,
                        label = progressLabel(current, total),
                    )
                }
                when (result) {
                    is ScanlyResult.Success -> {
                        _exportProgress.value = null
                        recordPositiveMomentUseCase()
                        onSuccess(result.value)
                    }
                    is ScanlyResult.Failure -> {
                        _exportProgress.value = null
                        _events.emit(GroupDetailEvent.ShowMessage(result.error.message))
                    }
                }
            } finally {
                _exportProgress.value = null
            }
        }
    }
}
