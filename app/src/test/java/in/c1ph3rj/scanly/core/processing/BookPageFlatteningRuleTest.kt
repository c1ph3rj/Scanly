package `in`.c1ph3rj.scanly.core.processing

import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookPageFlatteningRuleTest {
    private val photographedPage = DocumentCornerQuad(
        NormalizedPoint(0.12f, 0.08f), NormalizedPoint(0.9f, 0.1f),
        NormalizedPoint(0.88f, 0.93f), NormalizedPoint(0.1f, 0.9f),
    )

    @Test
    fun bookAndDocumentPagesWithAPageOutlineAreFlattened() {
        assertTrue(BookPageFlattening.appliesTo(ScanMode.BOOK, photographedPage))
        assertTrue(BookPageFlattening.appliesTo(ScanMode.DOCUMENT, photographedPage))
    }

    @Test
    fun idCardsPagesWithoutOutlineAndWholeFramePagesAreLeftAlone() {
        assertFalse(BookPageFlattening.appliesTo(ScanMode.ID_CARD, photographedPage))
        assertFalse(BookPageFlattening.appliesTo(ScanMode.DOCUMENT, null))
        assertFalse(BookPageFlattening.appliesTo(ScanMode.DOCUMENT, DocumentCornerQuad.FullFrame))
        assertFalse(BookPageFlattening.appliesTo(ScanMode.BOOK, DocumentCornerQuad.FullFrame))
    }
}
