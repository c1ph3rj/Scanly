package `in`.c1ph3rj.scanly.feature.launch

import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ScanlyLaunchRequestTest {
    private val documentId = "3f2b7c1e-9a54-4c7e-8d21-0b6f5a1c9e77"

    @Test
    fun simpleActions_needNoArgument() {
        (ScanlyLaunchAction.entries - ScanlyLaunchAction.Tool - ScanlyLaunchAction.Document).forEach {
            assertEquals(it, ScanlyLaunchRequest.of(it)?.action)
            assertNull(ScanlyLaunchRequest.of(it, toolId = "Qr", documentId = documentId)?.toolId)
        }
    }

    @Test
    fun tool_mustBeKnown() {
        assertEquals(
            ToolActionId.PdfMerge,
            ScanlyLaunchRequest.of(ScanlyLaunchAction.Tool, toolId = "PdfMerge")?.toolId,
        )
        listOf(null, "", "pdfmerge", "Nope").forEach {
            assertNull(ScanlyLaunchRequest.of(ScanlyLaunchAction.Tool, toolId = it))
        }
    }

    @Test
    fun documentId_mustLookLikeOne() {
        assertEquals(
            documentId,
            ScanlyLaunchRequest.of(ScanlyLaunchAction.Document, documentId = documentId)?.documentId,
        )
        listOf(null, "", "../x", "a/b", "a?b=c", "a b", "é", "x".repeat(65)).forEach {
            assertNull(ScanlyLaunchRequest.of(ScanlyLaunchAction.Document, documentId = it))
        }
    }

    @Test
    fun encode_isDifferentForEveryRequest_andDecodesBack() {
        val requests = ScanlyLaunchAction.entries.mapNotNull { ScanlyLaunchRequest.of(it) } +
            ToolActionId.entries.map(ScanlyLaunchRequest::tool) +
            ScanlyLaunchRequest.of(ScanlyLaunchAction.Document, documentId = documentId)!!
        assertEquals(requests.size, requests.map { it.encode() }.toSet().size)
        requests.forEach { assertEquals(it, ScanlyLaunchRequest.decode(it.encode())) }
    }

    @Test
    fun decode_readsActionsSavedByEarlierVersions_andRejectsJunk() {
        assertNotNull(ScanlyLaunchRequest.decode("Scan"))
        listOf(null, "", "Nope", "Tool", "Tool:", "Tool:Nope", "Document", "Document:../x").forEach {
            assertNull(ScanlyLaunchRequest.decode(it))
        }
    }
}
