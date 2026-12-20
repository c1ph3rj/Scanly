package `in`.c1ph3rj.scanly.domain.tools

import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsPolicy.DEFAULT_TOOL_IDS
import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsPolicy.HALF_LIFE_MILLIS
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.favoriteToolActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteToolsPolicyTest {
    private val day = 24L * 60 * 60 * 1000
    private val start = 1_800_000_000_000L

    private fun FavoriteToolsState.open(id: String, times: Int = 1, at: Long = start): FavoriteToolsState =
        (1..times).fold(this) { state, _ -> FavoriteToolsPolicy.recordOpen(state, id, at) }

    private val FavoriteToolsState.favorites get() = FavoriteToolsPolicy.favorites(this)

    @Test
    fun defaults_areShownFirst_andExistInTheCatalog() {
        assertEquals(listOf("ScanIdCard", "PdfReader", "PdfMerge"), FavoriteToolsState().favorites)
        assertTrue((DEFAULT_TOOL_IDS + FavoriteToolsPolicy.EXCLUDED_TOOL_IDS).all { id ->
            ToolActionId.entries.any { it.name == id }
        })
        assertEquals(FavoriteToolsPolicy.SLOT_COUNT, DEFAULT_TOOL_IDS.size)
    }

    @Test
    fun aTool_replacesADefault_onlyAtTheThirdOpen() {
        val twice = FavoriteToolsState().open("PdfCompress", times = 2)
        assertEquals(DEFAULT_TOOL_IDS, twice.favorites)
        assertEquals(listOf("ScanIdCard", "PdfReader", "PdfCompress"), twice.open("PdfCompress").favorites)
    }

    @Test
    fun newFavorites_fillFromTheEnd_andKeepTheOthersInPlace() {
        val state = FavoriteToolsState().open("PdfCompress", 3).open("Qr", 3)
        assertEquals(listOf("ScanIdCard", "Qr", "PdfCompress"), state.favorites)
        assertEquals(listOf("PdfSign", "Qr", "PdfCompress"), state.open("PdfSign", 3).favorites)
    }

    @Test
    fun aDefaultInUse_isReplacedLast() {
        val state = FavoriteToolsState().open("PdfMerge", 1).open("Qr", 3)
        assertEquals(listOf("ScanIdCard", "Qr", "PdfMerge"), state.favorites)
    }

    @Test
    fun opensThatOnlyChangeTheRanking_neverReorder() {
        val state = FavoriteToolsState().open("PdfCompress", 3).open("Qr", 3).open("PdfSign", 3)
        assertEquals(state.favorites, state.open("PdfCompress", 9).open("Qr", 1).favorites)
    }

    @Test
    fun aRegularFavorite_staysUntilAnotherToolClearlyBeatsIt() {
        val full = FavoriteToolsState().open("PdfCompress", 4).open("Qr", 8).open("PdfSign", 8)
        val equal = full.open("PdfSplit", 4)
        assertFalse("PdfSplit" in equal.favorites)
        // 5 opens against 4 is the 25 % that counts as clearly more.
        assertEquals(full.favorites.map { if (it == "PdfCompress") "PdfSplit" else it }, equal.open("PdfSplit").favorites)
    }

    @Test
    fun scores_halveEveryHalfLife_andIgnoreAClockSetBack() {
        val usage = ToolUsage(opens = 4, score = 4.0, lastOpenedAtMillis = start)
        assertEquals(2.0, FavoriteToolsPolicy.scoreAt(usage, start + HALF_LIFE_MILLIS), 1e-9)
        assertEquals(1.0, FavoriteToolsPolicy.scoreAt(usage, start + 2 * HALF_LIFE_MILLIS), 1e-9)
        assertEquals(4.0, FavoriteToolsPolicy.scoreAt(usage, start - 5 * day), 1e-9)
    }

    @Test
    fun aFadedHabit_givesItsSlotBack_whenAnotherToolIsOpened() {
        val habit = FavoriteToolsState().open("PdfCompress", 3)
        val later = habit.open("Scan", at = start + 60 * day)
        assertEquals(DEFAULT_TOOL_IDS, later.favorites)
        // Until then, or while it is still recent, it stays.
        assertEquals(habit.favorites, habit.open("Scan", at = start + 20 * day).favorites)
    }

    @Test
    fun opensSpreadTooFarApart_dontMakeAFavorite() {
        var state = FavoriteToolsState()
        repeat(5) { state = state.open("PdfWatermark", at = start + it * 60 * day) }
        assertEquals(DEFAULT_TOOL_IDS, state.favorites)
    }

    @Test
    fun weeklyUse_makesAFavorite() {
        var state = FavoriteToolsState()
        repeat(3) { state = state.open("PdfWatermark", at = start + it * 7 * day) }
        assertTrue("PdfWatermark" in state.favorites)
    }

    @Test
    fun scanAndImport_neverTakeASlot() {
        assertEquals(DEFAULT_TOOL_IDS, FavoriteToolsState().open("Scan", 50).open("Import", 50).favorites)
        assertEquals(DEFAULT_TOOL_IDS, FavoriteToolsPolicy.favorites(FavoriteToolsState(slots = listOf("Scan", "Import"))))
    }

    @Test
    fun favorites_areAlwaysThreeDifferentTools() {
        val random = kotlin.random.Random(7)
        var state = FavoriteToolsState()
        var now = start
        repeat(2_000) {
            now += random.nextLong(3 * day)
            val before = state.favorites
            state = state.open(ToolActionId.entries.random(random).name, at = now)
            assertEquals(3, state.favorites.distinct().size)
            // Tools that stay keep their place.
            state.favorites.filter { it in before }.forEach {
                assertEquals(before.indexOf(it), state.favorites.indexOf(it))
            }
        }
    }

    @Test
    fun unknownStoredIds_areReplacedByDefaults() {
        assertEquals(
            listOf(ToolActionId.Qr, ToolActionId.ScanIdCard, ToolActionId.PdfReader),
            favoriteToolActions(listOf("ToolFromTheFuture", "Qr", "Qr")),
        )
    }
}
