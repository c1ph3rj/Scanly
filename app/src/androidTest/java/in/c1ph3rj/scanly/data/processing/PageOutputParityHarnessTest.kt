package `in`.c1ph3rj.scanly.data.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.core.common.DefaultScanlyDispatchers
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.data.settings.DefaultSettingsRepository
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.processing.DocumentEngine
import `in`.c1ph3rj.scanly.domain.processing.PageFiles
import `in`.c1ph3rj.scanly.domain.processing.PageJob
import `in`.c1ph3rj.scanly.domain.processing.PageOutline
import `in`.c1ph3rj.scanly.domain.processing.ProcessedPage
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest
import kotlin.random.Random

/**
 * DEV HARNESS: saves freshly generated page photos through the real [DocumentEngine] in every
 * scan mode, with and without AI tools, and writes one line per case with the hash of
 * the saved page, its thumbnail and its metadata. Run it before and after a change to the page
 * engine and compare the files: equal lines mean bit-identical pages.
 *
 * Skipped unless `parityRun` names the run. The app's settings are answered by the test, never changed.
 *
 * ```
 * adb shell am instrument -w -e parityRun before \
 *   -e class in.c1ph3rj.scanly.data.processing.PageOutputParityHarnessTest \
 *   in.c1ph3rj.scanly.test/androidx.test.runner.AndroidJUnitRunner
 * adb shell run-as in.c1ph3rj.scanly cat cache/page_parity/before.txt
 * ```
 */
@RunWith(AndroidJUnit4::class)
class PageOutputParityHarnessTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val lines = ArrayList<String>()

    @Test
    fun recordSavedPages() = runBlocking {
        val run = InstrumentationRegistry.getArguments().getString("parityRun")
        assumeTrue("Runs only with -e parityRun <name>", !run.isNullOrBlank())
        val dir = File(context.cacheDir, "page_parity").apply { mkdirs() }
        PageRestoration.install(context)
        val classic = engine()

        val desk = photo(dir, "desk") { deskPhoto(Random(3), turn = 2.2f) }
        val exif = photo(dir, "exif") { deskPhoto(Random(5), turn = -1.5f) }.also {
            ExifInterface(it.path).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
        }
        val large = photo(dir, "large") { Bitmap.createScaledBitmap(deskPhoto(Random(9), turn = 1f), 3300, 4400, true) }
        val blurry = photo(dir, "blurry") { deskPhoto(Random(3), turn = 2.2f).softened() }
        val flat = photo(dir, "flat") { textPage(Random(11)) }
        val dark = photo(dir, "dark") { Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(24, 26, 30)) } }
        val photos = mapOf("desk" to desk, "exif" to exif, "large" to large, "blurry" to blurry, "flat" to flat, "dark" to dark)

        for ((name, raw) in photos) for (mode in ScanMode.entries) {
            case("capture/$name/$mode/classic", dir) { out, thumb -> classic.processCapture(raw.path, out, thumb, scanMode = mode) }
            if (name in AI_PHOTOS && (mode != ScanMode.BOOK || name == "desk")) {
                case("capture/$name/$mode/ai", dir) { out, thumb -> classic.processCapture(raw.path, out, thumb, scanMode = mode, ai = AiPageTools.NewPage) }
            }
            lines += "detect/$name/$mode ${classic.findOutline(raw.path, 0, mode)}"
            if (name == "desk" || name == "exif") {
                lines += "detect90/$name/$mode ${classic.findOutline(raw.path, 90, mode)}"
            }
        }
        for (orientation in CardOrientation.entries) case("capture/desk/card/$orientation", dir) { out, thumb ->
            classic.processCapture(desk.path, out, thumb, scanMode = ScanMode.ID_CARD, cardOrientation = orientation)
        }

        val crop = DocumentCornerQuad(
            NormalizedPoint(0.16f, 0.13f), NormalizedPoint(0.86f, 0.15f), NormalizedPoint(0.84f, 0.87f), NormalizedPoint(0.14f, 0.85f),
        )
        for ((engine, ai) in listOf("classic" to AiPageTools.Off, "ai" to AiPageTools.NewPage)) {
            for (preset in PageFilterPreset.entries) if (engine == "classic" || preset == PageFilterPreset.AUTO) case("edit/$engine/$preset", dir) { out, thumb ->
                classic.reprocessPage(desk.path, out, thumb, crop, 0, preset, PageFilterAdjustments(ai = ai))
            }
            for (rotation in if (engine == "classic") listOf(90, 180, -90, 450) else listOf(90)) case("edit/$engine/rotate$rotation", dir) { out, thumb ->
                classic.reprocessPage(desk.path, out, thumb, crop, rotation, PageFilterPreset.MAGIC_COLOR, PageFilterAdjustments(ai = ai))
            }
            for ((name, adjustments) in ADJUSTMENTS) if (engine == "classic" || name == "everything") for (mode in ScanMode.entries) if (mode == ScanMode.DOCUMENT || (engine == "classic" && adjustments.straighten)) {
                case("edit/$engine/$name/$mode", dir) { out, thumb ->
                    classic.reprocessPage(blurry.path, out, thumb, crop, 0, PageFilterPreset.AUTO, adjustments.copy(ai = ai.copy(sharpen = adjustments.ai.sharpen)), scanMode = mode)
                }
            }
            case("edit/$engine/fullframe", dir) { out, thumb ->
                classic.reprocessPage(flat.path, out, thumb, DocumentCornerQuad.FullFrame, 0, PageFilterPreset.AUTO, PageFilterAdjustments(ai = ai), detectDocumentWhenCropQuadMissing = false)
            }
            case("edit/$engine/nocrop", dir) { out, thumb ->
                classic.reprocessPage(desk.path, out, thumb, null, 0, PageFilterPreset.AUTO, PageFilterAdjustments(ai = ai), detectDocumentWhenCropQuadMissing = false)
            }
        }
        case("edit/classic/exif+rotate90", dir) { out, thumb ->
            classic.reprocessPage(exif.path, out, thumb, crop, 90, PageFilterPreset.MAGIC_COLOR)
        }
        case("missing", dir) { out, thumb -> classic.processCapture(File(dir, "none.jpg").path, out, thumb) }

        File(dir, "$run.txt").writeText(lines.joinToString("\n", postfix = "\n"))
        Log.i(TAG, "DONE $run: ${lines.size} cases")
        Unit
    }

    private suspend fun case(name: String, dir: File, save: suspend (out: String, thumb: String) -> ProcessedPage) {
        val out = File(dir, "out.jpg").apply { delete() }
        val thumb = File(dir, "thumb.jpg").apply { delete() }
        val started = System.nanoTime()
        val result = runCatching { save(out.path, thumb.path) }
        val millis = (System.nanoTime() - started) / 1_000_000
        lines += result.fold(
            onSuccess = {
                "$name ${sha256(out)} ${sha256(thumb)} ${it.filterPreset} ${it.processingState} ${it.rotationDegrees} ${it.cropQuad}"
            },
            onFailure = { "$name FAILED ${it::class.java.simpleName} written=${out.exists()}" },
        )
        Log.i(TAG, "${lines.last().take(110)} ${millis}ms")
    }

    private fun engine(): DocumentEngine {
        val dispatchers = DefaultScanlyDispatchers()
        val settings = object : SettingsRepository by DefaultSettingsRepository(context, dispatchers) {
            override suspend fun getAutomaticModelSelection() = false
            override suspend fun getPostProcessingModel() = DocumentCornerModel.HIGH
            override suspend fun getDocumentGateEnabled() = true
        }
        return documentEngine(context, settings, dispatchers)
    }

    private suspend fun DocumentEngine.processCapture(
        raw: String,
        out: String,
        thumb: String,
        scanMode: ScanMode = ScanMode.DOCUMENT,
        cardOrientation: CardOrientation? = null,
        ai: AiPageTools = AiPageTools.Off,
    ): ProcessedPage = process(
        PageJob(
            PageFiles(raw, out, thumb), PageOutline.Find(cardOrientation),
            adjustments = PageFilterAdjustments(ai = ai), scanMode = scanMode,
        ),
    )

    private suspend fun DocumentEngine.reprocessPage(
        raw: String,
        out: String,
        thumb: String,
        crop: DocumentCornerQuad?,
        rotation: Int,
        preset: PageFilterPreset,
        adjustments: PageFilterAdjustments = PageFilterAdjustments.Default,
        detectDocumentWhenCropQuadMissing: Boolean = true,
        scanMode: ScanMode = ScanMode.DOCUMENT,
    ): ProcessedPage {
        val outline = when {
            crop != null -> PageOutline.At(crop)
            detectDocumentWhenCropQuadMissing -> PageOutline.Find()
            else -> PageOutline.WholePhoto
        }
        return process(PageJob(PageFiles(raw, out, thumb), outline, rotation, preset, adjustments, scanMode))
    }

    private fun photo(dir: File, name: String, draw: () -> Bitmap): File = File(dir, "$name.jpg").also { file ->
        val bitmap = draw()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bitmap.recycle()
    }

    /** A printed page lying on a dark desk, seen at a slight angle, with the light falling off to one side. */
    private fun deskPhoto(random: Random, turn: Float): Bitmap {
        val page = textPage(random)
        val photo = Bitmap.createBitmap(1500, 2000, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(photo)
        canvas.drawColor(Color.rgb(74, 58, 46))
        val matrix = Matrix()
        val from = floatArrayOf(0f, 0f, 1200f, 0f, 1200f, 1600f, 0f, 1600f)
        val to = floatArrayOf(240f, 262f, 1285f, 296f, 1262f, 1738f, 214f, 1702f)
        matrix.setPolyToPoly(from, 0, to, 0, 4)
        matrix.postRotate(turn, 750f, 1000f)
        canvas.drawBitmap(page, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        canvas.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, 1500f, 700f, Color.argb(0, 0, 0, 0), Color.argb(110, 0, 0, 0), Shader.TileMode.CLAMP)
        })
        page.recycle()
        return photo
    }

    private fun textPage(random: Random): Bitmap {
        val page = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(246, 243, 236)) }
        val canvas = Canvas(page)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(28, 28, 34); textSize = 32f; typeface = Typeface.SERIF }
        canvas.drawText("Invoice ${random.nextInt(1000, 9999)}", 110f, 130f, Paint(ink).apply { textSize = 54f })
        for (line in 0 until 24) {
            val text = StringBuilder()
            while (ink.measureText(text.toString()) < 860f) text.append(WORDS[random.nextInt(WORDS.size)]).append(' ')
            canvas.drawText(text.toString(), 110f, 210f + line * 52f, ink)
        }
        canvas.drawRect(820f, 1470f, 1090f, 1540f, Paint().apply { color = Color.rgb(178, 40, 44) })
        // Faint reversed print, as if from the back of the sheet.
        canvas.save()
        canvas.scale(-1f, 1f, 600f, 0f)
        canvas.drawText("printed on the other side of this sheet", 150f, 1510f, Paint(ink).apply { color = Color.rgb(214, 211, 204) })
        canvas.restore()
        return page
    }

    private fun Bitmap.softened(): Bitmap {
        val small = Bitmap.createScaledBitmap(this, width / 4, height / 4, true)
        return Bitmap.createScaledBitmap(small, width, height, true).also { small.recycle(); recycle() }
    }

    private fun sha256(file: File): String =
        if (!file.exists()) "none" else MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }.take(24)

    private companion object {
        const val TAG = "PageParity"
        /** Photos whose AI output differs in kind: a curved outline, a blurry page, an already flat page. */
        val AI_PHOTOS = setOf("desk", "blurry", "flat")
        val WORDS = "account balance carried forward payment received within thirty days from the date of issue total amount due office".split(' ')
        val ADJUSTMENTS = mapOf(
            "tonal" to PageFilterAdjustments(brightness = 0.2f, contrast = 0.3f, saturation = -0.4f, sharpness = 0.5f),
            "strength" to PageFilterAdjustments(intensity = 0.6f),
            "straighten" to PageFilterAdjustments(straighten = true),
            "cleanup" to PageFilterAdjustments(straighten = true, removeShowThrough = true),
            "everything" to PageFilterAdjustments(0.1f, 0.1f, 0.1f, 0.2f, 1.2f, ai = AiPageTools(sharpen = true), removeShowThrough = true, straighten = true),
        )
    }
}
