package `in`.c1ph3rj.scanly.data.tools

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.c1ph3rj.scanly.domain.repository.ToolUsageRepository
import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsPolicy
import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsState
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.toolUsageDataStore by preferencesDataStore(
    name = "tool_usage",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

@Singleton
class DefaultToolUsageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ToolUsageRepository {

    override fun observeFavoriteToolIds(): Flow<List<String>> =
        context.toolUsageDataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { preferences -> FavoriteToolsPolicy.favorites(preferences.toState()) }
            .distinctUntilChanged()

    override suspend fun recordOpen(toolId: String, atMillis: Long) {
        context.toolUsageDataStore.edit { preferences ->
            val next = FavoriteToolsPolicy.recordOpen(preferences.toState(), toolId, atMillis)
            preferences[USAGE_KEY] = ToolUsageCodec.encodeUsage(next.usage)
            preferences[SLOTS_KEY] = ToolUsageCodec.encodeSlots(next.slots)
        }
    }

    override suspend fun clear() {
        context.toolUsageDataStore.edit { it.clear() }
    }

    private fun Preferences.toState() = FavoriteToolsState(
        usage = ToolUsageCodec.decodeUsage(this[USAGE_KEY]),
        slots = ToolUsageCodec.decodeSlots(this[SLOTS_KEY]),
    )

    private companion object {
        val USAGE_KEY = stringPreferencesKey("usage")
        val SLOTS_KEY = stringPreferencesKey("slots")
    }
}
