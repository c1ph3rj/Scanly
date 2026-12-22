package `in`.c1ph3rj.scanly.core.engine

import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which steps a recipe asks for, and the order they run in. */
class PageRecipeTest {
    private val outline = DocumentCornerQuad(
        NormalizedPoint(0.12f, 0.08f), NormalizedPoint(0.9f, 0.1f),
        NormalizedPoint(0.88f, 0.93f), NormalizedPoint(0.1f, 0.9f),
    )
    private val flatten = PageFilterAdjustments(ai = AiPageTools(flatten = true))
    private val straighten = PageFilterAdjustments(straighten = true)

    @Test
    fun documentAndBookPagesFlattenWhenThePageAsksForIt() {
        for (mode in listOf(ScanMode.DOCUMENT, ScanMode.BOOK)) {
            assertTrue("$mode", PageRecipe(outline, adjustments = flatten, scanMode = mode).flattens)
            assertFalse("$mode", PageRecipe(outline, scanMode = mode).flattens)
        }
    }

    @Test
    fun cardsAndPagesThatFillThePhotoNeverFlatten() {
        assertFalse(PageRecipe(outline, adjustments = flatten, scanMode = ScanMode.ID_CARD).flattens)
        assertFalse(PageRecipe(DocumentCornerQuad.FullFrame, adjustments = flatten).flattens)
        assertFalse(PageRecipe(outline = null, adjustments = flatten).flattens)
    }

    @Test
    fun everythingButCardsIsStraightenedWhenThePageAsksForIt() {
        for (mode in ScanMode.entries) {
            assertEquals("$mode", mode != ScanMode.ID_CARD, PageRecipe(adjustments = straighten, scanMode = mode).straightens)
            assertFalse("$mode", PageRecipe(scanMode = mode).straightens)
        }
    }

    /** Moving a step changes saved pages, so the order is pinned here. */
    @Test
    fun preparationStepsRunInTheirDocumentedOrder() {
        assertEquals(
            listOf(PageSteps.CutOut, PageSteps.Straighten, PageSteps.RemoveShowThrough, PageSteps.Sharpen),
            PageSteps.prepare,
        )
        assertEquals("Only the crop may fail a page", listOf(PageSteps.CutOut), PageSteps.prepare.filter { it.required })
    }

    @Test
    fun aRecipeRunsOnlyTheStepsItAsksFor() {
        fun stepsOf(recipe: PageRecipe) = PageSteps.prepare.filter { it.appliesTo(recipe) }

        assertEquals(emptyList<PageStep<*, *>>(), stepsOf(PageRecipe()))
        assertEquals(listOf(PageSteps.CutOut), stepsOf(PageRecipe(outline)))
        assertEquals(listOf(PageSteps.Straighten), stepsOf(PageRecipe(adjustments = straighten)))
        assertEquals(
            listOf(PageSteps.RemoveShowThrough),
            stepsOf(PageRecipe(adjustments = PageFilterAdjustments(removeShowThrough = true))),
        )
        assertEquals(
            listOf(PageSteps.Sharpen),
            stepsOf(PageRecipe(adjustments = PageFilterAdjustments(ai = AiPageTools(sharpen = true)))),
        )
    }
}
