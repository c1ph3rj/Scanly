package `in`.c1ph3rj.scanly.core.ml.restore

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset

/**
 * Process-wide access to the one [PageRestorer]. The filter code that renders looks is a plain
 * object used from the save pipeline and from editor previews, so the restorer lives here rather
 * than in Hilt. Calls are serialized: the restorer is not thread safe and its models are loaded once.
 *
 * Every entry point returns null when the models are missing or rendering fails, and the caller
 * falls back to the classic look, so a page is never lost to a restoration error.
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

    /**
     * The "Restore pages with AI" setting, mirrored here so the filter code (a plain object used by
     * saving and by editor previews alike) makes the same choice everywhere. Kept in step by the
     * Application and set again by the save pipeline before each page.
     */
    @Volatile
    var enabled: Boolean = false

    /** True when Auto and Document-mode pages should use the restoration models. */
    val active: Boolean
        get() = enabled && isAvailable

    /**
     * What Auto shows when restoration is active: document looks become [AUTO_AI_LOOK]; photos,
     * screens and vivid prints keep the classic look Auto picked for them.
     */
    fun autoLook(classic: PageFilterPreset): PageFilterPreset =
        if (active && classic in AI_REPLACES) AUTO_AI_LOOK else classic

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
            try {
                val active = restorer ?: PageRestorer(context).also { restorer = it }
                block(active)
            } catch (error: OutOfMemoryError) {
                Log.w(TAG, "Page restoration ran out of memory", error)
                null
            } catch (error: Exception) {
                Log.w(TAG, "Page restoration failed", error)
                null
            }
        }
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

    /** Renders an AI look, blended with the page by [intensity] (1 = as designed, 0 = unchanged). */
    fun renderLook(source: Bitmap, preset: PageFilterPreset, intensity: Float = 1f): Bitmap? {
        val look = preset.restorationLook ?: return null
        return withRestorer { it.look(source, look) }?.let { blendIntensity(source, it, intensity) }
    }

    /** Renders several AI looks of one page with a single pass of the map model (filter thumbnails). */
    fun renderLooks(source: Bitmap, presets: List<PageFilterPreset>): Map<PageFilterPreset, Bitmap> {
        val looks = presets.mapNotNull { preset -> preset.restorationLook?.let { preset to it } }
        if (looks.isEmpty()) return emptyMap()
        return withRestorer { restorer ->
            val maps = restorer.predictMaps(source)
            looks.associate { (preset, look) -> preset to restorer.renderLook(source, maps, look) }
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

    /**
     * Rendered by the app on 146 real photos and read with OCR: after Flatten it gave +6.2% / +3.5%
     * more text than Scanly's Auto (two halves). Alone it is about level (+3.0% / -1.4%), so the
     * gain comes from using it together with Flatten, which Document and Book pages get.
     */
    val AUTO_AI_LOOK = PageFilterPreset.AI_SHADOW_FREE

    private val AI_REPLACES = setOf(
        PageFilterPreset.MAGIC_COLOR,
        PageFilterPreset.GRAYSCALE,
        PageFilterPreset.FADED,
    )

    private fun blendIntensity(source: Bitmap, rendered: Bitmap, intensity: Float): Bitmap {
        val t = intensity.coerceIn(0f, 1.5f)
        if (t == 1f || source.width != rendered.width || source.height != rendered.height) return rendered
        val w = rendered.width
        val h = rendered.height
        val a = IntArray(w * h).also { source.getPixels(it, 0, w, 0, 0, w, h) }
        val b = IntArray(w * h).also { rendered.getPixels(it, 0, w, 0, 0, w, h) }
        for (i in b.indices) {
            val p = a[i]
            val q = b[i]
            fun mix(shift: Int): Int {
                val s = p shr shift and 255
                val r = q shr shift and 255
                return (s + (r - s) * t).toInt().coerceIn(0, 255)
            }
            b[i] = (255 shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
        }
        rendered.recycle()
        return Bitmap.createBitmap(b, w, h, Bitmap.Config.ARGB_8888)
    }
}

/** The restorer look behind an AI preset, or null for classic presets. */
val PageFilterPreset.restorationLook: PageRestorer.Look?
    get() = when (this) {
        PageFilterPreset.AI_SHADOW_FREE -> PageRestorer.Look.SHADOW_FREE
        PageFilterPreset.AI_CLEAN -> PageRestorer.Look.CLEAN
        PageFilterPreset.AI_BLACK_AND_WHITE -> PageRestorer.Look.BLACK_AND_WHITE
        else -> null
    }
