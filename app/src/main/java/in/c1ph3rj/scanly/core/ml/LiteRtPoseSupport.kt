package `in`.c1ph3rj.scanly.core.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

internal data class PreparedImage(
    val inputBuffer: ByteBuffer,
    val scale: Float,
    val padX: Float,
    val padY: Float,
)

/** Letterboxes [bitmap] into the model input as RGB in [-1, 1]. */
internal fun prepareInput(
    bitmap: Bitmap,
    inputWidth: Int,
    inputHeight: Int,
): PreparedImage {
    val scale = minOf(inputWidth / bitmap.width.toFloat(), inputHeight / bitmap.height.toFloat())
    val scaledWidth = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val scaledHeight = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    val padX = (inputWidth - scaledWidth) / 2f
    val padY = (inputHeight - scaledHeight) / 2f
    val scaledBitmap = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
    val canvasBitmap = Bitmap.createBitmap(inputWidth, inputHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(canvasBitmap)
    canvas.drawColor(Color.rgb(LiteRtPoseConstants.LETTERBOX_COLOR, LiteRtPoseConstants.LETTERBOX_COLOR, LiteRtPoseConstants.LETTERBOX_COLOR))
    canvas.drawBitmap(scaledBitmap, padX, padY, null)

    val pixels = IntArray(inputWidth * inputHeight)
    canvasBitmap.getPixels(pixels, 0, inputWidth, 0, 0, inputWidth, inputHeight)
    val inputBuffer = ByteBuffer.allocateDirect(inputWidth * inputHeight * LiteRtPoseConstants.INPUT_CHANNELS * LiteRtPoseConstants.FLOAT_BYTES)
        .order(ByteOrder.nativeOrder())

    pixels.forEach { pixel ->
        inputBuffer.putFloat(Color.red(pixel) / 127.5f - 1f)
        inputBuffer.putFloat(Color.green(pixel) / 127.5f - 1f)
        inputBuffer.putFloat(Color.blue(pixel) / 127.5f - 1f)
    }
    inputBuffer.rewind()

    if (scaledBitmap !== bitmap) {
        scaledBitmap.recycle()
    }
    canvasBitmap.recycle()

    return PreparedImage(
        inputBuffer = inputBuffer,
        scale = scale,
        padX = padX,
        padY = padY,
    )
}

internal object LiteRtPoseConstants {
    const val DEFAULT_THREAD_COUNT = 4
    const val INPUT_CHANNELS = 3
    const val FLOAT_BYTES = 4
    const val LETTERBOX_COLOR = 114
}
