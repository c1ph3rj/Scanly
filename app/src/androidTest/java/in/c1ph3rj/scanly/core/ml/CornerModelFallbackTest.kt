package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Which model [BookAwareCornerResolver] tries when the selected one fails. Uses a fake detector, no assets. */
class CornerModelFallbackTest {
    @Test
    fun liteAndStandardFallBackToHigh() {
        for (selected in listOf(DocumentCornerModel.LITE, DocumentCornerModel.STANDARD)) {
            val detector = FakeDetector(failing = setOf(selected))

            val result = detector.resolve(selected).getOrThrow()

            assertEquals(DocumentCornerModel.HIGH, result.model)
            assertNotNull(result.quad)
            assertEquals(listOf(selected, DocumentCornerModel.HIGH), detector.calls)
        }
    }

    @Test
    fun highFallsBackToStandard() {
        val detector = FakeDetector(failing = setOf(DocumentCornerModel.HIGH))

        val result = detector.resolve(DocumentCornerModel.HIGH).getOrThrow()

        assertEquals(DocumentCornerModel.STANDARD, result.model)
        assertNotNull(result.quad)
        assertEquals(listOf(DocumentCornerModel.HIGH, DocumentCornerModel.STANDARD), detector.calls)
    }

    @Test
    fun theSelectedModelsErrorIsThrownWhenTheFallbackFailsToo() {
        for (selected in DocumentCornerModel.entries) {
            val detector = FakeDetector(failing = DocumentCornerModel.entries.toSet())

            val error = detector.resolve(selected).exceptionOrNull()

            assertSame(detector.errors.getValue(selected), error)
            assertEquals(2, detector.calls.size)
        }
    }

    private fun FakeDetector.resolve(selected: DocumentCornerModel): Result<CornerDetectionResult> {
        val bitmap = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888)
        return try {
            runBlocking {
                runCatching {
                    BookAwareCornerResolver(this@resolve)
                        .detect(bitmap, selected, QuadReadiness.STILL_PROCESS)
                        .result
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private class FakeDetector(private val failing: Set<DocumentCornerModel>) : DocumentCornerDetector {
        val calls = mutableListOf<DocumentCornerModel>()

        val errors = DocumentCornerModel.entries.associateWith { ModelFailure(it) }

        override suspend fun detect(frame: DetectionFrame, model: DocumentCornerModel): CornerDetectionResult =
            error("The resolver only passes bitmaps.")

        override suspend fun detect(
            bitmap: Bitmap,
            model: DocumentCornerModel,
            reproducible: Boolean,
        ): CornerDetectionResult {
            calls += model
            if (model in failing) throw errors.getValue(model)
            return CornerDetectionResult(
                quad = DocumentCornerQuad(
                    topLeft = NormalizedPoint(0.12f, 0.12f),
                    topRight = NormalizedPoint(0.88f, 0.12f),
                    bottomRight = NormalizedPoint(0.88f, 0.88f),
                    bottomLeft = NormalizedPoint(0.12f, 0.88f),
                ),
                confidence = 0.99f,
                inferenceTimeMillis = 1L,
                modelName = "fake",
                model = model,
            )
        }
    }

    private class ModelFailure(model: DocumentCornerModel) : Exception("$model failed")
}
