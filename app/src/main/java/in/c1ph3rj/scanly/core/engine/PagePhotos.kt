package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import java.io.File
import java.io.FileOutputStream

/** Reads photos the right way up for the engine and writes its pages. */
object PagePhotos {
    /** Longest edge a saved page is processed at. */
    const val SAVE_EDGE = 2_800

    /** Longest edge of an editor preview. */
    const val PREVIEW_EDGE = 1_600

    /** The photo turned upright (EXIF, then the user's turn), its longest edge at most [maxEdge]; null if unreadable. */
    fun read(path: String, rotationDegrees: Int = 0, maxEdge: Int = SAVE_EDGE): Bitmap? {
        val decoded = decode(path) { longestEdge -> sampleAtLeast(longestEdge, maxEdge) } ?: return null
        return decoded
            .replacedBy { it.fittedTo(maxEdge) }
            .replacedBy { it.turned(ExifInterface(path).rotationDegrees + rotationDegrees) }
    }

    /**
     * Like [read], but only shrinks by powers of two, which can land well under [maxEdge]. That
     * keeps the editor quick; use [read] for anything that is saved.
     */
    fun readPreview(path: String, rotationDegrees: Int = 0, maxEdge: Int = PREVIEW_EDGE): Bitmap? {
        val decoded = decode(path) { longestEdge -> sampleAtMost(longestEdge, maxEdge) } ?: return null
        val exifRotation = runCatching { ExifInterface(path).rotationDegrees }.getOrDefault(0)
        return decoded.replacedBy { it.turned(exifRotation + rotationDegrees) }
    }

    /** [degrees] as 0 until 360. */
    fun normalizeRotation(degrees: Int): Int = Math.floorMod(degrees, 360)

    /**
     * Encodes [bitmap] beside [output] and swaps it in, so a failed or interrupted write never
     * damages the image that is already there.
     */
    fun writeJpeg(bitmap: Bitmap, output: File, quality: Int) {
        output.parentFile?.mkdirs()
        val temp = File("${output.path}.tmp")
        try {
            val written = FileOutputStream(temp).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream).also { stream.flush() }
            }
            check(written) { appString(R.string.default_signature_repository_could_not_save_the_image) }
            if (!temp.renameTo(output)) temp.copyTo(output, overwrite = true)
        } finally {
            temp.delete()
        }
    }

    private inline fun decode(path: String, sampleFor: (longestEdge: Int) -> Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleFor(maxOf(bounds.outWidth, bounds.outHeight))
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, options)
    }

    /** Largest power of two that keeps the longest edge at or above [target]. */
    internal fun sampleAtLeast(longestEdge: Int, target: Int): Int {
        var sample = 1
        while (longestEdge / (sample * 2) >= target) sample *= 2
        return sample
    }

    /** Smallest power of two that brings the longest edge to [target] or below. */
    internal fun sampleAtMost(longestEdge: Int, target: Int): Int {
        var sample = 1
        while (longestEdge / sample > target) sample *= 2
        return sample
    }

    private fun Bitmap.fittedTo(maxEdge: Int): Bitmap {
        val longestEdge = maxOf(width, height)
        if (longestEdge <= maxEdge) return this
        fun scaled(edge: Int) = if (edge == longestEdge) maxEdge else (edge * maxEdge / longestEdge).coerceAtLeast(1)
        return Bitmap.createScaledBitmap(this, scaled(width), scaled(height), true)
    }

    private fun Bitmap.turned(degrees: Int): Bitmap {
        val rotation = normalizeRotation(degrees)
        if (rotation == 0) return this
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }

    private inline fun Bitmap.replacedBy(change: (Bitmap) -> Bitmap): Bitmap {
        val changed = try {
            change(this)
        } catch (error: Throwable) {
            recycle()
            throw error
        }
        if (changed !== this) recycle()
        return changed
    }
}
