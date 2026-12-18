package `in`.c1ph3rj.scanly.domain.model

import `in`.c1ph3rj.scanly.core.ml.CardOrientation

data class PageCaptureDraft(
    val pageId: String,
    val documentId: String,
    val pageIndex: Int,
    val rawImagePath: String,
    val processedImagePath: String,
    val thumbnailPath: String,
    val replacementPageId: String? = null,
    val scanMode: ScanMode = ScanMode.DOCUMENT,
    val idCardPairId: String? = null,
    val idCardSide: IdCardSide? = null,
    /** Which way round the card guide was when the photo was taken. Helps find the card; not stored. */
    val cardOrientation: CardOrientation? = null,
) {
    val isReplacement: Boolean
        get() = replacementPageId != null
}
