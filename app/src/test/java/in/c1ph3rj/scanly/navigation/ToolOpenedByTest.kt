package `in`.c1ph3rj.scanly.navigation

import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.pdfTools
import `in`.c1ph3rj.scanly.feature.tools.utilityTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolOpenedByTest {
    private fun opened(route: String, from: String? = ScanlyDestination.Tools.route, opensFile: Boolean = false) =
        toolOpenedBy(route, from, opensFile)

    @Test
    fun everyToolWithAScreen_isRecognisedByItsRoute() {
        (pdfTools + utilityTools).filter { it.route != null }.forEach {
            assertEquals(it.id, opened(it.route!!))
            assertEquals(it.id, opened(it.route!! + "?source={source}"))
        }
        assertEquals(ToolActionId.Qr, opened(ToolsQrDestination.routePattern))
        assertEquals(ToolActionId.PdfMerge, opened("tools/pdf/merge?source={source}&documents={documents}"))
    }

    @Test
    fun otherScreens_areNotTools() {
        listOf("home", "library", "tools", "settings/faq", "document/{documentId}").forEach { assertNull(opened(it)) }
    }

    @Test
    fun reader_showingAFileFromAnotherScreen_isNotAToolOpen() {
        assertEquals(ToolActionId.PdfReader, opened(ToolsPdfReaderDestination.routePattern))
        assertNull(opened(ToolsPdfReaderDestination.routePattern, opensFile = true))
    }

    @Test
    fun signatures_openedWhileSigning_areNotAToolOpen() {
        assertEquals(ToolActionId.Signatures, opened(SignatureManageDestination.route))
        assertNull(opened(SignatureManageDestination.route, from = "tools/pdf/sign?source={source}"))
        assertNull(opened(SignatureManageDestination.route, from = DocumentSignDestination.routePattern))
    }
}
