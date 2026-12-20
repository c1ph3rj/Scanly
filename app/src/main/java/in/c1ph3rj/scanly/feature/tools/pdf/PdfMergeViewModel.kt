package `in`.c1ph3rj.scanly.feature.tools.pdf

import kotlinx.coroutines.flow.first
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.c1ph3rj.scanly.domain.model.PdfToolSource
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RecordPositiveMomentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.SaveExportArtifactUseCase
import `in`.c1ph3rj.scanly.domain.usecase.pdftools.MergePdfsUseCase
import `in`.c1ph3rj.scanly.domain.usecase.pdftools.RenderPdfPageUseCase
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

@HiltViewModel
class PdfMergeViewModel @Inject constructor(
    private val observeDocumentsUseCase: ObserveDocumentsUseCase,
    private val mergePdfsUseCase: MergePdfsUseCase,
    saveExportArtifactUseCase: SaveExportArtifactUseCase,
    renderPdfPageUseCase: RenderPdfPageUseCase,
    recordPositiveMomentUseCase: RecordPositiveMomentUseCase,
) : BasePdfToolViewModel(observeDocumentsUseCase, saveExportArtifactUseCase, renderPdfPageUseCase, recordPositiveMomentUseCase) {

    private var librarySelectionSeeded = false

    suspend fun seedLibrarySelection(ids: List<String>): Boolean {
        if (librarySelectionSeeded) return false
        val available = observeDocumentsUseCase().first().filter { it.pageCount > 0 }.associateBy { it.id }
        val sources = ids.distinct().mapNotNull { id ->
            available[id]?.let { PdfToolSource.LibraryDocument(it.id, it.title) }
        }
        librarySelectionSeeded = true
        setSources(sources)
        if (sources.size < 2) return false
        prepareOrder()
        return true
    }

    /** Picker tap: appends the library document to the merge order, or removes it if already picked. */
    fun toggleLibraryDocument(document: ScanDocument) {
        _uiState.update { state ->
            val index = state.sources.indexOfFirst {
                it is PdfToolSource.LibraryDocument && it.documentId == document.id
            }
            val next = if (index >= 0) {
                state.sources.filterIndexed { i, _ -> i != index }
            } else {
                state.sources + PdfToolSource.LibraryDocument(document.id, document.title)
            }
            state.copy(sources = next, result = null)
        }
    }

    /** Puts the PDF the user came from (the reader) at the front of the order. */
    fun addInitialSource(source: PdfToolSource) {
        _uiState.update { state ->
            if (source in state.sources) state else state.copy(sources = listOf(source) + state.sources, result = null)
        }
    }

    /** Appends files picked from phone storage, skipping any that are already in the order. */
    fun addDeviceSources(sources: List<PdfToolSource.DeviceUri>) {
        _uiState.update { state ->
            val known = state.sources
                .filterIsInstance<PdfToolSource.DeviceUri>()
                .map { it.uriString }
                .toSet()
            val fresh = sources
                .filter { it.uriString !in known }
                .distinctBy { it.uriString }
            state.copy(sources = state.sources + fresh, result = null)
        }
    }

    fun removeSource(index: Int) {
        _uiState.update {
            val next = it.sources.toMutableList()
            if (index in next.indices) next.removeAt(index)
            it.copy(sources = next, result = null)
        }
    }

    /** Moves the file at index [from] so that it ends up at index [to]. */
    fun moveSource(from: Int, to: Int) {
        _uiState.update { state ->
            val list = state.sources
            if (from !in list.indices || to !in list.indices || from == to) return@update state
            val next = list.toMutableList().apply { add(to, removeAt(from)) }
            state.copy(sources = next, result = null)
        }
    }

    /** Seeds the editable output name the first time the user reaches the Order step. */
    fun prepareOrder() {
        _uiState.update { state ->
            if (state.outputName.isBlank()) state.copy(outputName = defaultMergeName()) else state
        }
    }

    fun runMerge() {
        val state = _uiState.value
        val sources = state.sources
        if (sources.size < 2) {
            emitMessage(appString(R.string.pdf_merge_add_at_least_two_pdfs))
            return
        }
        val name = sanitizePdfBaseName(state.outputName).ifBlank { defaultMergeName() }
        runProcess(appString(R.string.pdf_merge_merging), outputName = name) { mergePdfsUseCase(sources) }
    }

    private fun defaultMergeName(): String =
        "Merged PDF – " + SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
}
