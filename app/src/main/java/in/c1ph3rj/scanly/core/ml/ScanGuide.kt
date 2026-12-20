package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import kotlin.math.roundToInt

/** Centred guide in frame coordinates. The extra border gives the detector background context. */
internal data class ScanGuide(val width: Float, val height: Float) {
    fun crop(bitmap: Bitmap): Bitmap {
        val w = (bitmap.width * width * 1.2f).roundToInt().coerceIn(1, bitmap.width)
        val h = (bitmap.height * height * 1.2f).roundToInt().coerceIn(1, bitmap.height)
        return Bitmap.createBitmap(bitmap, (bitmap.width - w) / 2, (bitmap.height - h) / 2, w, h)
    }

    fun toFrame(quad: DocumentCornerQuad, w: Int, h: Int, frameW: Int, frameH: Int): DocumentCornerQuad {
        fun map(point: NormalizedPoint) = NormalizedPoint(
            ((frameW - w) / 2 + point.x * w) / frameW,
            ((frameH - h) / 2 + point.y * h) / frameH,
        )
        return DocumentCornerQuad(map(quad.topLeft), map(quad.topRight), map(quad.bottomRight), map(quad.bottomLeft))
    }

    fun fit(quad: DocumentCornerQuad): Float {
        val sizeFit = minOf(quad.area() / (width * height), width * height / quad.area())
        val centerFit = (1f - DocumentQuadPolicy.centreOffset(quad) / 0.25f).coerceIn(0f, 1f)
        return sizeFit * 0.4f + centerFit * 0.6f
    }

    companion object {
        /** An ID-1 outline, level or upright, in a frame of [aspect] (width / height). */
        fun card(aspect: Float, orientation: CardOrientation = CardOrientation.LANDSCAPE): ScanGuide {
            val ratio = cardRatio(orientation)
            val width = minOf(0.82f, 0.70f * ratio / aspect)
            return ScanGuide(width, width * aspect / ratio)
        }

        /** Width / height of the card guide as drawn. */
        fun cardRatio(orientation: CardOrientation): Float = when (orientation) {
            CardOrientation.LANDSCAPE -> DocumentQuadPolicy.ID_CARD_ASPECT_RATIO
            CardOrientation.PORTRAIT -> 1f / DocumentQuadPolicy.ID_CARD_ASPECT_RATIO
        }

        fun book(aspect: Float) = ScanGuide(minOf(0.88f, 0.76f * 0.75f / aspect), 0.76f)
    }
}
