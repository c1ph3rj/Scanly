package `in`.c1ph3rj.scanly.data.processing

import `in`.c1ph3rj.scanly.core.ml.BookAnalysis
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.R
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.runCatchingCancellable
import `in`.c1ph3rj.scanly.core.ml.AutomaticDocumentModelSelector
import `in`.c1ph3rj.scanly.core.ml.BookAwareCornerResolver
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.DocumentGateDetector
import `in`.c1ph3rj.scanly.core.ml.DocumentGateClass
import `in`.c1ph3rj.scanly.core.ml.DocumentGatePolicy
import `in`.c1ph3rj.scanly.core.ml.DocumentQuadPolicy
import `in`.c1ph3rj.scanly.core.ml.FlatPageQuadPolicy
import `in`.c1ph3rj.scanly.core.ml.QuadReadiness
import `in`.c1ph3rj.scanly.core.ml.toPixelGrid
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.PageFilterAdjustmentsApplier
import `in`.c1ph3rj.scanly.core.processing.PerspectiveBitmapTransform
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.processing.PageImageProcessor
import `in`.c1ph3rj.scanly.domain.processing.ProcessedPageArtifacts
import `in`.c1ph3rj.scanly.data.storage.DocumentStorageManager
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPageImageProcessor @Inject constructor(
    private val bookAwareCornerResolver: BookAwareCornerResolver,
    private val documentCornerDetector: DocumentCornerDetector,
    private val documentGateDetector: DocumentGateDetector,
    private val automaticDocumentModelSelector: AutomaticDocumentModelSelector,
    private val storageManager: DocumentStorageManager,
    private val settingsRepository: SettingsRepository,
    private val dispatchers: ScanlyDispatchers,
) : PageImageProcessor {

    override suspend fun processCapture(
        rawImagePath: String,
        processedImagePath: String,
        thumbnailPath: String,
        filterPreset: PageFilterPreset,
        filterAdjustments: PageFilterAdjustments,
        scanMode: ScanMode,
        cardOrientation: CardOrientation?,
    ): ProcessedPageArtifacts = process(
        rawImagePath = rawImagePath,
        processedImagePath = processedImagePath,
        thumbnailPath = thumbnailPath,
        cropQuad = null,
        rotationDegrees = 0,
        filterPreset = filterPreset,
        filterAdjustments = filterAdjustments,
        detectDocumentWhenCropQuadMissing = true,
        scanMode = scanMode,
        cardOrientation = cardOrientation,
    )

    override suspend fun reprocessPage(
        rawImagePath: String,
        processedImagePath: String,
        thumbnailPath: String,
        cropQuad: DocumentCornerQuad?,
        rotationDegrees: Int,
        filterPreset: PageFilterPreset,
        filterAdjustments: PageFilterAdjustments,
        detectDocumentWhenCropQuadMissing: Boolean,
        scanMode: ScanMode,
    ): ProcessedPageArtifacts = process(
        rawImagePath = rawImagePath,
        processedImagePath = processedImagePath,
        thumbnailPath = thumbnailPath,
        cropQuad = cropQuad,
        rotationDegrees = rotationDegrees,
        filterPreset = filterPreset,
        filterAdjustments = filterAdjustments,
        detectDocumentWhenCropQuadMissing = detectDocumentWhenCropQuadMissing,
        scanMode = scanMode,
        cardOrientation = null,
    )

    private suspend fun process(
        rawImagePath: String,
        processedImagePath: String,
        thumbnailPath: String,
        cropQuad: DocumentCornerQuad?,
        rotationDegrees: Int,
        filterPreset: PageFilterPreset,
        filterAdjustments: PageFilterAdjustments,
        detectDocumentWhenCropQuadMissing: Boolean,
        scanMode: ScanMode,
        cardOrientation: CardOrientation?,
    ): ProcessedPageArtifacts = withContext(dispatchers.default) {
        // The saved setting decides, not whatever the editor last mirrored.
        PageRestoration.enabled = settingsRepository.getPageRestorationEnabled()
        val exifRotationDegrees = ExifInterface(rawImagePath).rotationDegrees
        val userRotationDegrees = normalizeRotationDegrees(rotationDegrees)
        val decodedBitmap = decodeForProcessing(rawImagePath)
            ?: error(appString(R.string.error_could_not_read_the_page_image))
        val orientedBitmap = rotateBitmapIfNeeded(decodedBitmap, exifRotationDegrees)
        if (orientedBitmap !== decodedBitmap) {
            decodedBitmap.recycle()
        }

        var editorOrientedBitmap: Bitmap? = null
        try {
            editorOrientedBitmap = rotateBitmapIfNeeded(orientedBitmap, userRotationDegrees)
            if (editorOrientedBitmap !== orientedBitmap) {
                orientedBitmap.recycle()
            }

            // Still-image finalize (camera capture + gallery import) always runs corner
            // detection. The semantic gate no longer skips detection — that blocked
            // imports of already-cropped scans and borderline physical pages.
            // Gate only influences review state when no usable quad is found.
            val gateResult = if (
                cropQuad == null &&
                detectDocumentWhenCropQuadMissing &&
                settingsRepository.getDocumentGateEnabled()
            ) {
                runCatching { documentGateDetector.classify(editorOrientedBitmap, reproducible = true) }.getOrNull()
            } else {
                null
            }
            val gateAccepted = gateResult
                ?.acceptsPhysicalDocument(DocumentGatePolicy.POST_PROCESSING_THRESHOLD)
                ?: true
            // Lets Auto pick the Screen look for photos of monitors / phones.
            val screenLikely = gateResult?.let {
                it.predictedClass == DocumentGateClass.DIGITAL_SCREEN &&
                    (it.probabilities[DocumentGateClass.DIGITAL_SCREEN] ?: 0f) >= SCREEN_HINT_THRESHOLD
            } ?: false
            val effectiveCropQuad = if (cropQuad != null) {
                cropQuad
            } else if (detectDocumentWhenCropQuadMissing) {
                detectStillImageQuad(editorOrientedBitmap, scanMode, cardOrientation)
            } else {
                null
            }
            val correctedBitmap = effectiveCropQuad?.let { quad ->
                PerspectiveBitmapTransform.correct(
                    sourceBitmap = editorOrientedBitmap,
                    quad = quad,
                )
            } ?: editorOrientedBitmap.copy(Bitmap.Config.ARGB_8888, false)
            val flatBitmap = flattenBookPageIfEnabled(
                correctedBitmap = correctedBitmap,
                orientedBitmap = editorOrientedBitmap,
                cropQuad = effectiveCropQuad,
                scanMode = scanMode,
            )
            // AI sharpen is the page's own choice; it only changes pages that are actually blurry.
            val pageBitmap = if (filterAdjustments.aiSharpen) {
                PageRestoration.sharpenIfBlurry(flatBitmap)?.also { flatBitmap.recycle() } ?: flatBitmap
            } else {
                flatBitmap
            }
            val profile = runCatchingCancellable {
                OpenCvPageFilterProcessor.analyze(pageBitmap)
            }.getOrNull()?.copy(screenLikely = screenLikely)
            val filtered = OpenCvPageFilterProcessor.applyWithResolvedPreset(
                sourceBitmap = pageBitmap,
                filterPreset = filterPreset,
                profile = profile,
                intensity = filterAdjustments.sanitized().intensity,
            )
            if (pageBitmap !== filtered.bitmap) {
                pageBitmap.recycle()
            }
            val filteredBitmap = filtered.bitmap
            val appliedFilterPreset = filtered.appliedPreset
            val enhancedBitmap = runCatchingCancellable {
                PageFilterAdjustmentsApplier.apply(filteredBitmap, filterAdjustments)
            }.getOrElse {
                filteredBitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
            if (enhancedBitmap !== filteredBitmap) {
                filteredBitmap.recycle()
            }

            try {
                writeBitmap(
                    bitmap = enhancedBitmap,
                    outputPath = processedImagePath,
                )
            } finally {
                enhancedBitmap.recycle()
            }

            val thumbnailResult = storageManager.generatePageThumbnail(
                rawImagePath = processedImagePath,
                thumbnailPath = thumbnailPath,
            )

            val processingState = when {
                effectiveCropQuad != null -> PageProcessingState.PROCESSED
                // No quad and gate rejected: likely not a document page — review.
                !gateAccepted -> PageProcessingState.NEEDS_REVIEW
                else -> PageProcessingState.NEEDS_REVIEW
            }

            ProcessedPageArtifacts(
                processedImagePath = processedImagePath,
                thumbnailPath = thumbnailResult.thumbnailPath,
                cropQuad = effectiveCropQuad,
                rotationDegrees = userRotationDegrees,
                // Persist the concrete filter Auto chose so the editor and reprocess match.
                filterPreset = appliedFilterPreset,
                processingState = processingState,
            )
        } finally {
            editorOrientedBitmap?.takeIf { !it.isRecycled }?.recycle()
            if (!orientedBitmap.isRecycled) {
                orientedBitmap.recycle()
            }
        }
    }

    /**
     * Book pages curve toward the gutter and photographed sheets bend. With AI page restoration on,
     * Book and Document pages are flattened before their look is applied (ID cards never are, and a
     * page that already fills the frame, such as a PDF render or a screenshot, is left as it is). Same inputs give the same page, so a reprocess (new
     * look, rotation or crop) flattens again without anything stored on the page. Falls back to
     * the plain crop when the models are missing or fail.
     */
    private suspend fun flattenBookPageIfEnabled(
        correctedBitmap: Bitmap,
        orientedBitmap: Bitmap,
        cropQuad: DocumentCornerQuad?,
        scanMode: ScanMode,
    ): Bitmap {
        if (cropQuad == null || !BookPageFlattening.appliesTo(scanMode, cropQuad)) return correctedBitmap
        if (!settingsRepository.getPageRestorationEnabled()) return correctedBitmap
        val flattened = BookPageFlattening.flatten(orientedBitmap, cropQuad) ?: return correctedBitmap
        correctedBitmap.recycle()
        return flattened
    }

    override suspend fun detectDocumentCorners(
        rawImagePath: String,
        rotationDegrees: Int,
        scanMode: ScanMode,
    ): DocumentCornerQuad? = withContext(dispatchers.default) {
        val exifRotationDegrees = ExifInterface(rawImagePath).rotationDegrees
        val userRotationDegrees = normalizeRotationDegrees(rotationDegrees)
        val decodedBitmap = decodeForProcessing(rawImagePath) ?: return@withContext null
        val orientedBitmap = rotateBitmapIfNeeded(decodedBitmap, exifRotationDegrees)
        if (orientedBitmap !== decodedBitmap) {
            decodedBitmap.recycle()
        }

        var editorOrientedBitmap: Bitmap? = null
        try {
            editorOrientedBitmap = rotateBitmapIfNeeded(orientedBitmap, userRotationDegrees)
            if (editorOrientedBitmap !== orientedBitmap) {
                orientedBitmap.recycle()
            }
            detectStillImageQuad(editorOrientedBitmap, scanMode, cardOrientation = null)
        } finally {
            editorOrientedBitmap?.takeIf { !it.isRecycled }?.recycle()
            if (!orientedBitmap.isRecycled) {
                orientedBitmap.recycle()
            }
        }
    }

    /**
     * Still-image corner detection aligned with Model Benchmark behaviour:
     * 1) Book-aware resolver in STILL_PROCESS mode (no book-gutter damage, card-friendly aspect)
     * 2) Raw detector fallback if the resolver still drops a usable model quad
     * 3) Full frame instead when the page already fills the image (PDF render, screenshot,
     *    clean scan) — see [FlatPageQuadPolicy]
     */
    private suspend fun detectStillImageQuad(
        bitmap: Bitmap,
        scanMode: ScanMode,
        cardOrientation: CardOrientation?,
    ): DocumentCornerQuad? {
        val quad = detectModelStillImageQuad(bitmap, scanMode, cardOrientation) ?: return null
        if (scanMode != ScanMode.DOCUMENT) return quad
        return runCatchingCancellable {
            FlatPageQuadPolicy.resolve(quad, bitmap.toPixelGrid())
        }.getOrDefault(quad)
    }

    private suspend fun detectModelStillImageQuad(
        bitmap: Bitmap,
        scanMode: ScanMode,
        cardOrientation: CardOrientation?,
    ): DocumentCornerQuad? {
        val selectedModel = if (settingsRepository.getAutomaticModelSelection()) {
            runCatching { automaticDocumentModelSelector.selection().postProcessingModel }
                .getOrDefault(settingsRepository.getPostProcessingModel())
        } else {
            settingsRepository.getPostProcessingModel()
        }

        val resolved = runCatching {
            bookAwareCornerResolver.detect(
                bitmap = bitmap,
                selectedModel = selectedModel,
                readiness = QuadReadiness.STILL_PROCESS,
                bookAnalysis = scanMode.stillBookAnalysis(),
                cardOrientation = cardOrientation,
            ).result.quad
        }.getOrNull()
        if (resolved != null) return resolved

        // Same path the benchmark visualizes: raw model corners. Still readiness already accepts
        // border-touching corners, so anything it rejects (slivers, tiny boxes) is not a page.
        val raw = runCatching {
            documentCornerDetector.detect(bitmap, selectedModel, reproducible = true).quad
        }.getOrNull()
        val frameAspectRatio = bitmap.width.toFloat() / bitmap.height
        return raw?.takeIf { DocumentQuadPolicy.isStillProcessReady(it, frameAspectRatio) }
    }

    private fun decodeForProcessing(path: String): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, boundsOptions)

        val sampleSize = calculateInSampleSize(
            sourceWidth = boundsOptions.outWidth,
            sourceHeight = boundsOptions.outHeight,
            maxDimension = MAX_PROCESSING_DIMENSION,
        )
        val bitmapOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, bitmapOptions) ?: return null

        val longestEdge = maxOf(decoded.width, decoded.height)
        if (longestEdge <= MAX_PROCESSING_DIMENSION) {
            return decoded
        }

        // Power-of-two sampling only lands at or above the target, so finish with an exact,
        // filtered downscale of the longest edge to MAX_PROCESSING_DIMENSION.
        val targetWidth: Int
        val targetHeight: Int
        if (decoded.width >= decoded.height) {
            targetWidth = MAX_PROCESSING_DIMENSION
            targetHeight = (decoded.height * MAX_PROCESSING_DIMENSION / longestEdge).coerceAtLeast(1)
        } else {
            targetHeight = MAX_PROCESSING_DIMENSION
            targetWidth = (decoded.width * MAX_PROCESSING_DIMENSION / longestEdge).coerceAtLeast(1)
        }
        val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }

    /**
     * Largest power of two that keeps the longest edge at or above [maxDimension].
     * Never undershoots the target; the caller finishes with an exact downscale when needed.
     */
    private fun calculateInSampleSize(
        sourceWidth: Int,
        sourceHeight: Int,
        maxDimension: Int,
    ): Int {
        val longestEdge = maxOf(sourceWidth, sourceHeight)
        var sampleSize = 1
        while (longestEdge / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun rotateBitmapIfNeeded(
        bitmap: Bitmap,
        rotationDegrees: Int,
    ): Bitmap {
        if (rotationDegrees == 0) {
            return bitmap
        }
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun writeBitmap(
        bitmap: Bitmap,
        outputPath: String,
    ) {
        val outputFile = File(outputPath)
        outputFile.parentFile?.mkdirs()
        // Encode beside the target and swap it in so a failed write keeps the previous image.
        val tempFile = File("${outputFile.path}.tmp")
        try {
            val compressed = FileOutputStream(tempFile).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, OUTPUT_JPEG_QUALITY, outputStream).also {
                    outputStream.flush()
                }
            }
            check(compressed) { appString(R.string.default_signature_repository_could_not_save_the_image) }
            if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
            }
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private companion object {
        const val MAX_PROCESSING_DIMENSION = 2_800
        const val OUTPUT_JPEG_QUALITY = 94
        const val SCREEN_HINT_THRESHOLD = 0.6f
    }

    private fun normalizeRotationDegrees(rotationDegrees: Int): Int {
        val normalized = rotationDegrees % 360
        return if (normalized < 0) normalized + 360 else normalized
    }

}

/** Book pages keep their gutter trim once saved; ID cards never run it; documents only live. */
private fun ScanMode.stillBookAnalysis(): BookAnalysis = when (this) {
    ScanMode.DOCUMENT -> BookAnalysis.LIVE_ONLY
    ScanMode.ID_CARD -> BookAnalysis.OFF
    ScanMode.BOOK -> BookAnalysis.ALWAYS
}
