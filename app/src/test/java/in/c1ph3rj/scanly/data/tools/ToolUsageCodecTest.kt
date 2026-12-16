package `in`.c1ph3rj.scanly.data.tools

import `in`.c1ph3rj.scanly.domain.tools.ToolUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolUsageCodecTest {
    @Test
    fun usageAndSlots_surviveARoundTrip() {
        val usage = mapOf(
            "PdfMerge" to ToolUsage(3, 2.718281828459045, 1_800_000_000_000L),
            "Qr" to ToolUsage(1, 1.0E-12, 0L),
        )
        assertEquals(usage, ToolUsageCodec.decodeUsage(ToolUsageCodec.encodeUsage(usage)))
        val slots = listOf("Qr", "PdfMerge", "ScanIdCard")
        assertEquals(slots, ToolUsageCodec.decodeSlots(ToolUsageCodec.encodeSlots(slots)))
    }

    @Test
    fun missingOrDamagedValues_areSkipped() {
        assertTrue(ToolUsageCodec.decodeUsage(null).isEmpty())
        assertTrue(ToolUsageCodec.decodeSlots("").isEmpty())
        assertEquals(
            setOf("Qr"),
            ToolUsageCodec.decodeUsage("Qr|2|1.5|9\nA|x|1|1\nB|1|NaN|1\nC|0|1|1\n|1|1|1\nhalf|1").keys,
        )
    }
}
