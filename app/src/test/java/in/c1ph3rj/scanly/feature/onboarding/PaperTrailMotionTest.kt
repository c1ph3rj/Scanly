package `in`.c1ph3rj.scanly.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperTrailMotionTest {
    @Test fun settledChapterHasOneVisibleCue() {
        for (page in 0..2) for (cue in 0..2) {
            assertEquals(if (page == cue) 1f else 0f, trailCue(page.toFloat(), cue), 0f)
        }
    }

    @Test fun adjacentCuesBlendWithoutBringingInTheThirdChapter() {
        for (i in 0..100) {
            val t = i / 100f
            assertEquals(1f, trailCue(t, 0) + trailCue(t, 1), 0.00001f)
            assertEquals(0f, trailCue(t, 2), 0f)
            assertTrue(trailCue(t + 1f, 2) in 0f..1f)
        }
    }
}
