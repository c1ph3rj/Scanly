package `in`.c1ph3rj.scanly.data.tools

import `in`.c1ph3rj.scanly.domain.tools.ToolUsage

/** One `id|opens|score|lastOpened` line per tool. Lines that can't be read are dropped. */
internal object ToolUsageCodec {
    fun encodeUsage(usage: Map<String, ToolUsage>): String =
        usage.entries.joinToString("\n") { (id, value) ->
            listOf(id, value.opens, value.score, value.lastOpenedAtMillis).joinToString("|")
        }

    fun decodeUsage(value: String?): Map<String, ToolUsage> =
        value.orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 4 || parts[0].isBlank()) return@mapNotNull null
            val opens = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            val score = parts[2].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: return@mapNotNull null
            val lastOpened = parts[3].toLongOrNull() ?: return@mapNotNull null
            parts[0] to ToolUsage(opens, score, lastOpened)
        }.toMap()

    fun encodeSlots(slots: List<String>): String = slots.joinToString("|")

    fun decodeSlots(value: String?): List<String> = value.orEmpty().split('|').filter(String::isNotBlank)
}
