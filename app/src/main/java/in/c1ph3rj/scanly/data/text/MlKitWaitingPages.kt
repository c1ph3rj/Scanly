package `in`.c1ph3rj.scanly.data.text

import `in`.c1ph3rj.scanly.data.local.db.dao.PageTextDao
import `in`.c1ph3rj.scanly.domain.model.MlKitState
import `in`.c1ph3rj.scanly.domain.model.OcrFallbackReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pages stored as [OcrFallbackReason.ML_KIT_NOT_READY]. Their rows count as up to date, so the
 * indexer leaves them alone; this queues them, once, when ML Kit becomes ready. It looks only
 * when the app or an indexing run starts and when the download reports back, never on a timer.
 */
@Singleton
class MlKitWaitingPages internal constructor(
    private val hasWaitingPages: suspend () -> Boolean,
    private val markWaitingPagesStale: suspend () -> Int,
    private val enqueueIndexing: () -> Unit,
    private val module: MlKitModule,
    private val scope: CoroutineScope,
) {
    @Inject
    constructor(dao: PageTextDao, scheduler: TextIndexScheduler, module: MlKitModule) : this(
        hasWaitingPages = dao::hasPagesWaitingForMlKit,
        markWaitingPagesStale = dao::markPagesWaitingForMlKitStale,
        enqueueIndexing = scheduler::enqueue,
        module = module,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch { module.state.filter { it == MlKitState.READY }.collect { requeue() } }
        scope.launch { check() }
    }

    /** Queues waiting pages if ML Kit is ready, or else makes sure it is on its way. */
    suspend fun check() {
        if (hasWaitingPages() && module.requestDownload() == MlKitState.READY) requeue()
    }

    /** Call after storing a waiting page: ML Kit may have become ready while it was handled. */
    suspend fun onPageStored() {
        if (module.state.value == MlKitState.READY) requeue()
    }

    private suspend fun requeue() {
        if (markWaitingPagesStale() > 0) enqueueIndexing()
    }
}
