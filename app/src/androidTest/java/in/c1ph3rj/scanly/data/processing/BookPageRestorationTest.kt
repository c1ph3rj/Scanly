package `in`.c1ph3rj.scanly.data.processing

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.common.DefaultScanlyDispatchers
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.data.settings.DefaultSettingsRepository
import `in`.c1ph3rj.scanly.data.text.indra.IndraPageTextRecognizer
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.PageProcessingState
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.processing.DocumentEngine
import `in`.c1ph3rj.scanly.domain.processing.PageFiles
import `in`.c1ph3rj.scanly.domain.processing.PageJob
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * End to end through the real save path ([DocumentEngine.process]) in Book mode:
 * freshly generated, bent and shadowed page photos are saved once with AI page restoration off and
 * once on, and Indra OCR counts how many words of the flat source page each saved page gives back.
 * Fixtures come from docres-mobile's `src/book_fixture.py`. The app's own setting is never changed:
 * the test wraps the settings and only answers the restoration switch itself. Outputs go to cache.
 */
@RunWith(AndroidJUnit4::class)
class BookPageRestorationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun bookPagesAreFlattenedWhenSavedAndReadBetter() = runBlocking {
        PageRestoration.install(context)
        assertTrue("restoration models are missing from the app", PageRestoration.isAvailable)
        val dispatchers = DefaultScanlyDispatchers()
        val realSettings = DefaultSettingsRepository(context, dispatchers)
        fun engine(restoration: Boolean): DocumentEngine {
            val settings = object : SettingsRepository by realSettings {
                override suspend fun getPageRestorationEnabled(): Boolean = restoration
            }
            return documentEngine(context, settings, dispatchers)
        }
        val plain = engine(restoration = false)
        val restored = engine(restoration = true)
        val ocr = IndraPageTextRecognizer(context, dispatchers)
        val dir = File(context.cacheDir, "book_restoration").apply { deleteRecursively(); mkdirs() }
        var wordsOff = 0
        var wordsOn = 0
        var wordsTotal = 0
        try {
            for (i in 0 until PAGES) {
                val photo = copyFixture("book_$i.jpg", dir)
                val reference = words(ocr.recognize(copyFixture("book_${i}_page.png", dir).path).text)
                val results = listOf(false to plain, true to restored).associate { (on, engine) ->
                    val start = System.nanoTime()
                    val saved = engine.process(
                        PageJob(
                            files = PageFiles(
                                raw = photo.path,
                                processed = File(dir, "book_${i}_${if (on) "on" else "off"}.jpg").path,
                                thumbnail = File(dir, "book_${i}_${if (on) "on" else "off"}_thumb.jpg").path,
                            ),
                            look = PageFilterPreset.ORIGINAL,
                            scanMode = ScanMode.BOOK,
                        ),
                    )
                    val ms = (System.nanoTime() - start) / 1_000_000
                    assertEquals("page $i: no page found", PageProcessingState.PROCESSED, saved.processingState)
                    val found = words(ocr.recognize(saved.processedImagePath).text)
                    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        .also { BitmapFactory.decodeFile(saved.processedImagePath, it) }
                    Log.i(TAG, "page $i restoration ${if (on) "on " else "off"}: ${size.outWidth}x${size.outHeight}, $ms ms")
                    on to Pair(found, size.outWidth to size.outHeight)
                }
                val off = (reference intersect results.getValue(false).first).size
                val on = (reference intersect results.getValue(true).first).size
                Log.i(TAG, "page $i: ${reference.size} words on the flat page, read off $off, on $on")
                // Flattening must actually change the saved page.
                assertTrue("page $i was saved unchanged", results.getValue(false).second != results.getValue(true).second)
                wordsOff += off
                wordsOn += on
                wordsTotal += reference.size
            }
        } finally {
            ocr.release()
        }
        Log.i(TAG, "all pages: $wordsTotal words, restoration off $wordsOff, on $wordsOn")
        assertTrue("restoration read fewer words: off $wordsOff, on $wordsOn", wordsOn >= wordsOff)
    }

    private fun copyFixture(name: String, dir: File): File =
        File(dir, name).also { file -> instrumentation.context.assets.open("restore/$name").use { input -> file.outputStream().use { input.copyTo(it) } } }

    /** Distinct words of three or more letters or digits, lower case. */
    private fun words(text: String): Set<String> =
        Regex("[\\p{L}\\p{N}]{3,}").findAll(text.lowercase()).map { it.value }.toSet()

    private companion object {
        const val TAG = "BookPageRestoration"
        const val PAGES = 4
    }
}
