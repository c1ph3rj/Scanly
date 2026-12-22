package `in`.c1ph3rj.scanly.data.page

import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.data.local.db.entity.ScanPageEntity
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.PageCaptureDraft
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.domain.processing.ProcessedPage

internal fun ScanPageEntity.toDomain(): ScanPage = ScanPage(
    id = id,
    documentId = documentId,
    pageIndex = pageIndex,
    rawImagePath = rawImagePath,
    processedImagePath = processedImagePath,
    thumbnailPath = thumbnailPath,
    rotationDegrees = rotationDegrees,
    cropQuad = cropQuad,
    filterPreset = PageFilterPreset.fromStorage(filterPreset),
    filterAdjustments = filterAdjustments,
    processingState = PageProcessingState.fromStorage(processingState),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    scanMode = ScanMode.fromStorage(scanMode),
    idCardPairId = idCardPairId,
    idCardSide = IdCardSide.fromStorage(idCardSide),
)

/** The stored corners, or null unless all four are complete. */
internal val ScanPageEntity.cropQuad: DocumentCornerQuad?
    get() {
        return DocumentCornerQuad(
            topLeft = pointOrNull(cropTopLeftX, cropTopLeftY) ?: return null,
            topRight = pointOrNull(cropTopRightX, cropTopRightY) ?: return null,
            bottomRight = pointOrNull(cropBottomRightX, cropBottomRightY) ?: return null,
            bottomLeft = pointOrNull(cropBottomLeftX, cropBottomLeftY) ?: return null,
        )
    }

private fun pointOrNull(x: Float?, y: Float?): NormalizedPoint? =
    if (x != null && y != null) NormalizedPoint(x, y) else null

internal val ScanPageEntity.filterAdjustments: PageFilterAdjustments
    get() = PageFilterAdjustments(
        brightness = filterBrightness,
        contrast = filterContrast,
        saturation = filterSaturation,
        sharpness = filterSharpness,
        intensity = filterIntensity,
        straighten = straightenText,
        removeShowThrough = removeShowThrough,
        ai = AiPageTools(AiCleanup.fromStorage(aiCleanup), flatten = aiFlatten, sharpen = filterAiSharpen),
    ).sanitized()

/**
 * The row for a photo no page has been made from yet, and what is saved if making one fails. It
 * starts from scratch even for a retake: the old crop, turn and tweaks belonged to the old photo.
 */
internal fun PageCaptureDraft.toUnprocessedEntity(
    adjustments: PageFilterAdjustments,
    createdAtMillis: Long,
    updatedAtMillis: Long,
): ScanPageEntity = ScanPageEntity(
    id = pageId,
    documentId = documentId,
    pageIndex = pageIndex,
    rawImagePath = rawImagePath,
    processedImagePath = null,
    thumbnailPath = null,
    rotationDegrees = 0,
    cropTopLeftX = null,
    cropTopLeftY = null,
    cropTopRightX = null,
    cropTopRightY = null,
    cropBottomRightX = null,
    cropBottomRightY = null,
    cropBottomLeftX = null,
    cropBottomLeftY = null,
    filterPreset = PageFilterPreset.ORIGINAL.storageValue,
    straightenText = adjustments.straighten,
    filterAiSharpen = adjustments.ai.sharpen,
    aiCleanup = adjustments.ai.cleanup.storageValue,
    aiFlatten = adjustments.ai.flatten,
    processingState = PageProcessingState.CAPTURED.storageValue,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    scanMode = scanMode.storageValue,
    idCardPairId = idCardPairId,
    idCardSide = idCardSide?.storageValue,
)

/** This row showing [page], made with [adjustments]. Where the page belongs does not change. */
internal fun ScanPageEntity.withPage(
    page: ProcessedPage,
    adjustments: PageFilterAdjustments,
    updatedAtMillis: Long,
): ScanPageEntity = copy(
    processedImagePath = page.processedImagePath,
    thumbnailPath = page.thumbnailPath,
    rotationDegrees = page.rotationDegrees,
    cropTopLeftX = page.cropQuad?.topLeft?.x,
    cropTopLeftY = page.cropQuad?.topLeft?.y,
    cropTopRightX = page.cropQuad?.topRight?.x,
    cropTopRightY = page.cropQuad?.topRight?.y,
    cropBottomRightX = page.cropQuad?.bottomRight?.x,
    cropBottomRightY = page.cropQuad?.bottomRight?.y,
    cropBottomLeftX = page.cropQuad?.bottomLeft?.x,
    cropBottomLeftY = page.cropQuad?.bottomLeft?.y,
    filterPreset = page.filterPreset.storageValue,
    filterBrightness = adjustments.brightness,
    filterContrast = adjustments.contrast,
    filterSaturation = adjustments.saturation,
    filterSharpness = adjustments.sharpness,
    filterIntensity = adjustments.intensity,
    filterAiSharpen = adjustments.ai.sharpen,
    aiCleanup = page.cleanup.storageValue,
    aiFlatten = adjustments.ai.flatten,
    straightenText = adjustments.straighten,
    removeShowThrough = adjustments.removeShowThrough,
    processingState = page.processingState.storageValue,
    updatedAtMillis = updatedAtMillis,
)
