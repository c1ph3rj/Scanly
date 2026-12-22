package `in`.c1ph3rj.scanly.core.ml.restore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.exp

class RestorationMathTest {
    @Test
    fun fastExpStaysFarBelowOneColourStep() {
        var x = -20f
        while (x < 20f) {
            val exact = exp(x)
            assertTrue("e^$x", abs(FastExp.of(x) - exact) <= exact * 1e-5f)
            x += .0137f
        }
        assertEquals(1f, FastExp.of(0f), 1e-6f)
        assertEquals(0f, FastExp.of(-300f), 0f)
        assertEquals(Float.POSITIVE_INFINITY, FastExp.of(300f), 0f)
        assertTrue(FastExp.of(Float.NaN).isNaN())
    }

    @Test
    fun areaWeightsCoverEverySourcePixelOnce() {
        for ((source, output) in listOf(2800 to 512, 1000 to 384, 513 to 512, 512 to 512, 320 to 512, 7 to 3, 1 to 4)) {
            val weights = AreaWeights(source, output)
            val covered = FloatArray(source)
            for (i in 0 until output) for (s in weights.start[i]..weights.end[i]) {
                assertTrue("$source to $output", s - weights.start[i] < weights.stride)
                covered[s] += weights.weight[i * weights.stride + s - weights.start[i]]
            }
            for (share in covered) assertEquals("$source to $output", 1f, share, 2e-3f)
            assertEquals(source.toFloat(), weights.total.sum(), source * 1e-3f)
        }
    }
}
