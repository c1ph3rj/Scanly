package `in`.c1ph3rj.scanly.data.document

import androidx.room.withTransaction
import `in`.c1ph3rj.scanly.core.common.DocumentPresentationFormatter
import `in`.c1ph3rj.scanly.core.common.NamingTemplateRenderer
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.ScanlyError
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.data.local.db.ScanlyDatabase
import `in`.c1ph3rj.scanly.data.local.db.dao.DocumentDao
import `in`.c1ph3rj.scanly.data.local.db.dao.DocumentGroupDao
import `in`.c1ph3rj.scanly.data.local.db.dao.ScanPageDao
import `in`.c1ph3rj.scanly.data.local.db.dao.TagDao
import `in`.c1ph3rj.scanly.data.local.db.entity.DocumentEntity
import `in`.c1ph3rj.scanly.data.local.db.entity.ScanPageEntity
import `in`.c1ph3rj.scanly.data.common.LibraryOperationCoordinator
import `in`.c1ph3rj.scanly.data.storage.DocumentStorageManager
import `in`.c1ph3rj.scanly.domain.model.DocumentTitleFormat
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

@Singleton
class DefaultDocumentRepository @Inject constructor(
    private val database: ScanlyDatabase,
    private val documentDao: DocumentDao,
    private val documentGroupDao: DocumentGroupDao,
    private val scanPageDao: ScanPageDao,
    private val tagDao: TagDao,
    private val documentStorageManager: DocumentStorageManager,
    private val dispatchers: ScanlyDispatchers,
    private val operationCoordinator: LibraryOperationCoordinator,
) : DocumentRepository {

    override fun observeDocuments(): Flow<List<ScanDocument>> =
        documentDao.observeDocuments().map { documents ->
            documents.map { it.toDomain() }
        }.distinctUntilChanged().flowOn(dispatchers.default)

    override fun observeRecentDocuments(limit: Int): Flow<List<ScanDocument>> =
        documentDao.observeRecentDocuments(limit).map { documents ->
            documents.map { it.toDomain() }
        }.distinctUntilChanged().flowOn(dispatchers.default)

    override fun observeUngroupedDocuments(): Flow<List<ScanDocument>> =
        documentDao.observeUngroupedDocuments().map { documents ->
            documents.map { it.toDomain() }
        }.distinctUntilChanged().flowOn(dispatchers.default)

    override fun observeDocument(documentId: String): Flow<ScanDocument?> =
        documentDao.observeDocument(documentId).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun getAllDocumentTitles(): List<String> =
        withContext(dispatchers.io) {
            documentDao.getAllTitles()
        }

    override suspend fun suggestDocumentTitle(format: DocumentTitleFormat): String =
        withContext(dispatchers.io) {
            DocumentPresentationFormatter.uniqueDocumentTitle(
                format = format,
                existingTitles = documentDao.getAllTitles(),
            )
        }

    override suspend fun suggestDocumentTitleFromPattern(pattern: String): String =
        withContext(dispatchers.io) {
            val existingTitles = documentDao.getAllTitles()
            val rendered = NamingTemplateRenderer.renderUnique(
                pattern = pattern,
                existingTitles = existingTitles,
                atMillis = System.currentTimeMillis(),
                locale = Locale.getDefault(),
            )
            DocumentPresentationFormatter.resolveUniqueTitle(
                baseTitle = DocumentPresentationFormatter.normalizeTitle(rendered),
                existingTitles = existingTitles,
            )
        }

    override suspend fun createDocument(
        title: String,
        groupId: String?,
    ): ScanlyResult<String> =
        withContext(dispatchers.io) {
            operationCoordinator.withMutation {
            val normalizedTitle = DocumentPresentationFormatter.resolveUniqueTitle(
                baseTitle = DocumentPresentationFormatter.normalizeTitle(title),
                existingTitles = documentDao.getAllTitles(),
            )
            val documentId = UUID.randomUUID().toString()
            val timestamp = System.currentTimeMillis()

            runCatching {
                val fileLayout = documentStorageManager.createDocumentScaffold(
                    documentId = documentId,
                    title = normalizedTitle,
                )
                val document = DocumentEntity(
                    id = documentId,
                    title = normalizedTitle,
                    pageCount = 0,
                    coverThumbnailPath = fileLayout.coverThumbnailPath,
                    preferredFilterPreset = null,
                    rootDirectoryPath = fileLayout.rootDirectoryPath,
                    createdAtMillis = timestamp,
                    updatedAtMillis = timestamp,
                    groupId = groupId,
                )
                database.withTransaction {
                    documentDao.insert(document)
                }
                documentId
            }.fold(
                onSuccess = { id -> ScanlyResult.Success(id) },
                onFailure = { throwable ->
                    runCatching { documentStorageManager.deleteDocumentStorage(documentId) }
                    ScanlyResult.Failure(
                        ScanlyError(
                            message = throwable.message ?: appString(R.string.error_could_not_create_the_document),
                            cause = throwable,
                        ),
                    )
                },
            )
            }
        }

    override suspend fun createImportedDocument(
        groupId: String?,
    ): ScanlyResult<String> = withContext(dispatchers.io) {
        val title = DocumentPresentationFormatter.uniqueImportedDocumentTitle(
            existingTitles = documentDao.getAllTitles(),
        )
        createDocument(title = title, groupId = groupId)
    }

    override suspend fun setPreferredScanMode(
        documentId: String,
        scanMode: ScanMode,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        runCatching { documentDao.setPreferredScanMode(documentId, scanMode.storageValue) }.fold(
            onSuccess = { ScanlyResult.Success(Unit) },
            onFailure = { throwable ->
                ScanlyResult.Failure(
                    ScanlyError(
                        message = throwable.message ?: appString(R.string.error_could_not_save_scan_mode),
                        cause = throwable,
                    ),
                )
            },
        )
    }

    override suspend fun renameDocument(
        documentId: String,
        title: String,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        operationCoordinator.withMutation {
        val normalizedTitle = DocumentPresentationFormatter.normalizeTitle(title)

        runCatching {
            val existingDocument = documentDao.getDocument(documentId)
                ?: error(appString(R.string.error_document_not_found))
            val updatedCoverThumbnail = resolveDocumentPreviewPath(
                firstPage = scanPageDao.getPages(documentId).firstOrNull(),
            ) ?: documentStorageManager.refreshDocumentCover(
                documentId = documentId,
                title = normalizedTitle,
            )
            database.withTransaction {
                documentDao.update(
                    existingDocument.copy(
                        title = normalizedTitle,
                        coverThumbnailPath = updatedCoverThumbnail,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }.fold(
            onSuccess = { ScanlyResult.Success(Unit) },
            onFailure = { throwable ->
                ScanlyResult.Failure(
                    ScanlyError(
                        message = throwable.message ?: appString(R.string.error_could_not_rename_the_document),
                        cause = throwable,
                    ),
                )
            },
        )
        }
    }

    override suspend fun deleteDocument(documentId: String): ScanlyResult<Unit> =
        withContext(dispatchers.io) {
            operationCoordinator.withMutation {
            runCatching {
                database.withTransaction {
                    deleteDocumentRow(documentId)
                }
                documentStorageManager.deleteDocumentStorage(documentId)
            }.fold(
                onSuccess = { ScanlyResult.Success(Unit) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(
                            message = throwable.message ?: appString(R.string.error_could_not_delete_the_document),
                            cause = throwable,
                        ),
                    )
                },
            )
            }
        }

    override suspend fun moveDocumentToTrash(documentId: String): ScanlyResult<Unit> =
        setDeletedAt(documentId, System.currentTimeMillis(), appString(R.string.default_document_repository_could_not_move_the_document))

    override suspend fun restoreDocument(documentId: String): ScanlyResult<Unit> =
        setDeletedAt(documentId, null, appString(R.string.default_document_repository_could_not_restore_the_document))

    private suspend fun setDeletedAt(
        documentId: String,
        deletedAtMillis: Long?,
        failureMessage: String,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        operationCoordinator.withMutation {
            runCatching {
                val document = checkNotNull(documentDao.getDocument(documentId)) { appString(R.string.error_document_not_found) }
                database.withTransaction {
                    documentDao.setDeletedAt(documentId, deletedAtMillis)
                    // Back from the bin while its folder is still there: it returns outside the folder.
                    val groupId = document.groupId
                    if (deletedAtMillis == null && groupId != null &&
                        documentGroupDao.getGroup(groupId)?.deletedAtMillis != null
                    ) {
                        documentDao.clearGroup(documentId)
                    }
                }
            }.fold(
                onSuccess = { ScanlyResult.Success(Unit) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(message = throwable.message ?: failureMessage, cause = throwable),
                    )
                },
            )
        }
    }

    override fun observeTrashedDocuments(): Flow<List<ScanDocument>> =
        documentDao.observeTrashedDocuments().map { documents ->
            documents.map { it.toDomain() }
        }

    override suspend fun emptyTrash(): ScanlyResult<Int> =
        deleteDocumentsPermanently(appString(R.string.default_document_repository_could_not_empty_recently_deleted)) {
            documentDao.getTrashedDocumentIds()
        }

    override suspend fun purgeTrashDeletedBefore(cutoffMillis: Long): ScanlyResult<Int> =
        deleteDocumentsPermanently(appString(R.string.default_document_repository_could_not_clear_old_deleted)) {
            documentDao.getTrashedDocumentIdsBefore(cutoffMillis)
        }

    private suspend fun deleteDocumentsPermanently(
        failureMessage: String,
        selectIds: suspend () -> List<String>,
    ): ScanlyResult<Int> = withContext(dispatchers.io) {
        operationCoordinator.withMutation {
            runCatching {
                val ids = selectIds()
                if (ids.isEmpty()) return@runCatching 0
                database.withTransaction {
                    ids.forEach { deleteDocumentRow(it) }
                }
                ids.forEach { id ->
                    runCatching { documentStorageManager.deleteDocumentStorage(id) }
                }
                ids.size
            }.fold(
                onSuccess = { ScanlyResult.Success(it) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(message = throwable.message ?: failureMessage, cause = throwable),
                    )
                },
            )
        }
    }

    override suspend fun deleteEmptyDocuments(): ScanlyResult<Int> =
        withContext(dispatchers.io) {
            operationCoordinator.withMutation {
                runCatching {
                    val emptyIds = documentDao.getEmptyDocumentIds()
                    if (emptyIds.isEmpty()) return@runCatching 0
                    database.withTransaction {
                        emptyIds.forEach { deleteDocumentRow(it) }
                    }
                    emptyIds.forEach { id ->
                        runCatching { documentStorageManager.deleteDocumentStorage(id) }
                    }
                    emptyIds.size
                }.fold(
                    onSuccess = { ScanlyResult.Success(it) },
                    onFailure = { throwable ->
                        ScanlyResult.Failure(
                            ScanlyError(
                                message = throwable.message
                                    ?: appString(R.string.default_document_repository_could_not_remove_empty_documents),
                                cause = throwable,
                            ),
                        )
                    },
                )
            }
        }

    /**
     * Removes a document row and its tag links (the FKs cascade too; deleting the links
     * explicitly doesn't depend on `foreign_keys` being on). Call inside a transaction.
     */
    private suspend fun deleteDocumentRow(documentId: String) {
        tagDao.deleteDocumentTags(documentId)
        documentDao.deleteById(documentId)
    }

    private fun DocumentEntity.toDomain(): ScanDocument = ScanDocument(
        id = id,
        title = title,
        pageCount = pageCount,
        coverThumbnailPath = coverThumbnailPath,
        rootDirectoryPath = rootDirectoryPath,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        groupId = groupId,
        deletedAtMillis = deletedAtMillis,
        preferredScanMode = ScanMode.fromStorage(preferredScanMode),
    )
}

internal fun resolveDocumentPreviewPath(
    firstPage: ScanPageEntity?,
    fileExists: (String) -> Boolean = { path -> File(path).isFile },
): String? = listOfNotNull(
    firstPage?.thumbnailPath,
    firstPage?.processedImagePath,
    firstPage?.rawImagePath,
).firstOrNull(fileExists)
