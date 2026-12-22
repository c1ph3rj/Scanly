package `in`.c1ph3rj.scanly.core.ml.restore

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.core.engine.PageLooks
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * DEV HARNESS: renders every page in `<app external files>/looks_in/` with Scanly's classic looks and
 * the AI looks (also after Flatten), through the page engine's looks, into `looks_out/`, so the
 * pages can be scored off the device (OCR). Skipped unless `-e looksHarness 1`:
 *
 * ```
 * adb shell am instrument -w -e looksHarness 1 \
 *   -e class in.c1ph3rj.scanly.core.ml.restore.LooksComparisonHarnessTest \
 *   in.c1ph3rj.scanly.test/androidx.test.runner.AndroidJUnitRunner
 * ```
 */
@RunWith(AndroidJUnit4::class)
class LooksComparisonHarnessTest {
    @Test
    fun renderAllLooks() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("looksHarness") == "1")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PageRestoration.install(context)
        val root = checkNotNull(context.getExternalFilesDir(null))
        val input = File(root, "looks_in")
        val output = File(root, "looks_out").apply { mkdirs() }
        val presets = listOf(
            PageFilterPreset.AUTO, PageFilterPreset.MAGIC_COLOR, PageFilterPreset.NATURAL_COLOR,
            PageFilterPreset.GRAYSCALE, PageFilterPreset.BLACK_AND_WHITE,
        )
        val files = input.listFiles().orEmpty().filter { it.extension == "png" }.sortedBy { it.name }
        files.forEachIndexed { index, file ->
            val page = BitmapFactory.decodeFile(file.path) ?: return@forEachIndexed
            val flat = PageRestoration.flatten(page)
            for ((tag, source) in listOf("" to page, "flat_" to flat)) {
                if (source == null) continue
                if (tag.isNotEmpty()) save(source, File(output, "${file.nameWithoutExtension}__flat_ORIGINAL.jpg"))
                val profile = OpenCvPageFilterProcessor.analyze(source)
                for (preset in presets) {
                    val drawn = PageLooks.draw(source, preset) { profile }
                    save(drawn.bitmap, File(output, "${file.nameWithoutExtension}__$tag${preset.name}.jpg"))
                    drawn.bitmap.recycle()
                }
                for (cleanup in AiCleanup.entries - AiCleanup.OFF) {
                    val cleaned = checkNotNull(PageRestoration.cleanUp(source, cleanup))
                    save(cleaned, File(output, "${file.nameWithoutExtension}__${tag}AI_${cleanup.name}.jpg"))
                    cleaned.recycle()
                }
            }
            Log.i(TAG, "${index + 1}/${files.size} ${file.name}")
        }
    }

    private fun save(bitmap: Bitmap, file: File) =
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }

    private companion object {
        const val TAG = "LooksHarness"
    }
}
