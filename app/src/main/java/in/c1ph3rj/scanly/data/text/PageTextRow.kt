package `in`.c1ph3rj.scanly.data.text

import `in`.c1ph3rj.scanly.data.local.db.dao.PendingTextPageRow
import `in`.c1ph3rj.scanly.data.local.db.entity.PageTextEntity
import `in`.c1ph3rj.scanly.domain.model.OcrFallbackReason
import `in`.c1ph3rj.scanly.domain.search.SearchTextDeriver
import `in`.c1ph3rj.scanly.domain.text.DocumentKindClassifier
import java.text.Normalizer

/**
 * The row to store after trying to read [source]; null [recognized] means reading failed. It is
 * always up to date with the page, so the indexer doesn't pick the page up again by itself. The
 * user's own edits are kept, and a page that only waits for ML Kit keeps the text it had.
 */
internal fun pageTextRow(
    source: PendingTextPageRow,
    existing: PageTextEntity?,
    recognized: RecognizedPage?,
    nowMillis: Long,
): PageTextEntity {
    val isWaiting = recognized?.fallbackReason == OcrFallbackReason.ML_KIT_NOT_READY
    if (isWaiting && existing != null && existing.hasTextOfCurrentImage(source)) {
        return existing.copy(
            sourceUpdatedAtMillis = source.updatedAtMillis,
            requestedEngine = recognized.requestedEngine?.name,
            fallbackReason = OcrFallbackReason.ML_KIT_NOT_READY.name,
        )
    }
    val recognizedText = recognized?.text.orEmpty()
    val userText = existing?.userText
    val searchText = indexable(userText ?: recognizedText)
    return PageTextEntity(
        pageId = source.pageId,
        documentId = source.documentId,
        recognizedText = recognizedText,
        userText = userText,
        searchText = searchText,
        derivedText = SearchTextDeriver.derivedText(searchText),
        derivedVersion = SearchTextDeriver.VERSION,
        blocksJson = PageTextLayoutCodec.encode(recognized?.blocks.orEmpty()),
        imageWidth = recognized?.imageWidth ?: 0,
        imageHeight = recognized?.imageHeight ?: 0,
        sourceUpdatedAtMillis = source.updatedAtMillis,
        recognizedAtMillis = nowMillis,
        kind = DocumentKindClassifier.classify(searchText)?.storageValue,
        engine = recognized?.engine?.name,
        requestedEngine = recognized?.requestedEngine?.name,
        fallbackReason = recognized?.fallbackReason?.name,
    )
}

/**
 * False when the image changed since the text was read (retake, crop, filter): that text and its
 * boxes belong to another picture. Rows queued for a re-read lost their timestamp, so those
 * compare with when they were read.
 */
private fun PageTextEntity.hasTextOfCurrentImage(source: PendingTextPageRow): Boolean =
    recognizedText.isNotBlank() && (
        sourceUpdatedAtMillis == source.updatedAtMillis ||
            (sourceUpdatedAtMillis == QUEUED_FOR_REREAD && source.updatedAtMillis <= recognizedAtMillis)
        )

/** What `PageTextDao` writes to `sourceUpdatedAtMillis` to have a page read again. */
private const val QUEUED_FOR_REREAD = -1L

/**
 * Indexed text in NFC, the form queries are folded to, so "क़" read as one code point
 * and typed as क + ़ is the same word to the index.
 */
internal fun indexable(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
