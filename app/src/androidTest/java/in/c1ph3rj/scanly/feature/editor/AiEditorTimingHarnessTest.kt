package `in`.c1ph3rj.scanly.feature.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.Log
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.core.engine.PageEngine
import `in`.c1ph3rj.scanly.core.engine.PagePhotos
import `in`.c1ph3rj.scanly.core.engine.PageRecipe
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestorer
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * DEV HARNESS: how long the AI looks take, on a freshly generated 12 MP photo of a page. Logs one
 * line per wait; run it before and after a change. Skipped unless `aiTiming` is set.
 *
 * ```
 * adb shell am instrument -w -e aiTiming before \
 *   -e class in.c1ph3rj.scanly.feature.editor.AiEditorTimingHarnessTest \
 *   in.c1ph3rj.scanly.test/androidx.test.runner.AndroidJUnitRunner
 * adb logcat -d -s AiTiming
 * ```
 */
@RunWith(AndroidJUnit4::class)
class AiEditorTimingHarnessTest {
    @get:Rule val composeRule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val run = InstrumentationRegistry.getArguments().getString("aiTiming")
    private val file = File(context.cacheDir, "ai_timing.jpg")

    @Before
    fun setUp() {
        assumeTrue("Runs only with -e aiTiming <name>", !run.isNullOrBlank())
        PageRestoration.install(context)
        val photo = photo()
        file.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        photo.recycle()
    }

    @After
    fun cleanUp() {
        file.delete()
    }

    /** What the user waits for: open the editor, Filters, a filter, each AI cleanup, back, Adjust, the strength slider. */
    @Test
    fun editorWaits() {
        val screen = mutableStateOf("")
        val look = mutableStateOf(PageFilterPreset.AUTO)
        val adjustments = mutableStateOf(PageFilterAdjustments.Default)
        var shown: Any? = null
        var thumbnails = false
        fun use(cleanup: AiCleanup) { adjustments.value = PageFilterAdjustments(ai = AiPageTools(cleanup, flatten = true)) }
        use(AiCleanup.NO_SHADOW)
        composeRule.setContent {
            if (screen.value.isNotEmpty()) key(screen.value) {
                val source by rememberEditorPreviewSource(file.path, null, 0, OUTLINE, adjustments.value, ScanMode.DOCUMENT)
                val drawn = rememberEditorFilteredBitmap(
                    rememberCleanedUpSource(source, adjustments.value.ai.cleanup), look.value, adjustments.value.intensity,
                )
                val preview = rememberEditorAdjustedPreview(source, look.value, drawn, adjustments.value)
                val pictures = if (screen.value == "filters") rememberFilterPreviewBitmaps(rememberCleanedUpSource(source, adjustments.value.ai.cleanup)).value else null
                val state = if (preview is EditorPreview.Ready && drawn != null) Triple(screen.value, look.value, adjustments.value) else null
                SideEffect {
                    shown = state
                    thumbnails = pictures?.isLoading == false
                }
            }
        }
        fun step(name: String, waitForThumbnails: Boolean = false, change: () -> Unit) {
            val started = System.nanoTime()
            composeRule.runOnUiThread { change() }
            val wanted = Triple(screen.value, look.value, adjustments.value)
            composeRule.waitUntil(120_000) { shown == wanted }
            log("editor: $name", started)
            if (waitForThumbnails) {
                composeRule.waitUntil(120_000) { thumbnails }
                log("editor: $name, all thumbnails", started)
            }
        }
        step("open") { screen.value = "editor" }
        step("open Filters", waitForThumbnails = true) { screen.value = "filters" }
        step("Magic Color") { look.value = PageFilterPreset.MAGIC_COLOR }
        step("AI Clean") { use(AiCleanup.CLEAN) }
        step("AI B&W") { use(AiCleanup.BLACK_AND_WHITE) }
        step("AI Clean again") { use(AiCleanup.CLEAN) }
        step("back to editor") { screen.value = "editor" }
        step("open Adjust") { screen.value = "adjust" }
        for (strength in listOf(.9f, .8f, .7f)) step("strength $strength") {
            adjustments.value = adjustments.value.copy(intensity = strength)
        }
    }

    @Test
    fun savingAndStages() = runBlocking {
        repeat(3) { round ->
            for (cleanup in listOf(AiCleanup.OFF, AiCleanup.CLEAN, AiCleanup.BLACK_AND_WHITE)) {
                for (flatten in listOf(false, true)) {
                    val started = System.nanoTime()
                    val page = PageEngine.render(PagePhotos.read(file.path)!!, PageRecipe(OUTLINE, PageFilterPreset.MAGIC_COLOR, PageFilterAdjustments(ai = AiPageTools(cleanup, flatten))))
                    log("save $round: $cleanup flatten=$flatten ${page.bitmap.width}x${page.bitmap.height} ${page.reports.filter { it.millis > 0 }.map { "${it.name}=${it.millis}" }}", started)
                    page.bitmap.recycle()
                }
            }
        }
        val page = PagePhotos.read(file.path)!!
        repeat(3) { round ->
            PageRestoration.withRestorer { restorer ->
                val a = System.nanoTime()
                val maps = restorer.predictMaps(page)
                log("stage $round: maps", a)
                for (look in aiLooks) {
                    val b = System.nanoTime()
                    restorer.renderLook(page, maps, look).recycle()
                    log("stage $round: draw $look ${page.width}x${page.height}", b)
                }
                val c = System.nanoTime()
                val grid = restorer.predictGrid(page)
                log("stage $round: warp grid", c)
                val d = System.nanoTime()
                restorer.flatten(page, grid).recycle()
                log("stage $round: warp remap", d)
            }
        }
        val small = PagePhotos.readPreview(file.path)!!
        val e = System.nanoTime()
        PageRestoration.withRestorer { it.sharpen(small) }
        log("stage: sharpen ${small.width}x${small.height}", e)
    }

    private val aiLooks = PageRestorer.Look.entries

    private fun log(what: String, started: Long) {
        Log.i("AiTiming", "$run | $what | ${(System.nanoTime() - started) / 1_000_000} ms")
    }

    private fun photo(): Bitmap {
        val page = Bitmap.createBitmap(2_100, 2_970, Bitmap.Config.ARGB_8888)
        Canvas(page).apply {
            drawColor(Color.rgb(247, 244, 238))
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 52f; color = Color.rgb(28, 28, 34) }
            for (line in 0 until 34) {
                drawText(List(11) { WORDS[(line * 5 + it * 3) % WORDS.size] }.joinToString(" "), 170f, 260f + line * 76f, ink)
            }
        }
        val photo = Bitmap.createBitmap(3_000, 4_000, Bitmap.Config.ARGB_8888)
        val lay = Matrix().apply { setPolyToPoly(floatArrayOf(0f, 0f, 2_100f, 0f, 2_100f, 2_970f, 0f, 2_970f), 0, CORNERS, 0, 4) }
        Canvas(photo).apply {
            drawColor(Color.rgb(70, 56, 46))
            drawBitmap(page, lay, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            drawPaint(Paint().apply {
                shader = LinearGradient(0f, 0f, 3_000f, 2_500f, Color.TRANSPARENT, Color.argb(120, 0, 0, 0), Shader.TileMode.CLAMP)
            })
        }
        page.recycle()
        return photo
    }

    private companion object {
        val WORDS = "account balance carried forward payment received within thirty days from the date of issue".split(' ')
        val CORNERS = floatArrayOf(260f, 300f, 2_730f, 240f, 2_800f, 3_740f, 210f, 3_790f)
        val OUTLINE = List(4) { NormalizedPoint(CORNERS[it * 2] / 3_000f, CORNERS[it * 2 + 1] / 4_000f) }
            .let { (a, b, c, d) -> DocumentCornerQuad(a, b, c, d) }
    }
}
