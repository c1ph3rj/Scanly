package `in`.c1ph3rj.scanly.core.ui

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ThumbnailCacheEntryPoint {
    fun thumbnailCache(): ThumbnailCache
}

/**
 * In-process LRU bitmap cache for document/group thumbnails.
 *
 * Sized at 1/8 of max heap (in kilobytes). [LruCache.sizeOf] counts kilobytes so the
 * cache evicts based on memory pressure, not entry count.
 *
 * Each call to [decode] returns a downsampled bitmap keyed on the file path. On a
 * cache hit the IO round-trip is completely skipped, making list scroll buttery smooth.
 */
@Singleton
class ThumbnailCache @Inject constructor() {

    private val maxSizeKb: Int =
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(4 * 1024)

    private val cache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(maxSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.allocationByteCount + 1023) / 1024
    }

    /** Decode size last used for each image revision, so a first frame can reuse it. */
    private val lastTargetPx = LruCache<String, Int>(1_024)
    private val decoders = Dispatchers.IO.limitedParallelism(2)

    /**
     * Returns the bitmap last decoded for this image at any size, without touching disk.
     *
     * A thumbnail does not know its exact decode size until it has been measured. This lets its
     * first frame draw what an earlier screen already decoded instead of a placeholder. Needs a
     * [contentRevision] from the caller: resolving one from the file would read disk on the
     * main thread.
     */
    fun getLastDecoded(path: String, contentRevision: Long): Bitmap? {
        if (contentRevision <= 0L) return null
        val targetPx = lastTargetPx.get(revisionKey(path, contentRevision)) ?: return null
        return cache.get(cacheKey(path, targetPx, contentRevision))
    }

    /** Returns a bitmap already in the LRU cache without touching disk. */
    fun getIfCached(
        path: String,
        targetPx: Int,
        contentRevision: Long = 0L,
    ): Bitmap? {
        if (contentRevision <= 0L) return null
        return cache.get(cacheKey(path, targetPx, contentRevision))
    }

    /**
     * Returns a cached or freshly decoded bitmap scaled so that neither dimension exceeds
     * [targetPx]. Uses [Bitmap.Config.ARGB_8888] for larger decodes to avoid banding.
     */
    suspend fun decode(
        path: String,
        targetPx: Int,
        contentRevision: Long = 0L,
    ): Bitmap? = withContext(decoders) {
        val key = cacheKey(path, targetPx, contentRevision)
        cache.get(key)?.let { return@withContext it }
        val sampled = decodeSampled(path, targetPx) ?: return@withContext null
        // Queue the texture upload before this bitmap reaches its first visible frame.
        sampled.prepareToDraw()
        cache.put(key, sampled)
        if (contentRevision > 0L) lastTargetPx.put(revisionKey(path, contentRevision), targetPx)
        sampled
    }

    /** Removes all cached decode sizes for the current on-disk revision of [path]. */
    fun invalidate(path: String) {
        val prefix = "$path#"
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach(cache::remove)
    }

    /**
     * Gives memory back while the app is not visible. Keeps the most recently used half so
     * returning to a list still draws its thumbnails at once; drops everything when the
     * system says the process is a candidate for being killed.
     */
    fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            clearAll()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            cache.trimToSize(cache.maxSize() / 2)
        }
    }

    fun clearAll() {
        cache.evictAll()
        lastTargetPx.evictAll()
    }

    private fun revisionKey(path: String, contentRevision: Long): String = "$path#$contentRevision"

    private fun cacheKey(path: String, targetPx: Int, contentRevision: Long): String {
        val revision = contentRevision.takeIf { it > 0L } ?: fileRevision(path)
        return "$path#$revision@$targetPx"
    }

    private fun fileRevision(path: String): Long =
        File(path).lastModified()

    private fun decodeSampled(path: String, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        return BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
                inPreferredConfig = if (PreviewImageSizer.useHighColorDepth(targetPx)) {
                    Bitmap.Config.ARGB_8888
                } else {
                    Bitmap.Config.RGB_565
                }
            },
        )
    }

    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        var w = width
        var h = height
        while (w > maxDimension || h > maxDimension) {
            w /= 2; h /= 2; sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }
}
