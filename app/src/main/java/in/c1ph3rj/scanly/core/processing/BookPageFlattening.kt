package `in`.c1ph3rj.scanly.core.processing

import android.graphics.Bitmap
import android.graphics.Matrix
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.NormalizedPoint
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.domain.model.ScanMode

/**
 * Flattens a curved book page with the page restoration models. The page is straightened with a
 * little of its surroundings kept ([CROP_MARGIN] of the page on each side), so the model can see
 * where the page edge runs, and the model then crops to the page itself.
 *
 * On 120 real phone photos (readable text against the plain straightened page) a 3% margin
 * gave +7.8% and +11.8% on the two halves, against +2.3% and +9.6% for the tight crop and
 * +1.0% and +3.6% for 6%.
 */
object BookPageFlattening {
    const val CROP_MARGIN = 0.03f

    /**
     * Book and Document pages with a real page outline. ID cards are rigid; a quad that is the
     * whole frame means the image is already a flat page (PDF render, screenshot, clean scan).
     */
    fun appliesTo(scanMode: ScanMode, cropQuad: DocumentCornerQuad?): Boolean =
        scanMode != ScanMode.ID_CARD && cropQuad != null && !cropQuad.isWholeFrame()

    /** The flattened page, or null when page restoration is unavailable or fails. */
    fun flatten(orientedBitmap: Bitmap, quad: DocumentCornerQuad): Bitmap? {
        if (!PageRestoration.isAvailable) return null
        val loose = runCatching {
            PerspectiveBitmapTransform.correct(orientedBitmap, quad.expandedBy(CROP_MARGIN))
        }.getOrNull() ?: return null
        return try {
            PageRestoration.flatten(loose)
        } finally {
            loose.recycle()
        }
    }
}

/**
 * The quad grown by [margin] of the page's own size on every side, following its perspective
 * (the page's unit square mapped through the quad's homography), clamped to the photo.
 */
internal fun DocumentCornerQuad.expandedBy(margin: Float): DocumentCornerQuad {
    val toPhoto = Matrix()
    val unitSquare = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
    val corners = floatArrayOf(
        topLeft.x, topLeft.y, topRight.x, topRight.y,
        bottomRight.x, bottomRight.y, bottomLeft.x, bottomLeft.y,
    )
    if (!toPhoto.setPolyToPoly(unitSquare, 0, corners, 0, 4)) return this
    val lo = -margin
    val hi = 1f + margin
    val grown = floatArrayOf(lo, lo, hi, lo, hi, hi, lo, hi)
    toPhoto.mapPoints(grown)
    fun point(i: Int) = NormalizedPoint(grown[i].coerceIn(0f, 1f), grown[i + 1].coerceIn(0f, 1f))
    val expanded = DocumentCornerQuad(point(0), point(2), point(4), point(6))
    return if (expanded.isConvex()) expanded else this
}

/** Every corner within 1% of the matching image corner. */
internal fun DocumentCornerQuad.isWholeFrame(tolerance: Float = 0.01f): Boolean {
    fun near(a: Float, b: Float) = kotlin.math.abs(a - b) <= tolerance
    return near(topLeft.x, 0f) && near(topLeft.y, 0f) && near(topRight.x, 1f) && near(topRight.y, 0f) &&
        near(bottomRight.x, 1f) && near(bottomRight.y, 1f) && near(bottomLeft.x, 0f) && near(bottomLeft.y, 1f)
}
