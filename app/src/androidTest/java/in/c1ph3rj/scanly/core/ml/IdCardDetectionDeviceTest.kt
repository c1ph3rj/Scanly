package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import `in`.c1ph3rj.scanly.core.common.DefaultScanlyDispatchers
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.feature.camera.CaptureModeStrategy
import `in`.c1ph3rj.scanly.feature.camera.CardOrientationTracker
import `in`.c1ph3rj.scanly.testing.CardBackground
import `in`.c1ph3rj.scanly.testing.CardDesign
import `in`.c1ph3rj.scanly.testing.CardPhoto
import `in`.c1ph3rj.scanly.testing.CardScene
import `in`.c1ph3rj.scanly.testing.CardScenes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ID card detection with the real models on freshly drawn cards of many formats; see [CardScenes]. */
class IdCardDetectionDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val resolver = BookAwareCornerResolver(LiteRtDocumentCornerDetector(context, DefaultScanlyDispatchers()))
    private val strategy = CaptureModeStrategy.forMode(ScanMode.ID_CARD)

    @Test
    fun liveFramesWithTheLandscapeGuide() = measureAll(QuadReadiness.LIVE_CAPTURE) { CardOrientation.LANDSCAPE }

    @Test
    fun liveFramesWithTheMatchingGuide() = measureAll(QuadReadiness.LIVE_CAPTURE, ::matching)

    @Test
    fun savedPhotosWithTheMatchingGuide() = measureAll(QuadReadiness.STILL_PROCESS, ::matching)

    @Test
    fun savedPhotosWithoutAGuide() = measureAll(QuadReadiness.STILL_PROCESS) { null }

    private fun matching(scene: CardScene) =
        if (scene.upright) CardOrientation.PORTRAIT else CardOrientation.LANDSCAPE

    private fun measureAll(readiness: QuadReadiness, guide: (CardScene) -> CardOrientation?) = runBlocking {
        val scenes = CardScenes.all() + CardScenes.all(frameWidth = 640, frameHeight = 480).filterIndexed { i, _ -> i % 3 == 0 }
        for (model in listOf(DocumentCornerModel.ACCURATE, DocumentCornerModel.STANDARD)) {
            val hits = sortedMapOf<String, Pair<Int, Int>>()
            var total = 0
            for (scene in scenes) {
                val photo = scene.render()
                val quad = photo.detect(model, readiness, guide(scene))
                val error = quad?.let(photo::error)
                val hit = error != null && error < GOOD_CROP
                if (hit) total++ else Log.i(TAG, "miss $model $readiness ${guide(scene)} error=$error $scene")
                for (key in listOf("ratio ${scene.ratio}", "on ${scene.background}", if (scene.upright) "upright" else "level")) {
                    val (good, all) = hits[key] ?: (0 to 0)
                    hits[key] = (good + if (hit) 1 else 0) to all + 1
                }
            }
            Log.i(TAG, "RESULT $model $readiness ${guide(scenes.last { it.upright })} $total/${scenes.size} " +
                hits.entries.joinToString { "${it.key}: ${it.value.first}/${it.value.second}" })
            assertTrue("$model $readiness: $total of ${scenes.size}", total >= scenes.size * MIN_FOUND)
        }
    }

    /** The whole point of the automatic guide: an upright card is seen while the guide is landscape. */
    @Test
    fun anUprightCardTurnsTheLandscapeGuideAndALevelOneTurnsItBack() = runBlocking {
        for (ratio in listOf(1.35f, 1.586f, 1.8f)) for ((width, height) in listOf(480 to 640, 640 to 480)) {
            var guide = CardOrientation.LANDSCAPE
            val tracker = CardOrientationTracker()
            var now = 0L
            for (upright in listOf(true, false)) {
                val selector = strategy.newCornerSelector()
                repeat(9) { frame ->
                    val photo = CardScene(
                        ratio, upright, CardBackground.WOOD, CardDesign.HEADER_BAND, width, height,
                        fill = 0.9f, degrees = frame * 0.3f, keystone = 0.03f, seed = 40 + frame,
                    ).render()
                    val bitmap = photo.toBitmap()
                    val result = resolver.detect(
                        bitmap, DocumentCornerModel.ACCURATE, QuadReadiness.LIVE_CAPTURE, BookAnalysis.OFF,
                        strategy.quadRules, guide,
                    ).result
                    bitmap.recycle()
                    val tracked = selector.selectTracked(result)
                    now += 125L
                    val seen = tracked.result.quad?.takeIf { tracked.isFresh }?.let { CardOrientation.of(it, photo.aspect) }
                    guide = tracker.evaluate(seen, guide, now)
                }
                assertEquals("$ratio in $width x $height", if (upright) CardOrientation.PORTRAIT else CardOrientation.LANDSCAPE, guide)
            }
        }
    }

    private suspend fun CardPhoto.detect(
        model: DocumentCornerModel,
        readiness: QuadReadiness,
        guide: CardOrientation?,
    ): DocumentCornerQuad? {
        val bitmap = toBitmap()
        try {
            return resolver.detect(bitmap, model, readiness, BookAnalysis.OFF, strategy.quadRules, guide).result.quad
        } finally {
            bitmap.recycle()
        }
    }

    private fun CardPhoto.toBitmap(): Bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)

    private companion object {
        const val TAG = "IdCardDetection"
        const val GOOD_CROP = 0.04f
        const val MIN_FOUND = 0.90f
    }
}
