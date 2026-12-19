package `in`.c1ph3rj.scanly.core.ml.restore

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.core.processing.OpenCvPageFilterProcessor
import `in`.c1ph3rj.scanly.core.processing.expandedBy
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * The page restoration models give the same pages on the phone as the Python reference they were
 * measured with (mean difference within rounding). The fixture is one freshly generated synthetic
 * page photo, made by docres-mobile's `src/scanly_fixture.py`.
 */
@RunWith(AndroidJUnit4::class)
class PageRestorerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext

    private fun fixture(name: String): Bitmap = instrumentation.context.assets.open("restore/$name").use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPremultiplied = false; inScaled = false })!!
    }

    @Test
    fun everyFeatureMatchesThePythonReference() {
        val page = fixture("page.png")
        val failures = ArrayList<String>()
        PageRestorer(app).use { restorer ->
            val results = linkedMapOf(
                "shadow" to { restorer.look(page, PageRestorer.Look.SHADOW_FREE) },
                "clean" to { restorer.look(page, PageRestorer.Look.CLEAN) },
                "bw" to { restorer.look(page, PageRestorer.Look.BLACK_AND_WHITE) },
                "flat" to { restorer.flatten(page) },
                "sharp" to { restorer.sharpen(page) },
            )
            for ((name, run) in results) {
                run() // first call loads the model
                val start = System.nanoTime()
                val got = run()
                val ms = (System.nanoTime() - start) / 1_000_000
                val want = fixture("page_$name.png")
                val difference = if (got.width == want.width && got.height == want.height) meanDifference(got, want) else 999.0
                val line = "$name ${got.width}x${got.height} $ms ms, mean difference ${"%.3f".format(difference)} of 255"
                Log.i(TAG, line)
                if (difference > tolerance(name)) failures += line
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /**
     * Clean stretches the whole page's levels, about 3.6 times on this dark test page, so the
     * shadow step's rounding (0.15 of 255) can grow to about 2 there. Its own arithmetic is checked
     * exactly in [cleanStepMatchesThePythonReferenceExactly].
     */
    private fun tolerance(name: String): Double = if (name == "clean") 2.5 else 1.0

    @Test
    fun cleanStepMatchesThePythonReferenceExactly() {
        PageRestorer(app).use { restorer ->
            val got = restorer.gentleClean(fixture("page_shadow.png"))
            val difference = meanDifference(got, fixture("page_clean.png"))
            Log.i(TAG, "clean step on the Python shadow-free page: mean difference $difference")
            assertTrue("clean step differs by $difference", difference <= 0.05)
        }
    }

    @Test
    fun bookPagesFlattenWithAMarginAroundTheQuad() {
        PageRestoration.install(app)
        val photo = fixture("page.png")
        val quad = DocumentCornerQuad(
            NormalizedPoint(0.1f, 0.1f), NormalizedPoint(0.9f, 0.12f),
            NormalizedPoint(0.88f, 0.9f), NormalizedPoint(0.12f, 0.88f),
        )
        val grown = quad.expandedBy(BookPageFlattening.CROP_MARGIN)
        assertTrue(grown.isConvex())
        assertTrue(grown.topLeft.x < quad.topLeft.x && grown.topLeft.y < quad.topLeft.y)
        assertTrue(grown.bottomRight.x > quad.bottomRight.x && grown.bottomRight.y > quad.bottomRight.y)
        assertEquals(quad.topLeft.x, quad.expandedBy(0f).topLeft.x, 1e-4f)
        // A page that fills the photo cannot grow past it.
        val full = DocumentCornerQuad.FullFrame.expandedBy(BookPageFlattening.CROP_MARGIN)
        assertTrue(full.isNormalized())
        val flattened = BookPageFlattening.flatten(photo, quad)
        assertTrue("book page was not flattened", flattened != null && flattened.width > 0)
    }

    @Test
    fun blurMeasureMatchesThePythonReference() {
        val expected = JSONObject(instrumentation.context.assets.open("restore/page.json").bufferedReader().readText())
            .getDouble("sharpness")
        val measured = PageSharpness.measure(fixture("page.png"))
        Log.i(TAG, "sharpness phone $measured vs Python $expected")
        assertEquals(expected, measured.toDouble(), 6.0)
        assertTrue(PageSharpness.isBlurry(fixture("page.png")))
    }

    @Test
    fun aiLooksRenderThroughTheFilterProcessor() {
        PageRestoration.install(app)
        assertTrue("restoration models are missing from the app", PageRestoration.isAvailable)
        val page = fixture("page.png")
        for (preset in PageFilterPreset.entries.filter { it.isAiRestoration }) {
            val applied = OpenCvPageFilterProcessor.applyWithResolvedPreset(page, preset)
            assertEquals(preset, applied.appliedPreset)
            assertEquals(page.width, applied.bitmap.width)
        }
        val want = fixture("page_shadow.png")
        val got = OpenCvPageFilterProcessor.apply(page, PageFilterPreset.AI_SHADOW_FREE)
        assertTrue(meanDifference(got, want) <= 1.0)
    }

    private fun meanDifference(a: Bitmap, b: Bitmap): Double {
        val n = a.width * a.height
        val p = IntArray(n).also { a.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        val q = IntArray(n).also { b.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        var sum = 0L
        for (i in 0 until n) for (shift in intArrayOf(0, 8, 16)) sum += abs((p[i] shr shift and 255) - (q[i] shr shift and 255))
        return sum / (n * 3.0)
    }

    private companion object {
        const val TAG = "PageRestorerTest"
    }
}
