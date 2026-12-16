package `in`.c1ph3rj.scanly.domain.repository

import kotlinx.coroutines.flow.Flow

/** Which tools are opened and how often, kept only on this device. */
interface ToolUsageRepository {
    /** Ids of the favourite tools in slot order; never reorders tools that stay. */
    fun observeFavoriteToolIds(): Flow<List<String>>

    suspend fun recordOpen(toolId: String, atMillis: Long)

    suspend fun clear()
}
