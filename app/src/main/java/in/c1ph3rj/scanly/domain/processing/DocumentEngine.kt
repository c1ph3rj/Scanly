package `in`.c1ph3rj.scanly.domain.processing

import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode

/**
 * Turns page photos on disk into finished pages. Captures, imports, retakes and edits all go
 * through [process]; the raw photo is only ever read, so any page can be made again from it.
 */
interface DocumentEngine {
    /** Makes the page and its thumbnail. Throws when the photo cannot be read or the page cannot be written. */
    suspend fun process(job: PageJob): ProcessedPage

    /** The page's corners in the photo after EXIF and [rotationDegrees], or null when none is found. */
    suspend fun findOutline(
        rawImagePath: String,
        rotationDegrees: Int,
        scanMode: ScanMode = ScanMode.DOCUMENT,
    ): DocumentCornerQuad?
}

data class PageFiles(val raw: String, val processed: String, val thumbnail: String)

data class PageJob(
    val files: PageFiles,
    val outline: PageOutline = PageOutline.Find(),
    /** The user's turn, on top of the photo's own EXIF rotation. */
    val rotationDegrees: Int = 0,
    val look: PageFilterPreset = PageFilterPreset.AUTO,
    val adjustments: PageFilterAdjustments = PageFilterAdjustments.Default,
    val scanMode: ScanMode = ScanMode.DOCUMENT,
    /** Leave photos and screens without the AI cleanup: it comes from the settings, not from the user's choice for this page. */
    val cleanUpDocumentsOnly: Boolean = false,
)

/** Where the page is in the photo. */
sealed interface PageOutline {
    /** Look for it, helped by which way round the card guide was if there was one. */
    data class Find(val cardOrientation: CardOrientation? = null) : PageOutline

    /** These corners: chosen by the user, or found earlier. */
    data class At(val corners: DocumentCornerQuad) : PageOutline

    /** Keep the whole photo without looking; the page is marked for review. */
    data object WholePhoto : PageOutline
}

data class ProcessedPage(
    val processedImagePath: String,
    val thumbnailPath: String,
    val cropQuad: DocumentCornerQuad?,
    val rotationDegrees: Int,
    /** The look that was drawn. Auto is stored as the look it picked, so later edits match. */
    val filterPreset: PageFilterPreset,
    val processingState: PageProcessingState,
    /** The AI cleanup that was drawn: off when the page was left out or the models could not run. */
    val cleanup: AiCleanup = AiCleanup.OFF,
)
