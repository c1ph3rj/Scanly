package `in`.c1ph3rj.scanly.data.processing

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import `in`.c1ph3rj.scanly.core.engine.PageEngine
import `in`.c1ph3rj.scanly.core.engine.PageLocator
import `in`.c1ph3rj.scanly.core.engine.PagePhotos
import `in`.c1ph3rj.scanly.core.engine.PageRecipe
import `in`.c1ph3rj.scanly.core.ml.AutomaticDocumentModelSelector
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.data.storage.DocumentStorageManager
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.processing.DocumentEngine
import `in`.c1ph3rj.scanly.domain.processing.PageJob
import `in`.c1ph3rj.scanly.domain.processing.PageOutline
import `in`.c1ph3rj.scanly.domain.processing.ProcessedPage
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Connects the page engine to the app: reads the photo, finds the page, lets [PageEngine] make it
 * with the user's settings, and writes the result.
 */
@Singleton
class DefaultDocumentEngine @Inject constructor(
    private val locator: PageLocator,
    private val modelSelector: AutomaticDocumentModelSelector,
    private val storageManager: DocumentStorageManager,
    private val settingsRepository: SettingsRepository,
    private val dispatchers: ScanlyDispatchers,
) : DocumentEngine {

    override suspend fun process(job: PageJob): ProcessedPage = withContext(dispatchers.default) {
        val photo = PagePhotos.read(job.files.raw, job.rotationDegrees)
            ?: error(appString(R.string.error_could_not_read_the_page_image))
        val recipe = try {
            recipeFor(photo, job)
        } catch (error: Throwable) {
            photo.recycle()
            throw error
        }
        // The engine takes the photo over from here.
        val page = PageEngine.render(photo, recipe)
        try {
            PagePhotos.writeJpeg(page.bitmap, File(job.files.processed), PAGE_JPEG_QUALITY)
        } finally {
            page.bitmap.recycle()
        }
        val thumbnail = storageManager.generatePageThumbnail(
            rawImagePath = job.files.processed,
            thumbnailPath = job.files.thumbnail,
        )
        ProcessedPage(
            processedImagePath = job.files.processed,
            thumbnailPath = thumbnail.thumbnailPath,
            cropQuad = recipe.outline,
            rotationDegrees = PagePhotos.normalizeRotation(job.rotationDegrees),
            filterPreset = page.look,
            cleanup = page.cleanup,
            processingState = if (recipe.outline != null) PageProcessingState.PROCESSED else PageProcessingState.NEEDS_REVIEW,
        )
    }

    override suspend fun findOutline(
        rawImagePath: String,
        rotationDegrees: Int,
        scanMode: ScanMode,
    ): DocumentCornerQuad? = withContext(dispatchers.default) {
        val photo = PagePhotos.read(rawImagePath, rotationDegrees) ?: return@withContext null
        try {
            locator.findInPhoto(photo, cornerModel(), scanMode)
        } finally {
            photo.recycle()
        }
    }

    private suspend fun recipeFor(photo: Bitmap, job: PageJob): PageRecipe {
        val search = job.outline as? PageOutline.Find
        return PageRecipe(
            outline = when (val outline = job.outline) {
                is PageOutline.At -> outline.corners
                is PageOutline.Find -> locator.findInPhoto(photo, cornerModel(), job.scanMode, outline.cardOrientation)
                PageOutline.WholePhoto -> null
            },
            look = job.look,
            adjustments = job.adjustments,
            scanMode = job.scanMode,
            cleanUpDocumentsOnly = job.cleanUpDocumentsOnly,
            showsScreen = search != null && settingsRepository.getDocumentGateEnabled() && locator.showsScreen(photo),
        )
    }

    private suspend fun cornerModel(): DocumentCornerModel {
        if (settingsRepository.getAutomaticModelSelection()) {
            runCatchingImageWork { modelSelector.selection().postProcessingModel }.getOrNull()?.let { return it }
        }
        return settingsRepository.getPostProcessingModel()
    }

    private companion object {
        const val PAGE_JPEG_QUALITY = 94
    }
}
