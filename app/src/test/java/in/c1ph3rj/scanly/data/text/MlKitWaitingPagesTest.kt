package `in`.c1ph3rj.scanly.data.text

import `in`.c1ph3rj.scanly.data.local.db.dao.PendingTextPageRow
import `in`.c1ph3rj.scanly.data.local.db.entity.PageTextEntity
import `in`.c1ph3rj.scanly.domain.model.MlKitState
import `in`.c1ph3rj.scanly.domain.model.OcrEngine
import `in`.c1ph3rj.scanly.domain.model.OcrFallbackReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class MlKitWaitingPagesTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val rows = ConcurrentHashMap<String, PageTextEntity>()
    private val enqueued = AtomicInteger()
    private val module = FakeMlKitModule()
    private val waitingPages = MlKitWaitingPages(
        hasWaitingPages = { rows.values.any(::isWaiting) },
        markWaitingPagesStale = {
            // One step, like the UPDATE it stands for.
            synchronized(rows) {
                val waiting = rows.values.filter(::isWaiting)
                waiting.forEach { rows[it.pageId] = it.copy(sourceUpdatedAtMillis = -1) }
                waiting.size
            }
        },
        enqueueIndexing = { enqueued.incrementAndGet() },
        module = module,
        scope = scope,
    )

    @After
    fun tearDown() = scope.cancel()

    /** Same rule as the two waiting-page queries in PageTextDao. */
    private fun isWaiting(row: PageTextEntity) =
        row.fallbackReason == "ML_KIT_NOT_READY" && row.sourceUpdatedAtMillis != -1L

    private fun isPending(page: PendingTextPageRow) =
        rows[page.pageId]?.sourceUpdatedAtMillis != page.updatedAtMillis

    private fun store(page: PendingTextPageRow, recognized: RecognizedPage?) {
        rows[page.pageId] = pageTextRow(page, rows[page.pageId], recognized, nowMillis = 500)
    }

    @Test
    fun waitingRow_isUpToDateSoTheIndexerLeavesItAlone() = runBlocking {
        val page = source("p")
        store(page, waiting(OcrEngine.INDRA))

        assertTrue(!isPending(page))
        repeat(3) { waitingPages.check() }

        assertTrue(!isPending(page))
        assertEquals(0, enqueued.get())
        assertEquals("ML_KIT_NOT_READY", rows.getValue("p").fallbackReason)
        assertNull(rows.getValue("p").engine)
    }

    @Test
    fun becomingReady_queuesOnlyWaitingRowsOnce() = runBlocking {
        val waiting = source("waiting")
        val read = source("read")
        val noText = source("noText")
        store(waiting, waiting(OcrEngine.ML_KIT))
        store(read, read("hello", OcrEngine.INDRA))
        store(noText, null)
        waitingPages.start()

        module.state.value = MlKitState.READY
        val deadline = System.currentTimeMillis() + 3_000
        while (enqueued.get() == 0 && System.currentTimeMillis() < deadline) delay(10)

        assertTrue(isPending(waiting))
        assertTrue(!isPending(read))
        assertTrue(!isPending(noText))
        repeat(3) { waitingPages.check() }
        assertEquals(1, enqueued.get())

        store(waiting, read("found it", OcrEngine.ML_KIT))
        waitingPages.check()
        assertEquals(1, enqueued.get())
        assertEquals("found it", rows.getValue("waiting").searchText)
        assertNull(rows.getValue("waiting").fallbackReason)
    }

    @Test
    fun check_asksForMlKitOnlyWhenAPageWaits() = runBlocking {
        waitingPages.check()
        assertEquals(0, module.requests)

        store(source("p"), waiting(OcrEngine.INDRA))
        waitingPages.check()
        assertEquals(1, module.requests)
    }

    @Test
    fun rowStoredJustAfterMlKitBecameReady_isQueued() = runBlocking {
        val page = source("p")
        module.state.value = MlKitState.READY
        store(page, waiting(OcrEngine.INDRA))

        waitingPages.onPageStored()

        assertTrue(isPending(page))
        assertEquals(1, enqueued.get())
    }

    @Test
    fun forcedReRead_keepsTextAndEditsWhileWaiting() {
        val page = source("p")
        store(page, read("old text", OcrEngine.INDRA))
        rows["p"] = rows.getValue("p").copy(userText = "my edit", searchText = "my edit")

        store(page, waiting(OcrEngine.ML_KIT))
        assertKeptText()

        // The same after "Re-read existing pages", which clears the row's timestamp.
        rows["p"] = rows.getValue("p").copy(sourceUpdatedAtMillis = -1)
        store(page, waiting(OcrEngine.ML_KIT))
        assertKeptText()
    }

    private fun assertKeptText() {
        val row = rows.getValue("p")
        assertEquals("old text", row.recognizedText)
        assertEquals("my edit", row.userText)
        assertEquals("my edit", row.searchText)
        assertEquals("INDRA", row.engine)
        assertEquals("ML_KIT", row.requestedEngine)
        assertEquals("ML_KIT_NOT_READY", row.fallbackReason)
        assertEquals(100L, row.sourceUpdatedAtMillis)
    }

    @Test
    fun changedImage_dropsTheOldTextButKeepsTheEdit() {
        store(source("p"), read("old text", OcrEngine.INDRA))
        rows["p"] = rows.getValue("p").copy(userText = "my edit")

        store(source("p", updatedAt = 900), waiting(OcrEngine.INDRA))

        val row = rows.getValue("p")
        assertEquals("", row.recognizedText)
        assertEquals("my edit", row.userText)
        assertEquals("my edit", row.searchText)
        assertEquals(900L, row.sourceUpdatedAtMillis)
    }
}

private fun source(id: String, updatedAt: Long = 100) = PendingTextPageRow(
    pageId = id,
    documentId = "d",
    pageIndex = 0,
    processedImagePath = "$id.jpg",
    rawImagePath = null,
    updatedAtMillis = updatedAt,
)

private fun read(text: String, engine: OcrEngine) =
    RecognizedPage(text = text, blocks = emptyList(), imageWidth = 10, imageHeight = 10, engine = engine)

private fun waiting(requested: OcrEngine) = RecognizedPage(
    text = "",
    blocks = emptyList(),
    imageWidth = 0,
    imageHeight = 0,
    engine = null,
    requestedEngine = requested,
    fallbackReason = OcrFallbackReason.ML_KIT_NOT_READY,
)

private class FakeMlKitModule : MlKitModule {
    override val state = MutableStateFlow(MlKitState.NOT_DOWNLOADED)
    var requests = 0

    override suspend fun refresh(): MlKitState = state.value

    override suspend fun requestDownload(userInitiated: Boolean): MlKitState {
        requests++
        return state.value
    }

    override fun markUnusable() {
        state.value = MlKitState.FAILED
    }
}
