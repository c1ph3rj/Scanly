package `in`.c1ph3rj.scanly.feature.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.c1ph3rj.scanly.core.ui.ThumbnailCache
import `in`.c1ph3rj.scanly.domain.model.ScanDocument
import javax.inject.Inject

/**
 * First-page pictures for the Recent documents widget, cut to the size they are shown at with
 * rounded corners. Bitmaps travel to the launcher with the widget and their total size is limited,
 * so each one stays under 60 KB whatever the size of the scan or the density of the screen.
 */
internal class WidgetThumbnails @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val cache: ThumbnailCache,
) {
    suspend fun load(document: ScanDocument): Bitmap? {
        val path = document.coverThumbnailPath ?: return null
        val density = context.resources.displayMetrics.density.coerceIn(1f, MAX_DENSITY)
        val width = (WIDTH_DP * density).toInt()
        val height = (HEIGHT_DP * density).toInt()
        val source = cache.decode(path, targetPx = height * 2, contentRevision = document.updatedAtMillis)
            ?: return null

        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        // Fill the frame and keep the top of the page, where its title is.
        val scale = maxOf(width / source.width.toFloat(), height / source.height.toFloat())
        val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((width - source.width * scale) / 2f, 0f)
                },
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader }
        val radius = CORNER_DP * density
        Canvas(result).drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
        return result
    }

    private companion object {
        const val WIDTH_DP = 34
        const val HEIGHT_DP = 44
        const val CORNER_DP = 5
        const val MAX_DENSITY = 3f
    }
}
