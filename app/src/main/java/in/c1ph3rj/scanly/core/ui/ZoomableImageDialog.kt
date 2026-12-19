package `in`.c1ph3rj.scanly.core.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource

@Composable
fun ZoomableImageDialog(
    imagePath: String?,
    title: String,
    onDismiss: () -> Unit,
    contentRevision: Long = 0L,
) {
    Dialog(
        onDismissRequest = onDismiss,
        // Edge-to-edge dialog: Compose lays the window out behind transparent system bars,
        // and the viewer pads itself with statusBarsPadding()/navigationBarsPadding().
        // Do not set Window.statusBarColor/navigationBarColor here — both are deprecated
        // on Android 15 and flagged by Play.
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        val isLightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
        DisposableEffect(view, isLightBackground) {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightBackground
                controller.isAppearanceLightNavigationBars = isLightBackground
            }
            onDispose {}
        }

        ZoomableImageViewer(
            imagePath = imagePath,
            contentRevision = contentRevision,
            title = title,
            onNavigateUp = onDismiss,
            modifier = Modifier.background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            closeContentDescription = stringResource(R.string.zoomable_image_close),
        )
    }
}

@Composable
fun ZoomableImageViewer(
    imagePath: String?,
    title: String,
    contentRevision: Long,
    onNavigateUp: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    state: ZoomableImageState = rememberZoomableImageState(imagePath),
    closeContentDescription: String = stringResource(R.string.zoomable_image_back),
    allowParentHorizontalGestures: Boolean = false,
    showTopBar: Boolean = true,
    showZoomBadge: Boolean = true,
    onSingleTap: () -> Unit = {},
    onZoomActiveChange: (Boolean) -> Unit = {},
    /** Matte around the fitted image; embedded panes pass a surface colour instead of black. */
    canvasColor: Color = Color.Black,
    trailingAction: @Composable (
        zoomActive: Boolean,
        onResetZoom: () -> Unit,
    ) -> Unit = { zoomActive, onResetZoom ->
        if (zoomActive) {
            ChromeIconButton(
                icon = Icons.Filled.FitScreen,
                contentDescription = stringResource(R.string.zoomable_image_reset_zoom),
                onClick = onResetZoom,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        } else {
            Box(modifier = Modifier.size(44.dp))
        }
    },
) {
    val zoomActive = state.isZoomActive
    val resetZoom = rememberZoomReset(state)
    val currentOnZoomActiveChange by rememberUpdatedState(onZoomActiveChange)
    val currentOnSingleTap by rememberUpdatedState(onSingleTap)

    LaunchedEffect(imagePath) {
        state.reset()
    }

    LaunchedEffect(zoomActive) {
        currentOnZoomActiveChange(zoomActive)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            val imageLoad by rememberZoomableImageBitmap(imagePath, contentRevision)
            val imageBitmap = imageLoad.bitmap
            when {
                imageBitmap == null && imageLoad.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                        )
                    }
                }

                imageBitmap == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.zoomable_image_image_unavailable),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                else -> {
                    ZoomableImageCanvas(
                        imageBitmap = imageBitmap,
                        state = state,
                        onSingleTap = currentOnSingleTap,
                        allowParentHorizontalGestures = allowParentHorizontalGestures,
                        showZoomBadge = showZoomBadge,
                        modifier = Modifier.fillMaxSize(),
                        canvasColor = canvasColor,
                    )
                }
            }

            if (showTopBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onNavigateUp != null) {
                            ChromeIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = closeContentDescription,
                                onClick = onNavigateUp,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        MetricChip(
                            label = title,
                            containerColor = Color.Black.copy(alpha = 0.42f),
                            contentColor = Color.White,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        )
                    }
                    trailingAction(zoomActive, resetZoom)
                }
            }
        }
    }
}

/**
 * Zoomable viewer for an already-decoded [ImageBitmap] (e.g. PDF page renders).
 *
 * Pass a remembered [imageBitmap]: the default [state] belongs to it, so a new wrapper on every
 * recomposition would drop the zoom.
 */
@Composable
fun ZoomableBitmapViewer(
    imageBitmap: ImageBitmap,
    modifier: Modifier = Modifier,
    state: ZoomableImageState = rememberZoomableImageState(imageBitmap),
    allowParentHorizontalGestures: Boolean = false,
    onSingleTap: () -> Unit = {},
) {
    ZoomableImageCanvas(
        imageBitmap = imageBitmap,
        state = state,
        onSingleTap = onSingleTap,
        allowParentHorizontalGestures = allowParentHorizontalGestures,
        showZoomBadge = true,
        modifier = modifier.fillMaxSize(),
    )
}

@Stable
class ZoomableImageState() {
    internal var transform by mutableStateOf(ZoomTransform.Fitted)
        private set
    private var geometry = ZoomGeometry.Empty
    private var animation: Job? = null

    /** Derived, so readers recompose when zoom starts or ends and not on every animated frame. */
    val isZoomActive: Boolean by derivedStateOf { transform.scale > ZOOM_ACTIVE_THRESHOLD }

    /** Back to the fitted image at once. Use [animateReset] while the image is on screen. */
    fun reset() {
        stopAnimation()
        transform = ZoomTransform.Fitted
    }

    suspend fun animateReset() = animateTo(ZoomTransform.Fitted)

    /** Zooms in on [position] (pixels in the viewer), or back out when already zoomed. */
    internal suspend fun animateDoubleTapZoom(position: Offset) = animateTo(
        if (isZoomActive) {
            ZoomTransform.Fitted
        } else {
            geometry.zoomAround(transform, position, DOUBLE_TAP_SCALE)
        },
    )

    /** One step of a pinch or pan. Takes over from a running animation. */
    internal fun transformBy(centroid: Offset, pan: Offset, zoom: Float) {
        stopAnimation()
        val scale = (transform.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
        transform = geometry.zoomAround(transform, centroid, scale, pan)
    }

    internal fun isDragPastEdge(drag: Offset) = geometry.isDragPastEdge(transform, drag)

    /** The viewer was measured or resized: keep the image inside its new bounds. */
    internal fun updateGeometry(value: ZoomGeometry) {
        if (geometry == value) return
        geometry = value
        if (animation?.isActive != true) transform = value.clamp(transform)
    }

    private suspend fun animateTo(target: ZoomTransform) = coroutineScope {
        stopAnimation()
        animation = coroutineContext[Job]
        val start = transform
        animate(0f, 1f, animationSpec = tween(ZOOM_ANIMATION_MILLIS)) { fraction, _ ->
            transform = lerp(start, target, fraction)
        }
        transform = geometry.clamp(target)
    }

    private fun stopAnimation() {
        animation?.cancel()
        animation = null
    }
}

@Composable
fun rememberZoomableImageState(imageKey: Any?): ZoomableImageState =
    remember(imageKey) { ZoomableImageState() }

/** Click handler for "reset zoom" buttons: eases [state] back to the fitted image. */
@Composable
fun rememberZoomReset(state: ZoomableImageState): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(state, scope) { { scope.launch { state.animateReset() } } }
}

@Composable
private fun ZoomableImageCanvas(
    imageBitmap: ImageBitmap,
    state: ZoomableImageState,
    onSingleTap: () -> Unit,
    allowParentHorizontalGestures: Boolean,
    showZoomBadge: Boolean,
    modifier: Modifier = Modifier,
    canvasColor: Color = Color.Black,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    // Where the last touch went down; combinedClickable doesn't say where a double tap landed.
    val lastDown = remember { arrayOf(Offset.Zero) }

    val geometry = remember(containerSize, imageBitmap) {
        ZoomGeometry.fit(containerSize.toSize(), imageBitmap.width, imageBitmap.height)
    }
    SideEffect { state.updateGeometry(geometry) }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .background(canvasColor)
            .clipToBounds()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSingleTap,
                onDoubleClick = { scope.launch { state.animateDoubleTapZoom(lastDown[0]) } },
            )
            .pointerInput(state, allowParentHorizontalGestures) {
                awaitEachGesture {
                    lastDown[0] = awaitFirstDown(requireUnconsumed = false).position
                    var ownsGesture = false
                    var leftToParent = false
                    var drag = Offset.Zero
                    do {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.count { it.pressed }
                        val eventPan = event.calculatePan()
                        if (pressedPointers >= 2) {
                            ownsGesture = true
                        } else if (!ownsGesture && !leftToParent && pressedPointers == 1) {
                            // Distance from the start, not the path length: a finger that only
                            // trembles during a tap must not count as a pan.
                            drag += eventPan
                            if (drag.getDistance() > viewConfiguration.touchSlop) {
                                // One decision per gesture. A pager turns the page when nothing is
                                // zoomed, or when the swipe starts at that edge of a zoomed page.
                                leftToParent = allowParentHorizontalGestures &&
                                    (!state.isZoomActive || state.isDragPastEdge(drag))
                                ownsGesture = !leftToParent
                            }
                        }
                        if (ownsGesture) {
                            if (pressedPointers > 0) {
                                state.transformBy(
                                    centroid = event.calculateCentroid(useCurrent = true),
                                    pan = eventPan,
                                    zoom = event.calculateZoom(),
                                )
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (containerSize != IntSize.Zero) {
            androidx.compose.foundation.Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .size(
                        width = with(density) { geometry.fitted.width.toDp() },
                        height = with(density) { geometry.fitted.height.toDp() },
                    )
                    // Read here, in the draw phase, so zooming never recomposes the page.
                    .graphicsLayer {
                        val transform = state.transform
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offset.x
                        translationY = transform.offset.y
                        transformOrigin = TransformOrigin.Center
                    },
            )
        }

        if (showZoomBadge && state.isZoomActive) {
            ZoomBadge(
                state = state,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun ZoomBadge(state: ZoomableImageState, modifier: Modifier = Modifier) {
    val label by remember(state) { derivedStateOf { "${"%.1f".format(state.transform.scale)}x" } }
    MetricChip(
        label = label,
        modifier = modifier,
        containerColor = Color.Black.copy(alpha = 0.42f),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    )
}

private const val MIN_SCALE = 1f
private const val ZOOM_ACTIVE_THRESHOLD = 1.02f
private const val DOUBLE_TAP_SCALE = 3f
private const val MAX_SCALE = 6f

/** Same length as the PDF reader's continuous mode, so both modes feel alike. */
private const val ZOOM_ANIMATION_MILLIS = 220

/** [isLoading] separates "still decoding" from "could not decode", so a broken file is not an endless spinner. */
private data class ZoomableImageLoad(
    val bitmap: ImageBitmap?,
    val isLoading: Boolean,
)

@Composable
private fun rememberZoomableImageBitmap(imagePath: String?, contentRevision: Long) = produceState(
    initialValue = ZoomableImageLoad(bitmap = null, isLoading = imagePath != null),
    key1 = imagePath,
    key2 = contentRevision,
) {
    // Drop the previous page's bitmap so it doesn't flash while the new one decodes.
    value = ZoomableImageLoad(bitmap = null, isLoading = imagePath != null)
    val decoded = withContext(Dispatchers.IO) {
        imagePath?.let { path -> runCatching { decodeZoomableBitmap(path)?.apply { prepareToDraw() } }.getOrNull() }?.asImageBitmap()
    }
    value = ZoomableImageLoad(bitmap = decoded, isLoading = false)
}

private fun decodeZoomableBitmap(path: String) =
    BitmapFactory.Options().run {
        inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, this)
        val sampleSize = calculateSampleSize(
            width = outWidth,
            height = outHeight,
            maxDimension = 2_400,
        )
        BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            },
        )
    }

private fun calculateSampleSize(
    width: Int,
    height: Int,
    maxDimension: Int,
): Int {
    var sampleSize = 1
    var currentWidth = width
    var currentHeight = height
    while (currentWidth > maxDimension || currentHeight > maxDimension) {
        currentWidth /= 2
        currentHeight /= 2
        sampleSize *= 2
    }
    return sampleSize.coerceAtLeast(1)
}
