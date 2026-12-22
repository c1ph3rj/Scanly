package `in`.c1ph3rj.scanly.data.page

import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.data.local.db.entity.ScanPageEntity
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.PageCaptureDraft
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.processing.ProcessedPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ScanPageMappingTest {
    @Test
    fun cropCornersAndAdjustmentsComeBackAsTheyWereSaved() {
        val saved = unprocessed().withPage(processedPage(), ADJUSTMENTS, updatedAtMillis = 30L)

        val page = saved.toDomain()

        assertEquals(CROP, page.cropQuad)
        assertEquals(ADJUSTMENTS, page.filterAdjustments)
        assertEquals("processed.jpg", page.processedImagePath)
        assertEquals("thumb.jpg", page.thumbnailPath)
        assertEquals(90, page.rotationDegrees)
        assertEquals(PageFilterPreset.MAGIC_COLOR, page.filterPreset)
        assertEquals(PageProcessingState.PROCESSED, page.processingState)
        assertEquals(10L, page.createdAtMillis)
        assertEquals(30L, page.updatedAtMillis)
    }

    @Test
    fun aNewPageKeepsWhereItBelongsInTheDocument() {
        val row = unprocessed().copy(deletedAtMillis = 5L, deletedFromIndex = 1)

        val saved = row.withPage(processedPage(), ADJUSTMENTS, updatedAtMillis = 30L)

        assertEquals(row.id, saved.id)
        assertEquals(row.documentId, saved.documentId)
        assertEquals(row.pageIndex, saved.pageIndex)
        assertEquals(row.rawImagePath, saved.rawImagePath)
        assertEquals(row.deletedAtMillis, saved.deletedAtMillis)
        assertEquals(row.deletedFromIndex, saved.deletedFromIndex)
        assertEquals(ScanMode.ID_CARD, saved.toDomain().scanMode)
        assertEquals("card", saved.idCardPairId)
        assertEquals(IdCardSide.BACK, saved.toDomain().idCardSide)
    }

    @Test
    fun aPageWithoutCornersClearsTheOldOnes() {
        val cropped = unprocessed().withPage(processedPage(), ADJUSTMENTS, updatedAtMillis = 30L)

        val whole = cropped.withPage(processedPage().copy(cropQuad = null), ADJUSTMENTS, updatedAtMillis = 40L)

        assertNull(whole.cropQuad)
        assertNull(whole.cropTopLeftX)
        assertNull(whole.cropBottomLeftY)
    }

    @Test
    fun anyMissingCornerValueMeansNoCrop() {
        val row = unprocessed().withPage(processedPage(), ADJUSTMENTS, updatedAtMillis = 30L)
        assertNotNull(row.cropQuad)

        val incomplete = listOf(
            row.copy(cropTopLeftX = null),
            row.copy(cropTopLeftY = null),
            row.copy(cropTopRightX = null),
            row.copy(cropTopRightY = null),
            row.copy(cropBottomRightX = null),
            row.copy(cropBottomRightY = null),
            row.copy(cropBottomLeftX = null),
            row.copy(cropBottomLeftY = null),
        )

        incomplete.forEach { assertNull(it.cropQuad) }
    }

    @Test
    fun aFailedCaptureKeepsThePhotoAndTheStraightenChoice() {
        val row = unprocessed(PageFilterAdjustments(straighten = true)).copy(thumbnailPath = "raw_thumb.jpg")

        assertEquals("raw.jpg", row.rawImagePath)
        assertNull(row.processedImagePath)
        assertEquals("raw_thumb.jpg", row.thumbnailPath)
        assertEquals(0, row.rotationDegrees)
        assertNull(row.cropQuad)
        assertEquals("original", row.filterPreset)
        assertEquals("captured", row.processingState)
        assertEquals(PageFilterAdjustments(straighten = true), row.filterAdjustments)
    }

    @Test
    fun aRetakeKeepsOnlyWhenThePageWasCreated() {
        val edited = unprocessed().withPage(processedPage(), ADJUSTMENTS, updatedAtMillis = 30L)
        val retaken = ProcessedPage(
            processedImagePath = "processed.jpg",
            thumbnailPath = "thumb.jpg",
            cropQuad = DocumentCornerQuad.FullFrame,
            rotationDegrees = 0,
            filterPreset = PageFilterPreset.GRAYSCALE,
            processingState = PageProcessingState.PROCESSED,
        )
        val adjustments = PageFilterAdjustments(straighten = true)

        val row = DRAFT.toUnprocessedEntity(adjustments, createdAtMillis = edited.createdAtMillis, updatedAtMillis = 50L)
            .withPage(retaken, adjustments, updatedAtMillis = 50L)

        assertEquals(edited.id, row.id)
        assertEquals(10L, row.createdAtMillis)
        assertEquals(50L, row.updatedAtMillis)
        assertEquals(0, row.rotationDegrees)
        assertEquals(DocumentCornerQuad.FullFrame, row.cropQuad)
        assertEquals(PageFilterPreset.GRAYSCALE.storageValue, row.filterPreset)
        assertEquals(adjustments, row.filterAdjustments)
    }

    /** Without its models a page is saved as it was, so it must not claim a cleanup it does not have. */
    @Test
    fun aCleanupThatCouldNotRunIsNotStored() {
        val row = unprocessed().withPage(processedPage().copy(cleanup = AiCleanup.OFF), ADJUSTMENTS, updatedAtMillis = 30L)
        assertEquals(ADJUSTMENTS.ai.copy(cleanup = AiCleanup.OFF), row.filterAdjustments.ai)
    }

    private fun unprocessed(adjustments: PageFilterAdjustments = PageFilterAdjustments.Default): ScanPageEntity =
        DRAFT.toUnprocessedEntity(adjustments, createdAtMillis = 10L, updatedAtMillis = 20L)

    private fun processedPage() = ProcessedPage(
        processedImagePath = "processed.jpg",
        thumbnailPath = "thumb.jpg",
        cropQuad = CROP,
        rotationDegrees = 90,
        filterPreset = PageFilterPreset.MAGIC_COLOR,
        processingState = PageProcessingState.PROCESSED,
        cleanup = AiCleanup.CLEAN,
    )

    private companion object {
        val DRAFT = PageCaptureDraft(
            pageId = "page-1",
            documentId = "document-1",
            pageIndex = 2,
            rawImagePath = "raw.jpg",
            processedImagePath = "processed.jpg",
            thumbnailPath = "thumb.jpg",
            scanMode = ScanMode.ID_CARD,
            idCardPairId = "card",
            idCardSide = IdCardSide.BACK,
        )

        // Eight different values, so a swapped corner or axis fails the round trip.
        val CROP = DocumentCornerQuad(
            topLeft = NormalizedPoint(0.11f, 0.12f),
            topRight = NormalizedPoint(0.93f, 0.14f),
            bottomRight = NormalizedPoint(0.95f, 0.96f),
            bottomLeft = NormalizedPoint(0.07f, 0.88f),
        )

        val ADJUSTMENTS = PageFilterAdjustments(
            brightness = 0.1f,
            contrast = -0.2f,
            saturation = 0.3f,
            sharpness = 0.4f,
            intensity = 1.2f,
            ai = AiPageTools(AiCleanup.CLEAN, flatten = true, sharpen = true),
            removeShowThrough = true,
            straighten = false,
        )
    }
}
