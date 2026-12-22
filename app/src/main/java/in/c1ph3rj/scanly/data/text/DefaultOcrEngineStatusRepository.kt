package `in`.c1ph3rj.scanly.data.text

import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.data.text.indra.IndraAvailability
import `in`.c1ph3rj.scanly.domain.model.MlKitState
import `in`.c1ph3rj.scanly.domain.model.OcrEngine
import `in`.c1ph3rj.scanly.domain.repository.OcrEngineStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultOcrEngineStatusRepository @Inject constructor(
    private val guard: IndraCrashGuard,
    private val recognizer: SelectablePageTextRecognizer,
    private val dispatchers: ScanlyDispatchers,
    private val indraAvailability: IndraAvailability,
    private val mlKitModule: MlKitModule,
) : OcrEngineStatusRepository {

    override fun defaultEngine(): OcrEngine = indraAvailability.defaultEngine

    override fun observeIndraSuspended(): Flow<Boolean> = guard.observeSuspended()

    /** Also reopens this session's circuit breaker, so selecting Indra again really retries it. */
    override suspend fun resetIndra() {
        withContext(dispatchers.io) {
            guard.reset()
            recognizer.resetBreaker()
        }
    }

    override fun observeMlKitState(): Flow<MlKitState> = mlKitModule.state

    override suspend fun refreshMlKitState() {
        withContext(dispatchers.io) { mlKitModule.refresh() }
    }

    override suspend fun downloadMlKit() {
        withContext(dispatchers.io) { mlKitModule.requestDownload(userInitiated = true) }
    }
}
