package `in`.c1ph3rj.scanly.feature.document

import `in`.c1ph3rj.scanly.domain.model.PageText
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentTextsUseCase
import kotlinx.coroutines.flow.map
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.DocumentTag
import `in`.c1ph3rj.scanly.domain.model.ExportDestination
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.ShareArtifact
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.model.GroupTitleFormat
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.domain.usecase.CreateGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.CreateTagUseCase
import `in`.c1ph3rj.scanly.domain.usecase.DeleteTagUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentTagsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveTagsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SetDocumentTagsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SuggestGroupTitleUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MoveDocumentToTrashUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MovePageToTrashUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ExportDocumentImageArchiveUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ExportDocumentPdfUseCase
import `in`.c1ph3rj.scanly.domain.usecase.MovePageUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentPagesUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveGroupsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.PrepareDocumentPdfShareUseCase
import `in`.c1ph3rj.scanly.domain.usecase.PrepareDocumentImageShareUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ObserveExportDestinationUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ReadTextForSearchablePdfUseCase
import `in`.c1ph3rj.scanly.domain.usecase.ImportImagesUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RecordPositiveMomentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RenameDocumentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SetDocumentGroupUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SaveExportArtifactUseCase
import android.net.Uri
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

data class DocumentDetailUiState(
    val document: ScanDocument? = null,
    val pages: List<ScanPage> = emptyList(),
    val selectedPageId: String? = null,
    val missingDocument: Boolean = false,
    val isMutatingPage: Boolean = false,
    val isImporting: Boolean = false,
    val importCurrent: Int = 0,
    val importTotal: Int = 0,
    val importStageLabel: String = "",
    val isExporting: Boolean = false,
    val exportMessage: String? = null,
    /** True while a searchable PDF export reads page text first, which can take a while. */
    val canCancelExport: Boolean = false,
    val isLoading: Boolean = true,
    val availableGroups: List<DocumentGroup> = emptyList(),
    /** Tags on this document, sorted by name. */
    val tags: List<DocumentTag> = emptyList(),
    /** Every tag, for the tag editor. */
    val allTags: List<DocumentTag> = emptyList(),
    /** False until any tag exists, so people who don't use tags don't see an "Add tags" row. */
    val showTagsRow: Boolean = false,
) {
    val selectedPage: ScanPage?
        get() = pages.firstOrNull { page -> page.id == selectedPageId } ?: pages.firstOrNull()

    val currentGroup: DocumentGroup?
        get() = document?.groupId?.let { groupId -> availableGroups.firstOrNull { it.id == groupId } }
}

sealed interface DocumentDetailEvent {
    data class ShowMessage(val message: String) : DocumentDetailEvent
    data class ShareFiles(val artifact: ShareArtifact) : DocumentDetailEvent
    data object DocumentDeleted : DocumentDetailEvent
}

@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeDocumentUseCase: ObserveDocumentUseCase,
    private val observeDocumentPagesUseCase: ObserveDocumentPagesUseCase,
    private val movePageUseCase: MovePageUseCase,
    private val movePageToTrashUseCase: MovePageToTrashUseCase,
    private val exportDocumentPdfUseCase: ExportDocumentPdfUseCase,
    private val exportDocumentImageArchiveUseCase: ExportDocumentImageArchiveUseCase,
    private val saveExportArtifactUseCase: SaveExportArtifactUseCase,
    private val prepareDocumentPdfShareUseCase: PrepareDocumentPdfShareUseCase,
    private val prepareDocumentImageShareUseCase: PrepareDocumentImageShareUseCase,
    private val importImagesUseCase: ImportImagesUseCase,
    private val renameDocumentUseCase: RenameDocumentUseCase,
    private val moveDocumentToTrashUseCase: MoveDocumentToTrashUseCase,
    private val observeGroupsUseCase: ObserveGroupsUseCase,
    private val setDocumentGroupUseCase: SetDocumentGroupUseCase,
    private val createGroupUseCase: CreateGroupUseCase,
    private val suggestGroupTitleUseCase: SuggestGroupTitleUseCase,
    private val recordPositiveMomentUseCase: RecordPositiveMomentUseCase,
    private val observeDocumentTagsUseCase: ObserveDocumentTagsUseCase,
    private val observeTagsUseCase: ObserveTagsUseCase,
    private val createTagUseCase: CreateTagUseCase,
    private val setDocumentTagsUseCase: SetDocumentTagsUseCase,
    private val deleteTagUseCase: DeleteTagUseCase,
    private val readTextForSearchablePdfUseCase: ReadTextForSearchablePdfUseCase,
    observeExportDestinationUseCase: ObserveExportDestinationUseCase,
    observeDocumentTextsUseCase: ObserveDocumentTextsUseCase,
) : ViewModel() {
    val exportDestination: StateFlow<ExportDestination?> = observeExportDestinationUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private var exportJob: Job? = null

    private val documentId: String = checkNotNull(savedStateHandle[DocumentDestination.documentIdArgument])

    private val requestedPageIndex = savedStateHandle.get<Int>(DocumentDestination.textPageArgument) ?: -1
    private val requestedPageId = savedStateHandle.get<String>(DocumentDestination.textPageIdArgument)
    val workspaceTextVisible = savedStateHandle.getStateFlow("workspaceTextVisible", requestedPageIndex >= 0)

    fun setWorkspaceTextVisible(visible: Boolean) {
        savedStateHandle["workspaceTextVisible"] = visible
    }

    val pageTexts = observeDocumentTextsUseCase(documentId)
        .map { texts -> texts.associateBy(PageText::pageId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _uiState = MutableStateFlow(DocumentDetailUiState())
    val uiState: StateFlow<DocumentDetailUiState> = _uiState.asStateFlow()

    // Buffered so events sent while the screen re-subscribes (rotation) are not lost.
    private val _events = Channel<DocumentDetailEvent>(Channel.BUFFERED)
    val events: Flow<DocumentDetailEvent> = _events.receiveAsFlow()

    init {
        // One combined update, so the screen goes from loading to complete in a single
        // recomposition instead of filling in piece by piece while its enter transition runs.
        viewModelScope.launch {
            combine(
                observeDocumentUseCase(documentId),
                observeDocumentPagesUseCase(documentId),
                observeGroupsUseCase(),
                observeDocumentTagsUseCase(documentId),
                observeTagsUseCase(),
            ) { document, pages, groups, tags, allTags -> DetailSnapshot(document, pages, groups, tags, allTags) }
                .collectLatest { (document, pages, groups, tags, allTags) ->
                    _uiState.update { current ->
                        current.copy(
                            document = document,
                            missingDocument = document == null,
                            pages = pages,
                            isLoading = false,
                            selectedPageId = resolveSelectedPageId(
                                currentSelectedPageId = current.selectedPageId
                                    ?: savedStateHandle.get<String>("selectedPageId")
                                    ?: requestedPageId?.takeIf { id -> pages.any { it.id == id } }
                                    ?: pages.getOrNull(requestedPageIndex)?.id,
                                pages = pages,
                            ),
                            availableGroups = groups,
                            tags = tags,
                            allTags = allTags,
                            showTagsRow = tags.isNotEmpty() || allTags.isNotEmpty(),
                        )
                    }
                }
        }
    }

    /**
     * Gives the document exactly [tagIds] plus [newTagNames], creating those tags first (a name
     * that already exists reuses that tag).
     */
    fun saveTags(tagIds: Set<String>, newTagNames: List<String>) {
        viewModelScope.launch {
            val ids = tagIds.toMutableSet()
            val knownTagIds = _uiState.value.allTags.mapTo(HashSet()) { it.id }
            // Tags made just for this save; removed again if the save doesn't go through, so a
            // failure doesn't leave empty tags behind. A name that already existed is reused, not made.
            val madeHere = mutableListOf<String>()
            for (name in newTagNames) {
                when (val created = createTagUseCase(name)) {
                    is ScanlyResult.Success -> {
                        ids += created.value.id
                        if (created.value.id !in knownTagIds) madeHere += created.value.id
                    }
                    is ScanlyResult.Failure -> {
                        discardTags(madeHere)
                        _events.send(DocumentDetailEvent.ShowMessage(created.error.message))
                        return@launch
                    }
                }
            }
            if (ids == _uiState.value.tags.map { it.id }.toSet()) return@launch
            when (val result = setDocumentTagsUseCase(documentId, ids)) {
                is ScanlyResult.Success -> _events.send(
                    DocumentDetailEvent.ShowMessage(appString(R.string.tags_document_updated)),
                )

                is ScanlyResult.Failure -> {
                    discardTags(madeHere)
                    _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                }
            }
        }
    }

    fun moveToGroup(groupId: String?) {
        viewModelScope.launch {
            when (val result = setDocumentGroupUseCase(documentId, groupId)) {
                is ScanlyResult.Success -> _events.send(
                    DocumentDetailEvent.ShowMessage(moveConfirmationMessage(groupId)),
                )

                is ScanlyResult.Failure -> _events.send(
                    DocumentDetailEvent.ShowMessage(result.error.message),
                )
            }
        }
    }

    suspend fun suggestGroupTitle(format: GroupTitleFormat): String =
        suggestGroupTitleUseCase(format)

    fun createFolderAndMove(name: String) {
        viewModelScope.launch {
            when (val createResult = createGroupUseCase(name)) {
                is ScanlyResult.Success -> {
                    when (val moveResult = setDocumentGroupUseCase(documentId, createResult.value)) {
                        is ScanlyResult.Success -> _events.send(
                            DocumentDetailEvent.ShowMessage(appString(R.string.document_detail_moved_to, name)),
                        )

                        is ScanlyResult.Failure -> _events.send(
                            DocumentDetailEvent.ShowMessage(moveResult.error.message),
                        )
                    }
                }

                is ScanlyResult.Failure -> _events.send(
                    DocumentDetailEvent.ShowMessage(createResult.error.message),
                )
            }
        }
    }

    private fun moveConfirmationMessage(groupId: String?): String {
        if (groupId == null) {
            return appString(R.string.document_detail_removed_from_folder)
        }
        val folderName = _uiState.value.availableGroups.firstOrNull { it.id == groupId }?.title
        return if (folderName != null) appString(R.string.document_detail_moved_to, folderName) else appString(R.string.document_detail_moved_to_folder)
    }

    fun selectPage(pageId: String) {
        savedStateHandle["selectedPageId"] = pageId
        _uiState.update { current ->
            current.copy(selectedPageId = pageId)
        }
    }

    fun movePage(pageId: String, targetIndex: Int) {
        val snapshot = _uiState.value
        val page = snapshot.pages.firstOrNull { candidate -> candidate.id == pageId } ?: return
        val clampedTargetIndex = targetIndex.coerceIn(0, snapshot.pages.lastIndex)
        if (page.pageIndex == clampedTargetIndex) return
        _uiState.update { current -> current.copy(selectedPageId = pageId) }
        mutateSelectedPage(
            successMessage = appString(R.string.document_detail_reordered_pages),
        ) {
            movePageUseCase(
                pageId = pageId,
                targetIndex = clampedTargetIndex,
            )
        }
    }

    fun deleteSelectedPage() {
        val selectedPage = _uiState.value.selectedPage ?: return
        mutateSelectedPage {
            movePageToTrashUseCase(selectedPage.id, selectedPage.pageIndex + 1)
        }
    }

    fun exportPdf(options: PdfExportOptions) {
        val progressMessage = appString(R.string.document_detail_generating_and_saving_pdf)
        runExportAction(
            progressMessage = progressMessage,
            action = {
                readTextForPdf(options, thenShow = progressMessage)
                when (val generated = exportDocumentPdfUseCase(documentId, options)) {
                    is ScanlyResult.Success -> saveExportArtifactUseCase(generated.value)
                    is ScanlyResult.Failure -> generated
                }
            },
            onSuccess = { saved ->
                DocumentDetailEvent.ShowMessage(
                    appString(R.string.document_detail_saved_to, saved.fileName, saved.destinationLabel),
                )
            },
        )
    }

    fun sharePdf(options: PdfExportOptions) {
        val progressMessage = appString(R.string.document_detail_preparing_pdf)
        runExportAction(
            progressMessage = progressMessage,
            action = {
                readTextForPdf(options, thenShow = progressMessage)
                prepareDocumentPdfShareUseCase(documentId, options)
            },
            onSuccess = DocumentDetailEvent::ShareFiles,
        )
    }

    /** Stops an export while it is still reading page text; nothing is saved or shared. */
    fun cancelExport() {
        if (_uiState.value.canCancelExport) exportJob?.cancel()
    }

    /**
     * For a searchable PDF, reads pages without up-to-date text first, showing which page and
     * offering Cancel, then shows [thenShow] again for the PDF itself. A page that cannot be
     * read is simply exported without text.
     */
    private suspend fun readTextForPdf(options: PdfExportOptions, thenShow: String) {
        readTextForSearchablePdfUseCase.forDocument(documentId, options) { done, total ->
            if (done < total) {
                _uiState.update { current ->
                    current.copy(
                        exportMessage = appString(R.string.page_text_reading_page_of, done + 1, total),
                        canCancelExport = true,
                    )
                }
            }
        }
        _uiState.update { current -> current.copy(exportMessage = thenShow, canCancelExport = false) }
    }

    fun exportImageArchive() {
        runExportAction(
            progressMessage = appString(R.string.document_detail_preparing_and_saving_zip),
            action = {
                when (val generated = exportDocumentImageArchiveUseCase(documentId)) {
                    is ScanlyResult.Success -> saveExportArtifactUseCase(generated.value)
                    is ScanlyResult.Failure -> generated
                }
            },
            onSuccess = { saved ->
                DocumentDetailEvent.ShowMessage(
                    appString(R.string.document_detail_saved_to, saved.fileName, saved.destinationLabel),
                )
            },
        )
    }

    fun shareImages() {
        runExportAction(
            progressMessage = appString(R.string.document_detail_preparing_pages),
            action = { prepareDocumentImageShareUseCase(documentId) },
            onSuccess = DocumentDetailEvent::ShareFiles,
        )
    }

    fun shareSelectedPage() {
        val snapshot = _uiState.value
        val selectedPage = snapshot.selectedPage ?: return
        val imagePath = selectedPage.processedImagePath
            ?: selectedPage.rawImagePath
            ?: selectedPage.thumbnailPath

        viewModelScope.launch {
            if (imagePath == null) {
                _events.send(DocumentDetailEvent.ShowMessage(appString(R.string.document_detail_page_image_is_not_available)))
                return@launch
            }

            _events.send(
                DocumentDetailEvent.ShareFiles(
                    ShareArtifact(
                        mimeType = PageImageMimeType,
                        title = "${snapshot.document?.title ?: "Scanly"} page ${selectedPage.pageIndex + 1}",
                        filePaths = listOf(imagePath),
                    ),
                ),
            )
        }
    }

    fun importImages(uris: List<Uri>) {
        if (_uiState.value.isMutatingPage || _uiState.value.isImporting || uris.isEmpty()) return

        val cappedSelection = ImageImportSupport.capSelection(uris)

        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isMutatingPage = true,
                    isImporting = true,
                    importCurrent = 0,
                    importTotal = cappedSelection.items.size,
                    importStageLabel = appString(R.string.document_detail_starting_import),
                )
            }
            try {
                when (
                    val result = importImagesUseCase(
                        documentId = documentId,
                        imageUris = cappedSelection.items,
                        onProgress = { progress ->
                            _uiState.update { current ->
                                current.copy(
                                    importCurrent = progress.currentIndex,
                                    importTotal = progress.totalCount,
                                    importStageLabel = progress.stageLabel,
                                )
                            }
                        },
                    )
                ) {
                    is ScanlyResult.Success -> {
                        _events.send(
                            DocumentDetailEvent.ShowMessage(
                                ImageImportSupport.importResultMessage(
                                    importedCount = result.value.importedCount,
                                    truncated = cappedSelection.truncated,
                                    skippedCount = result.value.skippedCount,
                                ),
                            ),
                        )
                    }
                    is ScanlyResult.Failure -> {
                        _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                    }
                }
            } finally {
                _uiState.update { current ->
                    current.copy(
                        isMutatingPage = false,
                        isImporting = false,
                        importCurrent = 0,
                        importTotal = 0,
                        importStageLabel = "",
                    )
                }
            }
        }
    }

    fun renameDocument(title: String) {
        viewModelScope.launch {
            when (val result = renameDocumentUseCase(documentId, title)) {
                is ScanlyResult.Success -> {
                    _events.send(DocumentDetailEvent.ShowMessage(appString(R.string.document_detail_document_renamed)))
                }

                is ScanlyResult.Failure -> {
                    _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                }
            }
        }
    }

    fun deleteDocument() {
        viewModelScope.launch {
            val title = _uiState.value.document?.title ?: appString(R.string.document_detail_document)
            when (val result = moveDocumentToTrashUseCase(documentId, title)) {
                is ScanlyResult.Success -> _events.send(DocumentDetailEvent.DocumentDeleted)
                is ScanlyResult.Failure -> {
                    _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                }
            }
        }
    }

    private fun mutateSelectedPage(
        successMessage: String? = null,
        action: suspend () -> ScanlyResult<Unit>,
    ) {
        if (_uiState.value.isMutatingPage) {
            return
        }

        viewModelScope.launch {
            _uiState.update { current -> current.copy(isMutatingPage = true) }
            when (val result = action()) {
                is ScanlyResult.Success -> {
                    _uiState.update { current ->
                        current.copy(isMutatingPage = false)
                    }
                    if (successMessage != null) {
                        _events.send(DocumentDetailEvent.ShowMessage(successMessage))
                    }
                }

                is ScanlyResult.Failure -> {
                    _uiState.update { current -> current.copy(isMutatingPage = false) }
                    _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                }
            }
        }
    }

    private fun <T> runExportAction(
        progressMessage: String,
        action: suspend () -> ScanlyResult<T>,
        onSuccess: (T) -> DocumentDetailEvent,
    ) {
        if (_uiState.value.isExporting) {
            return
        }

        exportJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isExporting = true,
                    exportMessage = progressMessage,
                )
            }
            try {
                when (val result = action()) {
                    is ScanlyResult.Success -> {
                        endExport()
                        recordPositiveMomentUseCase()
                        _events.send(onSuccess(result.value))
                    }

                    is ScanlyResult.Failure -> {
                        endExport()
                        _events.send(DocumentDetailEvent.ShowMessage(result.error.message))
                    }
                }
            } finally {
                // Also after Cancel, which ends the job without a result.
                endExport()
            }
        }
    }

    private fun endExport() {
        _uiState.update { current ->
            current.copy(
                isExporting = false,
                exportMessage = null,
                canCancelExport = false,
            )
        }
    }

    /** Best effort: a tag that can't be removed here can still be deleted in Settings › Tags. */
    private suspend fun discardTags(tagIds: List<String>) {
        tagIds.forEach { deleteTagUseCase(it) }
    }
}

private data class DetailSnapshot(
    val document: ScanDocument?,
    val pages: List<ScanPage>,
    val groups: List<DocumentGroup>,
    val tags: List<DocumentTag>,
    val allTags: List<DocumentTag>,
)

internal fun resolveSelectedPageId(
    currentSelectedPageId: String?,
    pages: List<ScanPage>,
): String? {
    if (pages.isEmpty()) {
        return null
    }
    return pages.firstOrNull { page -> page.id == currentSelectedPageId }?.id
        ?: pages.first().id
}

private const val PageImageMimeType = "image/jpeg"
