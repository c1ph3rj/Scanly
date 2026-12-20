package `in`.c1ph3rj.scanly.feature.tools

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import android.content.res.Resources
import android.graphics.ImageDecoder
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R

/**
 * Untinted tactile artwork inside a rounded outline. Transparent assets retain their material
 * colors in light, dark and pure-black themes; the parent card supplies the only background.
 *
 * The 4:3 art board and inset height leave air around each illustration, including the wider
 * document diagrams for Merge and Split. Decorative images have no separate semantics: the
 * card's localized title and caption already describe the action.
 */
@Composable
fun ToolArtStage(
    id: ToolActionId,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    artHeightFraction: Float = 0.78f,
) {
    Box(
        modifier = modifier.border(
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(cornerRadius),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val resources = LocalResources.current
        val artwork = id.artwork()
        // Measurement and decode completion should not recompose every tile. Keep the
        // same 4:3 slot while loading, and observe the bitmap only in the draw cache.
        key(artwork, resources) {
            val bitmap = remember { mutableStateOf(ToolArtCache.get(artwork)) }
            val scope = rememberCoroutineScope()
            Box(
                Modifier
                    .fillMaxHeight(artHeightFraction)
                    .aspectRatio(4f / 3f)
                    .onSizeChanged { size ->
                        val target = toolArtDecodeWidth(size.width, ToolArtWidthPx)
                        if (size.width > 0 && (bitmap.value?.width ?: 0) < target) {
                            scope.launch {
                                ToolArtCache.load(resources, artwork, size.width)?.let { bitmap.value = it }
                            }
                        }
                    }
                    .drawWithCache {
                        val image = bitmap.value ?: return@drawWithCache onDrawBehind {}
                        val scale = minOf(size.width / image.width, size.height / image.height)
                        val target = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt())
                        val offset = IntOffset(
                            ((size.width - target.width) / 2).roundToInt(),
                            ((size.height - target.height) / 2).roundToInt(),
                        )
                        onDrawBehind { drawImage(image, dstOffset = offset, dstSize = target) }
                    },
            )
        }
    }
}

/**
 * Decoded tool pictures, shared by every screen that shows them.
 *
 * `painterResource` decodes on the main thread during composition; with a picture on every card
 * that made the Tools tab's first frame slow. Here the first use decodes in the background, at
 * about the size it is shown at, and later uses are a map lookup. Decoding all sixteen at full size
 * into GPU memory made the first frames of Tools and Help & FAQ several times slower.
 *
 * The app drops the set when it leaves the screen ([ToolArtCache.clear]), so the bitmaps are only
 * held while they can be seen.
 */
object ToolArtCache {
    /** The best size decoded so far per picture; a larger one also serves smaller uses. */
    private val bitmaps = ConcurrentHashMap<Int, ImageBitmap>()

    // Two at a time: more would compete with the transition that brings the pictures in.
    private val decoder = Dispatchers.Default.limitedParallelism(2)

    /** The picture at whatever size it was last decoded, to show until [load] is done. */
    fun get(@DrawableRes id: Int): ImageBitmap? = bitmaps[id]

    suspend fun load(resources: Resources, @DrawableRes id: Int, widthPx: Int): ImageBitmap? {
        fun decoded() = bitmaps[id]?.takeIf { it.width >= toolArtDecodeWidth(widthPx, ToolArtWidthPx) }
        return decoded() ?: withContext(decoder) {
            decoded() ?: runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, id)) { decoder, info, _ ->
                    val width = toolArtDecodeWidth(widthPx, info.size.width)
                    decoder.setTargetSize(width, width * info.size.height / info.size.width)
                    // Not a hardware bitmap: that takes a GPU buffer and a wait for each picture, while
                    // the screen is sliding in. Uploading one this small with the first draw is cheaper.
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }.asImageBitmap()
            }.getOrNull()?.let { new -> bitmaps.merge(id, new) { old, _ -> if (old.width >= new.width) old else new } }
        }
    }

    fun clear() = bitmaps.clear()
}

/** Width of the artwork files. */
private const val ToolArtWidthPx = 512

/**
 * Width to decode a picture of [sourceWidth] at for a place [shownWidth] pixels wide: rounded up, so
 * that nearly equal places share one bitmap, and never larger than the picture itself.
 */
internal fun toolArtDecodeWidth(shownWidth: Int, sourceWidth: Int): Int {
    val step = 64
    return ((shownWidth + step - 1) / step * step).coerceIn(step, maxOf(step, sourceWidth)).coerceAtMost(sourceWidth)
}

@DrawableRes
internal fun ToolActionId.artwork(): Int = when (this) {
    ToolActionId.Scan -> R.drawable.tools_art_scan
    ToolActionId.ScanIdCard -> R.drawable.tools_art_scan_id_card
    ToolActionId.ScanBook -> R.drawable.tools_art_scan_book
    ToolActionId.Import -> R.drawable.tools_art_images_to_pdf
    ToolActionId.PdfSign -> R.drawable.tools_art_sign
    ToolActionId.PdfMerge -> R.drawable.tools_art_merge
    ToolActionId.PdfSplit -> R.drawable.tools_art_split
    ToolActionId.PdfCompress -> R.drawable.tools_art_compress
    ToolActionId.PdfToImages -> R.drawable.tools_art_pdf_to_jpg
    ToolActionId.PdfPassword -> R.drawable.tools_art_password
    ToolActionId.PdfWatermark -> R.drawable.tools_art_watermark
    ToolActionId.PdfReader -> R.drawable.tools_art_read_pdf
    ToolActionId.PdfImport -> R.drawable.tools_art_add_to_library
    ToolActionId.Qr -> R.drawable.tools_art_qr
    ToolActionId.ImageText -> R.drawable.tools_art_image_to_text
    ToolActionId.Signatures -> R.drawable.tools_art_signatures
}
