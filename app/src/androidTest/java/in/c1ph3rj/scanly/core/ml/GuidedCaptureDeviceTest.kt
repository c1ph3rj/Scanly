package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.common.DefaultScanlyDispatchers
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidedCaptureDeviceTest {
    @Test
    fun centeredSubjectOnLargerSheet() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = BookAwareCornerResolver(LiteRtDocumentCornerDetector(context, DefaultScanlyDispatchers()))
        for (card in listOf(true, false)) {
            val bitmap = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint()
            canvas.drawColor(Color.DKGRAY)
            paint.color = Color.LTGRAY
            canvas.drawRect(12f, 24f, 588f, 776f, paint)
            val top = if (card) 249f else 96f
            val left = if (card) 60f else 76f
            paint.color = Color.WHITE
            canvas.drawRect(left, top, 600 - left, 800 - top, paint)
            paint.color = Color.BLACK
            paint.textSize = 19f
            for (i in 1..(if (card) 7 else 16)) {
                canvas.drawText("Scanly sample text 12345", left + 35, top + i * 32, paint)
            }
            for (readiness in QuadReadiness.entries) {
                val result = resolver.detect(bitmap, DocumentCornerModel.HIGH, readiness,
                    if (card) BookAnalysis.OFF else BookAnalysis.ALWAYS)
                val quad = result.result.quad
                val expected = DocumentCornerQuad(
                    NormalizedPoint(left / 600, top / 800), NormalizedPoint(1 - left / 600, top / 800),
                    NormalizedPoint(1 - left / 600, 1 - top / 800), NormalizedPoint(left / 600, 1 - top / 800),
                )
                assertTrue("card=$card $readiness $result", quad != null && quad.maxCornerDistance(expected) < 0.075f)
            }
            bitmap.recycle()
        }
    }

    /** The shutter works anywhere in the frame, so a saved photo must not depend on the guide. */
    @Test
    fun savedPhotosOutsideTheGuideKeepTheirCorners() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = BookAwareCornerResolver(LiteRtDocumentCornerDetector(context, DefaultScanlyDispatchers()))
        val highCard = RectF(90f, 70f, 510f, 335f)
        val landscapePage = RectF(40f, 215f, 560f, 585f)
        for ((subject, analysis) in listOf(highCard to BookAnalysis.OFF, landscapePage to BookAnalysis.ALWAYS)) {
            val bitmap = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint()
            canvas.drawColor(Color.DKGRAY)
            paint.color = Color.WHITE
            canvas.drawRect(subject, paint)
            paint.color = Color.BLACK
            paint.textSize = 19f
            for (line in 1..7) {
                canvas.drawText("Scanly sample text 12345", subject.left + 35, subject.top + line * 32, paint)
            }
            val result = resolver.detect(bitmap, DocumentCornerModel.HIGH, QuadReadiness.STILL_PROCESS, analysis)
            val expected = DocumentCornerQuad(
                NormalizedPoint(subject.left / 600, subject.top / 800), NormalizedPoint(subject.right / 600, subject.top / 800),
                NormalizedPoint(subject.right / 600, subject.bottom / 800), NormalizedPoint(subject.left / 600, subject.bottom / 800),
            )
            val quad = result.result.quad
            assertTrue("$analysis $result", quad != null && quad.maxCornerDistance(expected) < 0.075f)
            bitmap.recycle()
        }
    }
}
