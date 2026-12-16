package `in`.c1ph3rj.scanly.domain.tools

import kotlin.math.pow

/**
 * How much one tool is used. [score] is the number of opens with old ones fading away, as of
 * [lastOpenedAtMillis]; [opens] is the plain count.
 */
data class ToolUsage(
    val opens: Int,
    val score: Double,
    val lastOpenedAtMillis: Long,
)

/** Usage per tool id plus the tools currently shown, in slot order. */
data class FavoriteToolsState(
    val usage: Map<String, ToolUsage> = emptyMap(),
    val slots: List<String> = emptyList(),
)

/**
 * Picks the three tools offered on Home and in the Tools widget.
 *
 * Everyone starts with [DEFAULT_TOOL_IDS]. Each open adds 1 to a tool's score, and scores halve
 * every [HALF_LIFE_MILLIS], so a habit counts while it lasts and fades afterwards. A tool earns a
 * slot after [MIN_OPENS] opens, unless they are so far apart that its score stays under
 * [EARN_SCORE].
 *
 * Slots are sticky, so the row never reshuffles: a tool that stays keeps its place, and a new one
 * takes over exactly one slot. It replaces a tool that isn't used first, and a tool in regular use
 * only when it clearly beats it ([REPLACE_MARGIN]). Slots change only when a tool is opened.
 */
object FavoriteToolsPolicy {
    const val SLOT_COUNT = 3
    const val MIN_OPENS = 3
    const val EARN_SCORE = 1.5
    /** Lower than [EARN_SCORE], so a tool near the limit doesn't come and go. */
    const val KEEP_SCORE = 0.75
    const val REPLACE_MARGIN = 1.25
    const val HALF_LIFE_MILLIS = 14L * 24 * 60 * 60 * 1000

    /** One camera tool, one for reading and one for PDFs. Names of `ToolActionId` entries. */
    val DEFAULT_TOOL_IDS = listOf("ScanIdCard", "PdfReader", "PdfMerge")

    /** Home and the quick actions widget always offer these as Scan and Import. */
    val EXCLUDED_TOOL_IDS = setOf("Scan", "Import")

    fun favorites(state: FavoriteToolsState): List<String> = normalized(state.slots)

    fun recordOpen(state: FavoriteToolsState, toolId: String, nowMillis: Long): FavoriteToolsState {
        val previous = state.usage[toolId]
        val usage = state.usage + (
            toolId to ToolUsage(
                opens = (previous?.opens ?: 0).coerceAtMost(Int.MAX_VALUE - 1) + 1,
                score = (previous?.let { scoreAt(it, nowMillis) } ?: 0.0) + 1.0,
                lastOpenedAtMillis = nowMillis,
            )
            )
        return FavoriteToolsState(usage = usage, slots = nextSlots(state.slots, usage, nowMillis))
    }

    /** A clock set back never inflates a score: time before the last open counts as no time. */
    fun scoreAt(usage: ToolUsage, nowMillis: Long): Double {
        val elapsed = (nowMillis - usage.lastOpenedAtMillis).coerceAtLeast(0L)
        return usage.score * 0.5.pow(elapsed.toDouble() / HALF_LIFE_MILLIS)
    }

    private fun nextSlots(current: List<String>, usage: Map<String, ToolUsage>, nowMillis: Long): List<String> {
        val slots = normalized(current).toMutableList()
        fun score(id: String): Double = usage[id]?.let { scoreAt(it, nowMillis) } ?: 0.0
        fun inUse(id: String, minScore: Double): Boolean =
            (usage[id]?.opens ?: 0) >= MIN_OPENS && score(id) >= minScore

        // A habit that faded gives its slot back to a default.
        slots.indices.forEach { index ->
            val id = slots[index]
            if (id !in DEFAULT_TOOL_IDS && !inUse(id, KEEP_SCORE)) {
                DEFAULT_TOOL_IDS.firstOrNull { it !in slots }?.let { slots[index] = it }
            }
        }

        val challengers = usage.keys
            .filter { it !in EXCLUDED_TOOL_IDS && it !in slots && inUse(it, EARN_SCORE) }
            .sortedWith(compareByDescending<String> { score(it) }.thenBy { it })
        for (challenger in challengers) {
            val unused = slots.indices.filterNot { inUse(slots[it], KEEP_SCORE) }
            val index = if (unused.isNotEmpty()) {
                // The least opened one; between equals the last, so the row changes from its end.
                unused.minWith(compareBy<Int> { score(slots[it]) }.thenByDescending { it })
            } else {
                val weakest = slots.indices.minWith(compareBy<Int> { score(slots[it]) }.thenByDescending { it })
                if (score(challenger) < score(slots[weakest]) * REPLACE_MARGIN) break
                weakest
            }
            slots[index] = challenger
        }
        return slots
    }

    private fun normalized(slots: List<String>): List<String> =
        (slots.filter { it !in EXCLUDED_TOOL_IDS } + DEFAULT_TOOL_IDS).distinct().take(SLOT_COUNT)
}
