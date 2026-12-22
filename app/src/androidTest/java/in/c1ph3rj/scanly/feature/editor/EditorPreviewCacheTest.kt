package `in`.c1ph3rj.scanly.feature.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.engine.PageEngine
import `in`.c1ph3rj.scanly.core.engine.PagePhotos
import `in`.c1ph3rj.scanly.core.engine.PageRecipe
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The editor, Filters and Adjust show one page, so it is made once; anything that changes it makes it again. */
@RunWith(AndroidJUnit4::class)
class EditorPreviewCacheTest {
    private val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "preview_cache.png")
    private var made = 0

    @Before
    fun setUp() {
        EditorPreviewCache.clear()
        write(Color.rgb(200, 180, 160), 40)
    }

    @After
    fun cleanUp() {
        EditorPreviewCache.clear()
        file.delete()
    }

    @Test
    fun screensShareOnePage() = runBlocking {
        val pages = List(3) { async(Dispatchers.Default) { page() } }.awaitAll()
        assertEquals(1, made)
        pages.forEach { assertSame(pages[0], it) }
    }

    @Test
    fun aChangeMakesTheCleanPageAgain() = runBlocking<Unit> {
        val first = page()
        assertNotSame(first, page(rotation = 90))
        assertNotSame(first, page(recipe = PageRecipe(adjustments = PageFilterAdjustments(straighten = true))))
        assertEquals(3, made)

        val beforeRetake = page()
        write(Color.rgb(20, 40, 60), 48)
        val retaken = page()
        assertNotSame(beforeRetake, retaken)
        assertEquals(48, retaken.page!!.bitmap.width)
    }

    @Test
    fun goingBackToALookDoesNotDrawItAgain() = runBlocking<Unit> {
        val source = page()
        val gray = source.draw(PageFilterPreset.GRAYSCALE, 1f, false)
        assertNotSame(gray, source.draw(PageFilterPreset.GRAYSCALE, .5f, false))
        assertNotSame(gray, source.draw(PageFilterPreset.MAGIC_COLOR, 1f, false))
        assertSame(gray, source.draw(PageFilterPreset.GRAYSCALE, 1f, false))
        assertSame(source.page!!.bitmap, source.draw(PageFilterPreset.ORIGINAL, 1f, false))
    }

    private suspend fun page(rotation: Int = 0, recipe: PageRecipe = PageRecipe()) =
        EditorPreviewCache.page(file.path, rotation, recipe) {
            made++
            EditorPreviewSource(PageEngine.prepare(PagePhotos.readPreview(file.path, rotation)!!, recipe), isProcessedFallback = false)
        }

    private fun write(color: Int, size: Int) {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
