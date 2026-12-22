package `in`.c1ph3rj.scanly.data.text

import android.os.SystemClock
import `in`.c1ph3rj.scanly.domain.model.MlKitState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** ML Kit was needed for a page, but its model is not on this phone yet. */
class MlKitNotReadyException(cause: Throwable? = null) :
    IllegalStateException("ML Kit text recognition is not ready.", cause)

/**
 * The ML Kit text model, which Google Play services downloads. Calls take a bounded time and
 * never throw, also on phones without Google Play services.
 */
interface MlKitModule {
    val state: StateFlow<MlKitState>

    /** Looks at what is on the phone, without downloading anything. */
    suspend fun refresh(): MlKitState

    /**
     * Makes sure a download is running unless the model is here already, and returns without
     * waiting for it to finish. After a failure only [userInitiated] calls retry at once; others
     * wait a while, so a batch of pages asks once.
     */
    suspend fun requestDownload(userInitiated: Boolean = false): MlKitState

    /** ML Kit refused to run although its model looked installed. Counts as a failure. */
    fun markUnusable()
}

/** The Google Play services calls behind [MlKitModule]; they may throw or hang. */
interface MlKitModuleInstaller {
    fun isPlayServicesAvailable(): Boolean

    suspend fun isInstalled(): Boolean

    /**
     * Asks for the download and reports on it through [onUpdate], from any thread, until
     * [removeListener]. Returns true when the model was already installed.
     */
    suspend fun install(onUpdate: (MlKitInstallUpdate) -> Unit): Boolean

    fun removeListener()
}

enum class MlKitInstallUpdate { PROGRESS, COMPLETED, FAILED }

@Singleton
class DefaultMlKitModule internal constructor(
    private val installer: MlKitModuleInstaller,
    private val nowMillis: () -> Long,
    private val checkTimeoutMillis: Long,
    private val installTimeoutMillis: Long,
) : MlKitModule {

    @Inject
    constructor(installer: MlKitModuleInstaller) : this(
        installer = installer,
        nowMillis = SystemClock::elapsedRealtime,
        checkTimeoutMillis = CHECK_TIMEOUT_MS,
        installTimeoutMillis = INSTALL_REQUEST_TIMEOUT_MS,
    )

    private class Install(var lastUpdateAt: Long)

    private val _state = MutableStateFlow(MlKitState.UNKNOWN)
    override val state: StateFlow<MlKitState> = _state.asStateFlow()

    /** One check or request at a time, so two pages never start two downloads. */
    private val requestMutex = Mutex()

    /** Guards the fields below and every state change; install updates arrive on other threads. */
    private val lock = Any()
    private var install: Install? = null
    private var failedAt: Long? = null
    private var checkedAt: Long? = null

    override suspend fun refresh(): MlKitState = requestMutex.withLock { check() }

    override suspend fun requestDownload(userInitiated: Boolean): MlKitState {
        if (_state.value == MlKitState.READY) return MlKitState.READY
        return requestMutex.withLock {
            if (!userInitiated && isTooSoonToAskAgain()) return@withLock _state.value
            when (val checked = check()) {
                MlKitState.NOT_DOWNLOADED, MlKitState.FAILED -> startInstall()
                else -> checked
            }
        }
    }

    override fun markUnusable() {
        synchronized(lock) { settle(MlKitState.FAILED) }
    }

    private fun isTooSoonToAskAgain(): Boolean = synchronized(lock) {
        val now = nowMillis()
        when (_state.value) {
            MlKitState.FAILED -> failedAt?.let { now - it < RETRY_AFTER_MS } == true
            MlKitState.DOWNLOADING -> checkedAt?.let { now - it < RECHECK_AFTER_MS } == true
            else -> false
        }
    }

    private suspend fun check(): MlKitState {
        if (_state.value == MlKitState.READY) return MlKitState.READY
        val supported = try {
            installer.isPlayServicesAvailable()
        } catch (_: Throwable) {
            false
        }
        val installed = if (supported) attempt(checkTimeoutMillis) { installer.isInstalled() } else null
        synchronized(lock) {
            checkedAt = nowMillis()
            val running = install
            when {
                // The download may have finished while this was asking.
                _state.value == MlKitState.READY -> Unit
                !supported -> settle(MlKitState.UNAVAILABLE)
                installed == true -> settle(MlKitState.READY)
                running != null -> {
                    if (nowMillis() - running.lastUpdateAt > STALLED_AFTER_MS) settle(MlKitState.FAILED)
                }
                installed == null -> settle(MlKitState.FAILED)
                _state.value != MlKitState.FAILED -> settle(MlKitState.NOT_DOWNLOADED)
            }
        }
        return _state.value
    }

    private suspend fun startInstall(): MlKitState {
        val started = Install(nowMillis())
        synchronized(lock) {
            install = started
            _state.value = MlKitState.DOWNLOADING
        }
        val alreadyInstalled = attempt(installTimeoutMillis) {
            installer.install { update -> onInstallUpdate(started, update) }
        }
        synchronized(lock) {
            // An update may have settled it already.
            if (install === started) {
                when (alreadyInstalled) {
                    true -> settle(MlKitState.READY)
                    null -> settle(MlKitState.FAILED)
                    false -> Unit
                }
            }
        }
        return _state.value
    }

    private fun onInstallUpdate(source: Install, update: MlKitInstallUpdate) {
        synchronized(lock) {
            if (install !== source) return
            when (update) {
                MlKitInstallUpdate.PROGRESS -> source.lastUpdateAt = nowMillis()
                MlKitInstallUpdate.COMPLETED -> settle(MlKitState.READY)
                MlKitInstallUpdate.FAILED -> settle(MlKitState.FAILED)
            }
        }
    }

    /** Ends any download being followed. Call with [lock] held. */
    private fun settle(state: MlKitState) {
        if (install != null) {
            install = null
            try {
                installer.removeListener()
            } catch (_: Throwable) {
                // Nothing left to stop; late updates are ignored anyway.
            }
        }
        failedAt = if (state == MlKitState.FAILED) nowMillis() else null
        _state.value = state
    }

    /** Null when [block] failed or took too long. */
    private suspend fun <T : Any> attempt(timeoutMillis: Long, block: suspend () -> T): T? = try {
        withTimeoutOrNull(timeoutMillis) { block() }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Throwable) {
        null
    }

    internal companion object {
        const val CHECK_TIMEOUT_MS = 5_000L
        const val INSTALL_REQUEST_TIMEOUT_MS = 10_000L

        /** Pages needing ML Kit after a failure don't ask again before this. */
        const val RETRY_AFTER_MS = 10 * 60 * 1_000L

        /** While downloading, pages look again at most this often. */
        const val RECHECK_AFTER_MS = 10_000L

        /** A download without any news for this long is given up, so it can be retried. */
        const val STALLED_AFTER_MS = 15 * 60 * 1_000L
    }
}
