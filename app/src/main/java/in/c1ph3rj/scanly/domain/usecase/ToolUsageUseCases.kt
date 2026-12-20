package `in`.c1ph3rj.scanly.domain.usecase

import `in`.c1ph3rj.scanly.domain.repository.ToolUsageRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow

/** Ids of the tools to offer on Home and in the Tools widget (see `FavoriteToolsPolicy`). */
class ObserveFavoriteToolIdsUseCase @Inject constructor(private val repository: ToolUsageRepository) {
    operator fun invoke(): Flow<List<String>> = repository.observeFavoriteToolIds()
}

class RecordToolOpenUseCase @Inject constructor(private val repository: ToolUsageRepository) {
    suspend operator fun invoke(toolId: String, atMillis: Long = System.currentTimeMillis()) {
        try {
            repository.recordOpen(toolId, atMillis)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A full disk must not get in the way of the tool itself; this open just isn't counted.
        }
    }
}
