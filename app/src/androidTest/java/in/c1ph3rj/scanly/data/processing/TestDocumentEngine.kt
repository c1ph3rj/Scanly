package `in`.c1ph3rj.scanly.data.processing

import android.content.Context
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.engine.PageLocator
import `in`.c1ph3rj.scanly.core.ml.AutomaticDocumentModelSelector
import `in`.c1ph3rj.scanly.core.ml.BookAwareCornerResolver
import `in`.c1ph3rj.scanly.core.ml.LiteRtDocumentCornerDetector
import `in`.c1ph3rj.scanly.core.ml.LiteRtDocumentGateDetector
import `in`.c1ph3rj.scanly.data.storage.AppPrivateDocumentStorageManager
import `in`.c1ph3rj.scanly.data.storage.DocumentCoverArtFactory
import `in`.c1ph3rj.scanly.domain.processing.DocumentEngine
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository

/** The engine as the app builds it, with [settings] from the test so the user's own are never changed. */
fun documentEngine(
    context: Context,
    settings: SettingsRepository,
    dispatchers: ScanlyDispatchers,
): DocumentEngine {
    val detector = LiteRtDocumentCornerDetector(context, dispatchers)
    return DefaultDocumentEngine(
        locator = PageLocator(
            gate = LiteRtDocumentGateDetector(context, dispatchers),
            corners = detector,
            resolver = BookAwareCornerResolver(detector),
        ),
        modelSelector = AutomaticDocumentModelSelector(context, detector, dispatchers),
        storageManager = AppPrivateDocumentStorageManager(context, DocumentCoverArtFactory(), dispatchers),
        settingsRepository = settings,
        dispatchers = dispatchers,
    )
}
