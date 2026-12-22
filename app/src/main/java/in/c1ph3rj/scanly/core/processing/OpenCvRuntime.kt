package `in`.c1ph3rj.scanly.core.processing

import org.opencv.android.OpenCVLoader

/** Loads OpenCV once per process. Everything that touches a `Mat` calls [ensureLoaded] first. */
object OpenCvRuntime {
    @Volatile
    private var loaded = false

    fun ensureLoaded(failureMessage: () -> String = { "OpenCV could not be initialized." }) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            check(OpenCVLoader.initLocal(), failureMessage)
            loaded = true
        }
    }
}
