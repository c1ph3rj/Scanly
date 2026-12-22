package `in`.c1ph3rj.scanly.data.text

import `in`.c1ph3rj.scanly.domain.model.MlKitState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class MlKitModuleTest {
    private val installer = FakeInstaller()
    private var now = 1_000L

    private fun module(timeoutMillis: Long = 5_000L) = DefaultMlKitModule(
        installer = installer,
        nowMillis = { now },
        checkTimeoutMillis = timeoutMillis,
        installTimeoutMillis = timeoutMillis,
    )

    @Test
    fun installedModel_isReadyWithoutADownload() = runBlocking {
        installer.installed = true

        assertEquals(MlKitState.READY, module().requestDownload())
        assertEquals(0, installer.installs)
    }

    @Test
    fun refresh_neverDownloads() = runBlocking {
        assertEquals(MlKitState.NOT_DOWNLOADED, module().refresh())
        assertEquals(0, installer.installs)
    }

    @Test
    fun parallelRequests_startOneDownload() = runBlocking {
        val module = module()

        List(20) { async(Dispatchers.Default) { module.requestDownload() } }.awaitAll()
        module.requestDownload(userInitiated = true)

        assertEquals(MlKitState.DOWNLOADING, module.state.value)
        assertEquals(1, installer.installs)
    }

    @Test
    fun completedDownload_isReadyAndStopsListening() = runBlocking {
        val module = module()
        module.requestDownload()

        installer.update(MlKitInstallUpdate.PROGRESS)
        assertEquals(MlKitState.DOWNLOADING, module.state.value)
        installer.update(MlKitInstallUpdate.COMPLETED)

        assertEquals(MlKitState.READY, module.state.value)
        assertEquals(1, installer.removals)
        installer.update(MlKitInstallUpdate.FAILED)
        assertEquals(MlKitState.READY, module.state.value)
    }

    @Test
    fun failedDownload_isRetriedByTheUserAtOnceAndByPagesLater() = runBlocking {
        val module = module()
        module.requestDownload()
        installer.update(MlKitInstallUpdate.FAILED)
        assertEquals(1, installer.removals)

        repeat(5) { assertEquals(MlKitState.FAILED, module.requestDownload()) }
        assertEquals(1, installer.installs)

        assertEquals(MlKitState.DOWNLOADING, module.requestDownload(userInitiated = true))
        assertEquals(2, installer.installs)

        installer.update(MlKitInstallUpdate.FAILED)
        now += DefaultMlKitModule.RETRY_AFTER_MS
        assertEquals(MlKitState.DOWNLOADING, module.requestDownload())
        assertEquals(3, installer.installs)
    }

    @Test
    fun noPlayServices_isUnavailableAndAsksNothing() = runBlocking {
        installer.playServices = { false }
        assertEquals(MlKitState.UNAVAILABLE, module().requestDownload(userInitiated = true))

        installer.playServices = { throw IllegalStateException("no such package") }
        assertEquals(MlKitState.UNAVAILABLE, module().requestDownload())
        assertEquals(0, installer.installs)
    }

    @Test
    fun hangingOrThrowingPlayServices_failInsteadOfBlocking() = runBlocking {
        installer.check = { awaitCancellation() }
        installer.requestInstall = { awaitCancellation() }
        assertEquals(MlKitState.FAILED, module(timeoutMillis = 50).requestDownload())

        installer.check = { throw IllegalStateException("not connected") }
        installer.requestInstall = { throw IllegalStateException("not connected") }
        assertEquals(MlKitState.FAILED, module().requestDownload())
    }

    @Test
    fun stalledDownload_isStartedAgain() = runBlocking {
        val module = module()
        module.requestDownload()

        now += DefaultMlKitModule.STALLED_AFTER_MS + 1
        assertEquals(MlKitState.DOWNLOADING, module.requestDownload())

        assertEquals(2, installer.installs)
        assertEquals(1, installer.removals)
    }

    @Test
    fun downloadFinishedElsewhere_isNoticed() = runBlocking {
        val module = module()
        module.requestDownload()
        installer.installed = true

        now += DefaultMlKitModule.RECHECK_AFTER_MS
        assertEquals(MlKitState.READY, module.requestDownload())
        assertEquals(1, installer.removals)
    }

    @Test
    fun unusableModel_isNotTrustedAgainRightAway() = runBlocking {
        installer.installed = true
        val module = module()
        module.requestDownload()

        module.markUnusable()

        assertEquals(MlKitState.FAILED, module.requestDownload())
        assertEquals(MlKitState.READY, module.requestDownload(userInitiated = true))
    }

    private class FakeInstaller : MlKitModuleInstaller {
        @Volatile
        var installed = false
        var playServices: () -> Boolean = { true }
        var check: suspend () -> Boolean = { installed }
        var requestInstall: suspend () -> Boolean = { false }

        @Volatile
        var installs = 0
        var removals = 0
        private var listener: ((MlKitInstallUpdate) -> Unit)? = null

        override fun isPlayServicesAvailable() = playServices()

        override suspend fun isInstalled() = check()

        override suspend fun install(onUpdate: (MlKitInstallUpdate) -> Unit): Boolean {
            installs++
            listener = onUpdate
            return requestInstall()
        }

        override fun removeListener() {
            removals++
        }

        /** Also after removal, as a late callback could arrive. */
        fun update(update: MlKitInstallUpdate) = listener!!.invoke(update)
    }
}
