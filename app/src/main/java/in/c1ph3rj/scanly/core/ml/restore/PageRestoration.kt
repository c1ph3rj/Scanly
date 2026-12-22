package `in`.c1ph3rj.scanly.core.ml.restore

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import `in`.c1ph3rj.scanly.domain.model.AiCleanup

/**
 * Process-wide access to the one [PageRestorer], used by the page engine for saving and previews
 * alike. It holds no settings: what to restore is part of a page's recipe. Calls are serialized: the
 * restorer is not thread safe and its models are loaded once.
 *
 * Every entry point returns null when the models are missing or rendering fails, and the caller
 * goes on with the page as it was, so a page is never lost to a restoration error.
 */
object PageRestoration {
    private const val TAG = "PageRestoration"

    private val lock = ReentrantLock()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var modelsPresent: Boolean? = null

    // Holds only the application context (see install), which lives as long as the process.
    @SuppressLint("StaticFieldLeak")
    private var restorer: PageRestorer? = null

    /** Called once from the Application; loads nothing until a page needs it. */
    fun install(context: Context) {
        appContext = context.applicationContext
    }

    /** True when the app was installed with the restoration models. */
    val isAvailable: Boolean
        get() {
            val context = appContext ?: return false
            modelsPresent?.let { return it }
            val present = runCatching {
                val files = context.assets.list(PageRestorer.ASSET_DIR).orEmpty().toSet()
                PageRestorer.MODEL_FILES.all { it in files }
            }.getOrDefault(false)
            modelsPresent = present
            return present
        }

    /** Runs [block] with the shared restorer, or returns null when it is unavailable or fails. */
    fun <T> withRestorer(block: (PageRestorer) -> T): T? {
        val context = appContext ?: return null
        if (!isAvailable) return null
        return lock.withLock {
            orNull { block(restorer ?: PageRestorer(context).also { restorer = it }) }
        }
    }

    private inline fun <T> orNull(work: () -> T): T? = try {
        work()
    } catch (error: OutOfMemoryError) {
        Log.w(TAG, "Page restoration ran out of memory", error)
        null
    } catch (error: Exception) {
        Log.w(TAG, "Page restoration failed", error)
        null
    }

    /** Closes the models when no page is being restored; they load again on the next use. Never blocks. */
    fun releaseIfIdle() {
        if (!lock.tryLock()) return
        try {
            restorer?.close()
            restorer = null
        } finally {
            lock.unlock()
        }
    }

    /**
     * The model's answer for a page. Every cleanup, strength and size of that page is drawn from it,
     * so callers that draw more than once keep it.
     */
    fun predictMaps(source: Bitmap): FloatArray? = withRestorer { it.predictMaps(source) }

    /** Cleans the page up, blended with it by [strength] (1 = as designed, 0 = unchanged). */
    fun cleanUp(
        source: Bitmap,
        cleanup: AiCleanup,
        strength: Float = 1f,
        maps: () -> FloatArray? = { predictMaps(source) },
    ): Bitmap? {
        val look = cleanup.restorationLook ?: return null
        val prediction = maps() ?: return null
        // Drawing needs no model, so other pages can use them meanwhile.
        return orNull { blendIntensity(source, RestorationLooks.draw(source, prediction, look), strength) }
    }

    /** One page in several cleanups from the same [maps], for thumbnails. */
    fun cleanUps(
        source: Bitmap,
        cleanups: List<AiCleanup>,
        maps: () -> FloatArray? = { predictMaps(source) },
    ): Map<AiCleanup, Bitmap> {
        val looks = cleanups.mapNotNull { cleanup -> cleanup.restorationLook?.let { cleanup to it } }
        if (looks.isEmpty()) return emptyMap()
        val prediction = maps() ?: return emptyMap()
        return orNull {
            looks.associate { (cleanup, look) -> cleanup to RestorationLooks.draw(source, prediction, look) }
        }.orEmpty()
    }

    /** Flattens a curved page; null when unavailable. */
    fun flatten(source: Bitmap): Bitmap? = withRestorer { it.flatten(source) }

    /**
     * Deblurs [source] when it is blurry; null when it is already sharp (Sharpen would only cost
     * readable text there) or the models are unavailable.
     */
    fun sharpenIfBlurry(source: Bitmap): Bitmap? {
        if (!isAvailable || !PageSharpness.isBlurry(source)) return null
        return withRestorer { it.sharpen(source) }
    }

    private fun blendIntensity(source: Bitmap, rendered: Bitmap, intensity: Float): Bitmap {
        val t = intensity.coerceIn(0f, 1.5f)
        if (t == 1f || source.width != rendered.width || source.height != rendered.height) return rendered
        val w = rendered.width
        val h = rendered.height
        val a = source.pixels()
        val b = rendered.pixels()
        rows(h) { y ->
            for (i in y * w until (y + 1) * w) {
                val p = a[i]
                val q = b[i]
                b[i] = (255 shl 24) or (mix(p, q, 16, t) shl 16) or (mix(p, q, 8, t) shl 8) or mix(p, q, 0, t)
            }
        }
        rendered.recycle()
        return bitmapOf(b, w, h)
    }

    private fun mix(from: Int, to: Int, shift: Int, t: Float): Int {
        val s = from shr shift and 255
        val r = to shr shift and 255
        return (s + (r - s) * t).toInt().coerceIn(0, 255)
    }
}

/** The restorer look behind a cleanup, or null for [AiCleanup.OFF]. */
val AiCleanup.restorationLook: PageRestorer.Look?
    get() = when (this) {
        AiCleanup.NO_SHADOW -> PageRestorer.Look.SHADOW_FREE
        AiCleanup.CLEAN -> PageRestorer.Look.CLEAN
        AiCleanup.BLACK_AND_WHITE -> PageRestorer.Look.BLACK_AND_WHITE
        AiCleanup.OFF -> null
    }
