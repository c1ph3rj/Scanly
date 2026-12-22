package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.engine.PageEngine
import `in`.c1ph3rj.scanly.core.engine.PageRecipe
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Straightening, show-through removal and content finding on pages drawn for each run. Pictures go to cache. */
@RunWith(AndroidJUnit4::class)
class PageCleanupTest {
    private val output = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "page_cleanup")
        .apply { mkdirs() }

    @Test
    fun tiltedPrintIsLevelledInSeveralScripts() {
        for ((name, words) in SCRIPTS) for (tilt in listOf(-7f, -2f, -0.7f, 0.6f, 3f, 9f)) {
            val page = textPage(words)
            val tilted = tilt(page, tilt)
            val level = PageStraightener.straighten(tilted)
            assertNotNull("$name tilted by $tilt was left alone", level)
            checkNotNull(level)
            assertEquals("$name tilted by $tilt", 0.0, skewOf(level), 0.25)
            assertTrue("$name lost its corners", level.width >= tilted.width && level.height >= tilted.height)
            if (tilt == 3f) level.save("straight_$name").also { tilted.save("tilted_$name") }
        }
    }

    @Test
    fun levelPagesAndPagesWithoutPrintAreLeftAlone() {
        assertNull(PageStraightener.straighten(textPage(SCRIPTS.getValue("latin"))))
        assertNull(PageStraightener.straighten(blankPage()))
        assertNull(PageStraightener.straighten(photo(Random(4))))
        assertNull(PageStraightener.straighten(photo(Random(9))))
        // One slanted line across an otherwise empty page is a drawing, not tilted text.
        assertNull(PageStraightener.straighten(blankPage().also { page ->
            Canvas(page).drawLine(100f, 700f, 1100f, 790f, ink(Color.BLACK).apply { strokeWidth = 6f })
        }))
    }

    @Test
    fun newCornersContinueShadedPaperWithoutASeam() {
        val shaded = tilt(textPage(SCRIPTS.getValue("latin")), 5f).also(::shade)
        val level = checkNotNull(PageStraightener.straighten(shaded)).also { it.save("straight_shaded") }
        // The filled wedge at a corner should be close to the paper just inside it.
        for ((x, y, dx, dy) in listOf(
            intArrayOf(4, 4, 1, 1),
            intArrayOf(level.width - 5, 4, -1, 1),
            intArrayOf(4, level.height - 5, 1, -1),
            intArrayOf(level.width - 5, level.height - 5, -1, -1),
        )) {
            val corner = Color.green(level.getPixel(x, y))
            val inside = Color.green(level.getPixel(x + dx * 110, y + dy * 110))
            assertTrue("Corner $corner vs paper $inside", abs(corner - inside) <= 30)
        }
    }

    @Test
    fun showThroughFadesWhileInkStays() {
        val front = textPage(SCRIPTS.getValue("latin"))
        val page = front.copy(Bitmap.Config.ARGB_8888, true)
        val back = textPage(SCRIPTS.getValue("tamil"), seed = 8)
        Canvas(page).drawBitmap(
            back, Matrix().apply { setScale(-1f, 1f); postTranslate(back.width.toFloat(), 0f) },
            Paint().apply { alpha = 38; maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL) },
        )
        val clean = ShowThroughRemover.remove(page)
        page.save("bleed_before")
        clean.save("bleed_after")

        val before = difference(front, page) { Color.green(it) > 235 }
        val after = difference(front, clean) { Color.green(it) > 235 }
        assertTrue("Show-through $before → $after", before > 1.0 && after < before * 0.35)
        assertTrue("Ink changed", difference(page, clean) { Color.green(it) < 90 } < 2.0)
    }

    /** Blurred show-through between tightly set lines must not be mistaken for a solid area and left as smudges. */
    @Test
    fun blurredShowThroughBetweenLettersLeavesNoSmudges() {
        val front = textPage(SCRIPTS.getValue("tamil"))
        val page = front.copy(Bitmap.Config.ARGB_8888, true)
        val back = textPage(SCRIPTS.getValue("latin"), seed = 5)
        val small = Bitmap.createScaledBitmap(back, WIDTH / 4, HEIGHT / 4, true)
        val soft = Bitmap.createScaledBitmap(small, WIDTH, HEIGHT, true)
        Canvas(page).drawBitmap(
            soft, Matrix().apply { setScale(-1f, 1f); postTranslate(WIDTH.toFloat(), 7f) }, Paint().apply { alpha = 46 },
        )
        val clean = ShowThroughRemover.remove(page)
        page.save("smudge_before")
        clean.save("smudge_after")
        val before = difference(front, page) { Color.green(it) > 243 }
        val after = difference(front, clean) { Color.green(it) > 243 }
        assertTrue("Show-through $before → $after", before > 1.0 && after < before * 0.35)
    }

    @Test
    fun colourShadingAndPencilSurviveShowThroughRemoval() {
        val page = textPage(SCRIPTS.getValue("latin"), lines = 14)
        val canvas = Canvas(page)
        canvas.drawRect(100f, 1100f, 1100f, 1180f, ink(Color.rgb(255, 245, 130)))
        canvas.drawRect(100f, 1250f, 1100f, 1450f, ink(Color.rgb(224, 224, 224)))
        val pencil = ink(Color.rgb(140, 140, 140)).apply { textSize = 48f }
        canvas.drawText("pencil note", 120f, 1560f, pencil)
        val clean = ShowThroughRemover.remove(page).also { it.save("bleed_keep") }

        assertTrue("Highlighter", abs(Color.blue(clean.getPixel(600, 1140)) - 130) < 25)
        assertTrue("Shading", Color.green(clean.getPixel(600, 1350)) < 236)
        val pencilChange = difference(page, clean) { Color.green(it) in 130..150 }
        assertTrue("Pencil changed by $pencilChange", pencilChange < 8.0)
    }

    @Test
    fun cleanupRunsOnlyWhatThePageAsksFor() = runBlocking {
        val page = tilt(textPage(SCRIPTS.getValue("latin")), 3f)
        val straighten = PageFilterAdjustments(straighten = true)
        assertSame(page, PageEngine.prepare(page, PageRecipe()).bitmap)
        assertSame(page, PageEngine.prepare(page, PageRecipe(adjustments = straighten, scanMode = ScanMode.ID_CARD)).bitmap)
        val level = PageEngine.prepare(page, PageRecipe(adjustments = straighten, scanMode = ScanMode.BOOK)).bitmap
        assertTrue(page.isRecycled && !level.isRecycled)
    }

    @Test
    fun contentBoxFollowsTheTextAndIgnoresThePageNumber() {
        val page = blankPage()
        val canvas = Canvas(page)
        val paint = ink(Color.BLACK).apply { textSize = 30f }
        for (line in 0 until 24) canvas.drawText("Every line of this block is just as long", 180f, 260f + line * 50f, paint)
        canvas.drawText("12", 590f, 1640f, paint)
        val content = checkNotNull(PageContentFinder.find(page))
        assertEquals(180f / WIDTH, content.body.left, .01f)
        assertEquals(235f / HEIGHT, content.body.top, .012f)
        assertTrue("The page number is part of the body", content.body.bottom < 1500f / HEIGHT)
        assertTrue("The page number is not in the ink", content.ink.bottom > 1600f / HEIGHT)
        assertTrue(Color.green(content.paperColor) > 235)
        assertNull(PageContentFinder.find(blankPage()))
        assertNull(PageContentFinder.find(photo(Random(3))))
    }

    private fun ink(value: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = value }

    private fun blankPage(): Bitmap =
        Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).apply { eraseColor(PAPER) }

    private fun textPage(words: List<String>, lines: Int = 26, seed: Long = 1): Bitmap {
        val random = Random(seed)
        val page = blankPage()
        val canvas = Canvas(page)
        val paint = ink(Color.rgb(25, 25, 28)).apply { textSize = 34f; typeface = Typeface.SERIF }
        for (line in 0 until lines) {
            val text = StringBuilder()
            val limit = if (line % 6 == 5) 450f else 940f
            while (true) {
                val next = words[random.nextInt(words.size)] + " "
                if (paint.measureText(text.toString() + next) > limit) break
                text.append(next)
            }
            canvas.drawText(text.toString(), 120f, 170f + line * 54f, paint)
        }
        return page
    }

    /** The page as a slightly turned photo crop: paper everywhere, text at an angle. */
    private fun tilt(page: Bitmap, degrees: Float): Bitmap = blankPage().also {
        Canvas(it).drawBitmap(page, Matrix().apply { setRotate(degrees, WIDTH / 2f, HEIGHT / 2f) }, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun shade(page: Bitmap) {
        val pixels = IntArray(page.width * page.height)
        page.getPixels(pixels, 0, page.width, 0, 0, page.width, page.height)
        for (i in pixels.indices) {
            val light = 1f - 0.35f * (i % page.width) / page.width
            val color = pixels[i]
            pixels[i] = Color.rgb((Color.red(color) * light).toInt(), (Color.green(color) * light).toInt(), (Color.blue(color) * light).toInt())
        }
        page.setPixels(pixels, 0, page.width, 0, 0, page.width, page.height)
    }

    private fun photo(random: Random): Bitmap {
        val page = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        canvas.drawColor(Color.rgb(90, 140, 190))
        canvas.save()
        canvas.rotate(3f)
        canvas.drawRect(-200f, 900f, 1500f, 2000f, ink(Color.rgb(70, 110, 60)))
        canvas.restore()
        repeat(60) {
            val angle = random.nextFloat() * 6.28f
            canvas.drawCircle(
                600 + cos(angle) * random.nextInt(600), 850 + sin(angle) * random.nextInt(850),
                20f + random.nextInt(130), ink(Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256))),
            )
        }
        return page
    }

    private fun skewOf(page: Bitmap): Double {
        val rgba = Mat()
        val gray = Mat()
        Utils.bitmapToMat(page, rgba)
        Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
        return PageSkew.estimate(gray).also { rgba.release(); gray.release() }
    }

    /** Mean green difference between two pages over the pixels of [first] that [include] picks. */
    private fun difference(first: Bitmap, second: Bitmap, include: (Int) -> Boolean): Double {
        val a = IntArray(first.width * first.height).also { first.getPixels(it, 0, first.width, 0, 0, first.width, first.height) }
        val b = IntArray(a.size).also { second.getPixels(it, 0, second.width, 0, 0, second.width, second.height) }
        var total = 0.0
        var count = 0
        for (i in a.indices) if (include(a[i])) {
            total += abs(Color.green(a[i]) - Color.green(b[i]))
            count++
        }
        return total / count.coerceAtLeast(1)
    }

    private fun Bitmap.save(name: String) =
        File(output, "$name.jpg").outputStream().use { compress(Bitmap.CompressFormat.JPEG, 90, it) }

    private companion object {
        const val WIDTH = 1200
        const val HEIGHT = 1700
        val PAPER = Color.rgb(248, 246, 240)
        val SCRIPTS = mapOf(
            "latin" to "the invoice records shown above are paid by bank transfer within thirty days please keep this copy".split(" "),
            "tamil" to "இந்த ஆவணம் உங்கள் பதிவுகளுக்காக வழங்கப்படுகிறது தயவுசெய்து பாதுகாப்பாக வைத்திருக்கவும் நன்றி".split(" "),
            "hindi" to "यह दस्तावेज़ आपके रिकॉर्ड के लिए दिया गया है कृपया इसे सुरक्षित रखें धन्यवाद भुगतान बैंक".split(" "),
        )
    }
}
