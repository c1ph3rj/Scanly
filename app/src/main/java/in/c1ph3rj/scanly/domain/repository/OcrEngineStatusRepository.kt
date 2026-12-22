package `in`.c1ph3rj.scanly.domain.repository

import `in`.c1ph3rj.scanly.domain.model.MlKitState
import `in`.c1ph3rj.scanly.domain.model.OcrEngine
import kotlinx.coroutines.flow.Flow

/** Health of the OCR engines, so the app can explain why a page uses or waits for ML Kit. */
interface OcrEngineStatusRepository {
    /** Engine used until the user picks one: Indra when this build ships its models, else ML Kit. */
    fun defaultEngine(): OcrEngine

    /** True while Indra is paused because it stopped the app unexpectedly more than once. */
    fun observeIndraSuspended(): Flow<Boolean>

    /** Clears the pause and the pages marked as crashing, so Indra is tried again. */
    suspend fun resetIndra()

    /** Whether ML Kit's model, which Google Play services downloads, is on the phone. */
    fun observeMlKitState(): Flow<MlKitState>

    /** Looks at what is on the phone now, without downloading anything. */
    suspend fun refreshMlKitState()

    /** Starts the download, also right after one that failed; doesn't wait for it to finish. */
    suspend fun downloadMlKit()
}
