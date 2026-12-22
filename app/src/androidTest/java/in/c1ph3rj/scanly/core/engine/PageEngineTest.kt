package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.core.engine.StepReport.Outcome
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * The editor's preview runs the engine's phases one by one and saving runs them all at once; both
 * must give the same page. Photos are drawn for each run.
 */
@RunWith(AndroidJUnit4::class)
class PageEngineTest {
    private val drawnPhoto by lazy(::documentPhoto)

    @Before
    fun installRestoration() =
        PageRestoration.install(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun phaseByPhaseGivesTheSamePixelsAsSaving() = runBlocking<Unit> {
        val recipes = mapOf(
            "auto" to PageRecipe(OUTLINE),
            "every classic option" to PageRecipe(
                OUTLINE, PageFilterPreset.MAGIC_COLOR, scanMode = ScanMode.BOOK,
                adjustments = PageFilterAdjustments(
                    brightness = .1f, contrast = .2f, saturation = .15f, sharpness = .3f, intensity = 1.2f,
                    removeShowThrough = true, straighten = true,
                ),
            ),
            "whole photo, weaker black and white" to PageRecipe(
                look = PageFilterPreset.BLACK_AND_WHITE, adjustments = PageFilterAdjustments(intensity = .7f),
            ),
            "photo of a screen" to PageRecipe(OUTLINE, showsScreen = true),
            "card" to PageRecipe(
                OUTLINE, PageFilterPreset.NATURAL_COLOR, PageFilterAdjustments(straighten = true), ScanMode.ID_CARD,
            ),
            "original with more contrast" to PageRecipe(
                OUTLINE, PageFilterPreset.ORIGINAL, PageFilterAdjustments(contrast = .2f),
            ),
        )
        for ((name, recipe) in recipes) {
            val saved = PageEngine.render(photo(), recipe)
            val preview = previewOf(recipe)
            assertEquals("$name: look", saved.look, preview.look)
            assertEquals("$name: steps", saved.reports.outcomes(), preview.reports.outcomes())
            assertSamePixels(name, saved.bitmap, preview.bitmap)
        }
    }

    /** The models use several cores and may round the last bit differently, so this one allows for that. */
    @Test
    fun phaseByPhaseMatchesSavingWithAiToolsToo() = runBlocking<Unit> {
        assumeTrue("The restoration models are not in this build", PageRestoration.isAvailable)
        val recipe = PageRecipe(
            OUTLINE, PageFilterPreset.VIVID_COLOR,
            PageFilterAdjustments(ai = AiPageTools(AiCleanup.CLEAN, flatten = true)),
        )
        val saved = PageEngine.render(photo(), recipe)
        val preview = previewOf(recipe)

        assertEquals(AiCleanup.CLEAN, saved.cleanup)
        assertEquals(PageFilterPreset.VIVID_COLOR, saved.look)
        assertEquals(saved.look, preview.look)
        assertEquals(saved.bitmap.width to saved.bitmap.height, preview.bitmap.width to preview.bitmap.height)
        val difference = largestDifference(saved.bitmap.pixels(), preview.bitmap.pixels())
        assertTrue("Pages differ by up to $difference of 255", difference <= 2)
    }

    @Test
    fun prepareTakesOverThePhoto() = runBlocking<Unit> {
        val cropped = photo()
        val page = PageEngine.prepare(cropped, PageRecipe(OUTLINE, adjustments = PageFilterAdjustments(straighten = true)))
        assertTrue("The replaced photo was not recycled", cropped.isRecycled)
        assertFalse(page.bitmap.isRecycled)
        // The photo's text is tilted, so both steps had something to do.
        assertEquals(
            mapOf(
                "cut out" to Outcome.CHANGED, "straighten" to Outcome.CHANGED,
                "show-through" to Outcome.SKIPPED, "sharpen" to Outcome.SKIPPED,
            ),
            page.reports.outcomes(),
        )

        val untouched = photo()
        val whole = PageEngine.prepare(untouched, PageRecipe())
        assertSame(untouched, whole.bitmap)
        assertFalse(untouched.isRecycled)
        assertTrue(whole.reports.all { it.outcome == Outcome.SKIPPED })
    }

    @Test
    fun drawingLeavesThePageReadyForTheNextLook() = runBlocking<Unit> {
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        val before = page.bitmap.pixels()
        val first = PageEngine.draw(page, PageFilterPreset.MAGIC_COLOR).bitmap
        val original = PageEngine.draw(page, PageFilterPreset.ORIGINAL).bitmap

        assertNotSame(page.bitmap, first)
        // Callers recycle what they drew, so even Original must not hand out the page itself.
        assertNotSame(page.bitmap, original)
        assertFalse(page.bitmap.isRecycled)
        assertArrayEquals("Drawing changed the page", before, page.bitmap.pixels())
        assertSamePixels("second draw", first, PageEngine.draw(page, PageFilterPreset.MAGIC_COLOR).bitmap)
    }

    /** The reported look is what gets stored, so drawing that look later must give the same page. */
    @Test
    fun autoReportsTheLookItPicked() = runBlocking<Unit> {
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        val auto = PageEngine.draw(page, PageFilterPreset.AUTO)
        assertTrue("Got ${auto.look}", auto.look != PageFilterPreset.AUTO)
        assertSamePixels("${auto.look}", auto.bitmap, PageEngine.draw(page, auto.look).bitmap)

        val screen = PageEngine.render(photo(), PageRecipe(OUTLINE, showsScreen = true))
        assertEquals(PageFilterPreset.SCREEN, screen.look)
    }

    @Test
    fun withoutModelsThePageIsSavedWithoutItsCleanup() = runBlocking<Unit> {
        val plain = PageEngine.render(photo(), PageRecipe(OUTLINE, PageFilterPreset.MAGIC_COLOR))
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        withoutRestorationModels {
            for (cleanup in AiCleanup.entries - AiCleanup.OFF) {
                assertNull("$cleanup", PageEngine.cleanUp(page, cleanup))
                val saved = PageEngine.render(
                    photo(),
                    PageRecipe(OUTLINE, PageFilterPreset.MAGIC_COLOR, PageFilterAdjustments(ai = AiPageTools(cleanup))),
                )
                assertEquals(AiCleanup.OFF, saved.cleanup)
                assertSamePixels("$cleanup", plain.bitmap, saved.bitmap)
            }
        }
    }

    @Test
    fun theCleanupIsAPageOfItsOwn() = runBlocking<Unit> {
        assumeTrue("The restoration models are not in this build", PageRestoration.isAvailable)
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        val before = page.bitmap.pixels()
        val clean = checkNotNull(PageEngine.cleanUp(page, AiCleanup.CLEAN))

        assertSame(page, PageEngine.cleanUp(page, AiCleanup.OFF))
        assertNotSame(page.bitmap, clean.bitmap)
        assertArrayEquals("Cleaning up changed the page", before, page.bitmap.pixels())
        assertTrue(largestDifference(before, clean.bitmap.pixels()) > 10)

        val thumbnails = PageEngine.cleanUpThumbnails(page)
        assertEquals(AiCleanup.entries.toSet(), thumbnails.keys)
        thumbnails.values.forEach { assertTrue(maxOf(it.width, it.height) <= 320) }
    }

    /** The settings start new pages with a cleanup, but photos and screens must keep their colours. */
    @Test
    fun aCleanupFromTheSettingsLeavesScreensAlone() = runBlocking<Unit> {
        val recipe = PageRecipe(
            OUTLINE, adjustments = PageFilterAdjustments(ai = AiPageTools(AiCleanup.NO_SHADOW)), cleanUpDocumentsOnly = true,
        )
        assertEquals(AiCleanup.OFF, PageEngine.render(photo(), recipe.copy(showsScreen = true)).cleanup)
        assumeTrue("The restoration models are not in this build", PageRestoration.isAvailable)
        assertEquals(AiCleanup.NO_SHADOW, PageEngine.render(photo(), recipe).cleanup)
    }

    @Test
    fun toneOnlyMakesANewImageWhenItChangesSomething() = runBlocking<Unit> {
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        val drawn = PageEngine.draw(page, PageFilterPreset.MAGIC_COLOR).bitmap
        val belongsToOtherPhases = PageFilterAdjustments(
            intensity = .5f, ai = AiPageTools(AiCleanup.CLEAN, flatten = true, sharpen = true), removeShowThrough = true, straighten = true,
        )
        assertSame(drawn, PageEngine.tone(drawn, PageFilterAdjustments.Default))
        assertSame(drawn, PageEngine.tone(drawn, belongsToOtherPhases))

        val darker = PageEngine.tone(drawn, PageFilterAdjustments(brightness = -.3f))
        assertNotSame(drawn, darker)
        assertFalse(drawn.isRecycled)
        assertTrue(largestDifference(drawn.pixels(), darker.pixels()) > 10)
    }

    @Test
    fun originalKeepsEveryPixel() = runBlocking<Unit> {
        val before = photo()
        val page = PageEngine.render(photo(), PageRecipe(look = PageFilterPreset.ORIGINAL))
        assertEquals(PageFilterPreset.ORIGINAL, page.look)
        assertSamePixels("original", before, page.bitmap)
    }

    @Test
    fun thumbnailsCoverEveryLookAndStaySmall() = runBlocking<Unit> {
        val looks = PageFilterPreset.entries
        val page = PageEngine.prepare(photo(), PageRecipe(OUTLINE))
        val thumbnails = PageEngine.drawThumbnails(page, looks)

        assertEquals(looks.toSet(), thumbnails.keys)
        for ((look, image) in thumbnails) {
            assertFalse("$look was recycled", image.isRecycled)
            assertTrue("$look is ${image.width}x${image.height}", maxOf(image.width, image.height) <= 320)
        }
        assertFalse(page.bitmap.isRecycled)
        val auto = PageEngine.draw(page, PageFilterPreset.AUTO).look
        assertSamePixels("Auto shows $auto", thumbnails.getValue(auto), thumbnails.getValue(PageFilterPreset.AUTO))

        val small = PageEngine.prepare(Bitmap.createScaledBitmap(drawnPhoto, 180, 240, true), PageRecipe())
        val original = PageEngine.drawThumbnails(small, listOf(PageFilterPreset.ORIGINAL)).getValue(PageFilterPreset.ORIGINAL)
        assertEquals("A small page is not enlarged", 180 to 240, original.width to original.height)
        assertFalse(small.bitmap.isRecycled)
    }

    /** What the editor shows: the same phases, one at a time. */
    private suspend fun previewOf(recipe: PageRecipe): RenderedPage {
        val page = PageEngine.prepare(photo(), recipe)
        val adjustments = recipe.adjustments
        val clean = checkNotNull(PageEngine.cleanUp(page, adjustments.ai.cleanup, adjustments.cleanupStrength(recipe.look)))
        val drawn = PageEngine.draw(clean, recipe.look, adjustments.intensity)
        return RenderedPage(PageEngine.tone(drawn.bitmap, recipe.adjustments), drawn.look, page.reports)
    }

    /** The app checks for its models once per process, so the answer is changed and then put back. */
    private inline fun withoutRestorationModels(block: () -> Unit) {
        val present = PageRestoration::class.java.getDeclaredField("modelsPresent").apply { isAccessible = true }
        val before = present.get(PageRestoration)
        present.set(PageRestoration, false)
        try {
            assertFalse(PageRestoration.isAvailable)
            block()
        } finally {
            present.set(PageRestoration, before)
        }
    }

    private fun List<StepReport>.outcomes() = associate { it.name to it.outcome }

    private fun assertSamePixels(what: String, expected: Bitmap, actual: Bitmap) {
        assertEquals("$what: size", expected.width to expected.height, actual.width to actual.height)
        assertArrayEquals("$what: pixels", expected.pixels(), actual.pixels())
    }

    private fun largestDifference(first: IntArray, second: IntArray): Int {
        var largest = 0
        for (i in first.indices) for (shift in SHIFTS) {
            largest = maxOf(largest, abs((first[i] shr shift and 255) - (second[i] shr shift and 255)))
        }
        return largest
    }

    private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

    /** The engine takes its photo over, so every run gets its own copy. */
    private fun photo(): Bitmap = drawnPhoto.copy(Bitmap.Config.ARGB_8888, false)

    /** A printed page with slightly tilted text, lying at an angle on a dark desk in uneven light. */
    private fun documentPhoto(): Bitmap {
        val page = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        Canvas(page).apply {
            drawColor(Color.rgb(248, 246, 240))
            rotate(3f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 32f; typeface = Typeface.SERIF }
            for (line in 0 until 22) {
                ink.color = if (line == 0) Color.rgb(190, 30, 40) else Color.rgb(25, 25, 28)
                val words = List(if (line % 6 == 5) 4 else 9) { WORDS[(line * 5 + it * 3) % WORDS.size] }
                drawText(words.joinToString(" "), 110f, 150f + line * 52f, ink)
            }
        }
        val photo = Bitmap.createBitmap(PHOTO_WIDTH, PHOTO_HEIGHT, Bitmap.Config.ARGB_8888)
        val width = PAGE_WIDTH.toFloat()
        val height = PAGE_HEIGHT.toFloat()
        val lay = Matrix().apply {
            setPolyToPoly(floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height), 0, CORNERS, 0, 4)
        }
        Canvas(photo).apply {
            drawColor(Color.rgb(54, 58, 63))
            drawBitmap(page, lay, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            drawPaint(Paint().apply {
                shader = LinearGradient(
                    0f, 0f, PHOTO_WIDTH.toFloat(), PHOTO_HEIGHT.toFloat(),
                    Color.TRANSPARENT, Color.argb(70, 0, 0, 0), Shader.TileMode.CLAMP,
                )
            })
        }
        page.recycle()
        return photo
    }

    private companion object {
        const val PAGE_WIDTH = 1_000
        const val PAGE_HEIGHT = 1_400
        const val PHOTO_WIDTH = 1_200
        const val PHOTO_HEIGHT = 1_600
        val SHIFTS = intArrayOf(0, 8, 16)
        val WORDS = "the invoice records shown above are paid by bank transfer within thirty days please keep this copy".split(" ")

        /** The page's corners in the photo, in pixels: top left, top right, bottom right, bottom left. */
        val CORNERS = floatArrayOf(90f, 110f, 1_100f, 80f, 1_120f, 1_500f, 80f, 1_520f)
        val OUTLINE = List(4) { NormalizedPoint(CORNERS[it * 2] / PHOTO_WIDTH, CORNERS[it * 2 + 1] / PHOTO_HEIGHT) }
            .let { (topLeft, topRight, bottomRight, bottomLeft) ->
                DocumentCornerQuad(topLeft, topRight, bottomRight, bottomLeft)
            }
    }
}
