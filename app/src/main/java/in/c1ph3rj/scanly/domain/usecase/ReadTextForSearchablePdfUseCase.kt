package `in`.c1ph3rj.scanly.domain.usecase

import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.repository.PageTextRepository
import javax.inject.Inject

/**
 * Runs before a searchable PDF export: reads the pages that have no up-to-date text yet (new,
 * or changed since they were read), so every page gets its text layer. Pages the background
 * indexer already read are skipped, so this is usually instant.
 *
 * A failure is not an export failure: pages that could not be read are exported without text.
 */
class ReadTextForSearchablePdfUseCase @Inject constructor(
    private val repository: PageTextRepository,
) {
    suspend fun forDocument(
        documentId: String,
        options: PdfExportOptions,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ScanlyResult<Unit> {
        if (!options.searchableText) return ScanlyResult.Success(Unit)
        return repository.recognizeDocument(documentId, force = false, onProgress = onProgress)
    }

    suspend fun forGroup(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ScanlyResult<Unit> {
        if (!options.searchableText) return ScanlyResult.Success(Unit)
        return repository.recognizeGroup(groupId, onProgress)
    }
}
