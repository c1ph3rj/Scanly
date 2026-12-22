package `in`.c1ph3rj.scanly.data.text

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Downloads the ML Kit Latin text model through Google Play services' ModuleInstallClient. */
@Singleton
class PlayServicesMlKitInstaller @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : MlKitModuleInstaller {
    private val client by lazy { ModuleInstall.getClient(context) }

    /** Only names the module to look for; it is never used to read a page. */
    private val textModule by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    @Volatile
    private var listener: InstallStatusListener? = null

    override fun isPlayServicesAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    override suspend fun isInstalled(): Boolean =
        client.areModulesAvailable(textModule).await().areModulesAvailable()

    override suspend fun install(onUpdate: (MlKitInstallUpdate) -> Unit): Boolean {
        val statusListener = InstallStatusListener { update ->
            onUpdate(
                when (update.installState) {
                    InstallState.STATE_COMPLETED -> MlKitInstallUpdate.COMPLETED
                    InstallState.STATE_FAILED, InstallState.STATE_CANCELED -> MlKitInstallUpdate.FAILED
                    else -> MlKitInstallUpdate.PROGRESS
                },
            )
        }
        listener = statusListener
        val request = ModuleInstallRequest.newBuilder()
            .addApi(textModule)
            .setListener(statusListener)
            .build()
        return client.installModules(request).await().areModulesAlreadyInstalled()
    }

    override fun removeListener() {
        listener?.let { client.unregisterListener(it) }
        listener = null
    }
}

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
    // A task Google Play services gave up on is a failure, not a cancelled caller.
    addOnCanceledListener { continuation.resumeWithException(IllegalStateException("The task was cancelled.")) }
}
