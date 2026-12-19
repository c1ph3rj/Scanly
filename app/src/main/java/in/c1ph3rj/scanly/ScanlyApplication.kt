package `in`.c1ph3rj.scanly

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import `in`.c1ph3rj.scanly.core.common.AppLocales
import `in`.c1ph3rj.scanly.core.common.AppStrings
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.ui.ThumbnailCache
import `in`.c1ph3rj.scanly.data.text.IcuRomanizer
import `in`.c1ph3rj.scanly.data.text.TextIndexScheduler
import `in`.c1ph3rj.scanly.domain.search.SearchTextDeriver
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import `in`.c1ph3rj.scanly.domain.usecase.PurgeExpiredTrashUseCase
import `in`.c1ph3rj.scanly.feature.tools.ToolArtCache
import `in`.c1ph3rj.scanly.feature.widget.ScanlyWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ScanlyApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var textIndexScheduler: Lazy<TextIndexScheduler>
    @Inject lateinit var purgeExpiredTrash: Lazy<PurgeExpiredTrashUseCase>
    @Inject lateinit var thumbnailCache: Lazy<ThumbnailCache>
    @Inject lateinit var widgetUpdater: Lazy<ScanlyWidgetUpdater>
    @Inject lateinit var settingsRepository: Lazy<SettingsRepository>

    override fun onCreate() {
        super.onCreate()
        // First, so repositories, workers and widgets can resolve localized text.
        AppLocales.applyDefaultLocale(this)
        AppStrings.init(this)
        // Only records the context; the page restoration models load when a page first needs them.
        PageRestoration.install(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Auto's look and previews follow the AI page restoration setting as it changes.
            settingsRepository.get().observePageRestorationEnabled().collect { PageRestoration.enabled = it }
        }
        // Before the indexer runs, so derived text gets English-spelling keys from the start.
        SearchTextDeriver.romanizer = IcuRomanizer()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Give the initial screen first access to Room before scheduled maintenance scans it.
            delay(StartupMaintenanceDelayMillis)
            widgetUpdater.get().start()
            textIndexScheduler.get().start()
            purgeExpiredTrash.get().invoke()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // The UI is no longer visible: let go of decoded tool pictures; they reload on demand.
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            ToolArtCache.clear()
            // Frees the restoration models' working memory unless a page is being restored right now.
            PageRestoration.releaseIfIdle()
        }
        // The thumbnail cache may hold up to 1/8 of the heap; return it before the system
        // has to reclaim the whole process.
        thumbnailCache.get().onTrimMemory(level)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // ScanlyWidgetUpdater follows this too, and redraws the widgets when the language changed.
        AppLocales.onConfigurationChanged(this)
    }

    private companion object {
        const val StartupMaintenanceDelayMillis = 1_500L
    }
}
