package `in`.c1ph3rj.scanly.feature.camera

import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.CardOrientation.LANDSCAPE
import `in`.c1ph3rj.scanly.core.ml.CardOrientation.PORTRAIT
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardOrientationTrackerTest {
    /** Feeds one detection every [frameMillis] and returns the guide after each. */
    private fun run(
        vararg seen: CardOrientation?,
        start: CardOrientation = LANDSCAPE,
        frameMillis: Long = 125L,
    ): List<CardOrientation> {
        val tracker = CardOrientationTracker()
        var guide = start
        return seen.mapIndexed { index, value ->
            guide = tracker.evaluate(value, guide, 1_000L + index * frameMillis)
            guide
        }
    }

    @Test
    fun theGuideStartsLandscapeAndAutomatic() {
        assertEquals(CardGuideState(LANDSCAPE, CardOrientationMode.AUTOMATIC), ScanSessionUiState().cardGuide)
    }

    @Test
    fun aSteadyUprightCardTurnsTheGuideAndALevelOneTurnsItBack() {
        val guides = run(*arrayOf(*Array(5) { PORTRAIT }, *Array(5) { LANDSCAPE }))
        assertEquals(List(4) { LANDSCAPE } + List(5) { PORTRAIT } + LANDSCAPE, guides)
    }

    @Test
    fun aFewFramesAreNotEnoughHoweverFastOrSlowTheyCome() {
        assertTrue(LANDSCAPE in run(PORTRAIT, PORTRAIT, PORTRAIT, frameMillis = 400L).takeLast(1))
        assertEquals(LANDSCAPE, run(*Array(8) { PORTRAIT }, frameMillis = 30L).last())
        assertEquals(PORTRAIT, run(*Array(4) { PORTRAIT }, frameMillis = 400L).last())
    }

    @Test
    fun mixedDetectionsNeverTurnTheGuide() {
        val mixed = Array<CardOrientation?>(60) { if (it % 4 == 3) LANDSCAPE else PORTRAIT }
        assertTrue(run(*mixed).all { it == LANDSCAPE })
    }

    @Test
    fun shortGapsAreBridgedButOldEvidenceIsForgotten() {
        assertEquals(PORTRAIT, run(PORTRAIT, PORTRAIT, null, null, PORTRAIT, PORTRAIT).last())
        assertEquals(LANDSCAPE, run(PORTRAIT, PORTRAIT, PORTRAIT, *arrayOfNulls(8), PORTRAIT).last())
    }

    @Test
    fun aFixedDirectionIsReportedAndAutomaticHasNone() {
        assertEquals(LANDSCAPE, CardOrientationMode.LANDSCAPE.fixed)
        assertEquals(PORTRAIT, CardOrientationMode.PORTRAIT.fixed)
        assertNull(CardOrientationMode.AUTOMATIC.fixed)
    }

    // ── Starting guess ──────────────────────────────────────────────────────────

    @Test
    fun aMissingBackStartsTheWayItsFrontWasAndARetakeTheWayItsPageWas() {
        // 0.5 x 0.6 of a 3:4 photo is an upright ID-1 card; 0.8 x 0.38 a level one.
        val pages = listOf(
            page("f1", "one", IdCardSide.FRONT, rect(0.25f, 0.2f, 0.75f, 0.8f)),
            page("f2", "two", IdCardSide.FRONT, rect(0.1f, 0.31f, 0.9f, 0.69f)),
        )
        assertEquals(PORTRAIT, startingCardOrientation(pages, IdCardCaptureState("one", IdCardSide.BACK), null))
        assertEquals(LANDSCAPE, startingCardOrientation(pages, IdCardCaptureState("two", IdCardSide.BACK), null))
        assertEquals(PORTRAIT, startingCardOrientation(pages, IdCardCaptureState("two", IdCardSide.BACK), "f1"))
        assertNull(startingCardOrientation(pages, IdCardCaptureState(), null))
    }

    private fun rect(left: Float, top: Float, right: Float, bottom: Float) = DocumentCornerQuad(
        NormalizedPoint(left, top), NormalizedPoint(right, top), NormalizedPoint(right, bottom), NormalizedPoint(left, bottom),
    )

    private fun page(id: String, pairId: String, side: IdCardSide, quad: DocumentCornerQuad) = ScanPage(
        id = id,
        documentId = "doc",
        pageIndex = 0,
        rawImagePath = null,
        processedImagePath = null,
        thumbnailPath = null,
        rotationDegrees = 0,
        cropQuad = quad,
        filterPreset = PageFilterPreset.NATURAL_COLOR,
        processingState = PageProcessingState.PROCESSED,
        createdAtMillis = 0,
        updatedAtMillis = 0,
        scanMode = ScanMode.ID_CARD,
        idCardPairId = pairId,
        idCardSide = side,
    )
}
