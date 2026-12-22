package `in`.c1ph3rj.scanly.feature.editor

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import `in`.c1ph3rj.scanly.core.engine.PageEngine
import `in`.c1ph3rj.scanly.core.engine.PagePhotos
import `in`.c1ph3rj.scanly.core.engine.PageRecipe
import `in`.c1ph3rj.scanly.core.engine.PreparedPage
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Live editor preview, drawn by [PageEngine] so it matches the saved page. Each engine phase is
 * remembered on its own, so a change redoes only its phase and the ones after it:
 * [rememberEditorPreviewSource] (clean page), [rememberEditorFilteredBitmap] (look) and
 * [rememberEditorAdjustedPreview] (tone).
 *
 * A page with only a processed image is already finished and is shown as it is.
 */
@Composable
internal fun rememberEditorPreview(
    rawImagePath: String?,
    fallbackImagePath: String?,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    cropQuad: DocumentCornerQuad? = null,
    filterAdjustments: PageFilterAdjustments = PageFilterAdjustments.Default,
    restoreWithAi: Boolean,
    scanMode: ScanMode = ScanMode.DOCUMENT,
): EditorPreview {
    val source by rememberEditorPreviewSource(
        rawImagePath, fallbackImagePath, rotationDegrees, cropQuad, restoreWithAi, filterAdjustments, scanMode,
    )
    val filtered = rememberEditorFilteredBitmap(source, selectedFilter, filterAdjustments.intensity, restoreWithAi)
    return rememberEditorAdjustedPreview(source, selectedFilter, filtered, filterAdjustments)
}

internal sealed interface EditorPreview {
    data object Loading : EditorPreview
    data object Unavailable : EditorPreview
    data class Ready(val image: ImageBitmap) : EditorPreview
}

/** The clean page every look is drawn from; [page] is null when the image could not be read. */
internal class EditorPreviewSource(
    val page: PreparedPage?,
    val isProcessedFallback: Boolean,
) {
    private val drawing = Mutex()
    private val drawn = RecentlyUsed<Triple<PageFilterPreset, Float, Boolean>, Bitmap>(MAX_LOOKS)

    /** The page in [look], kept for a while so going back to it is instant. Do not recycle it. */
    suspend fun draw(look: PageFilterPreset, intensity: Float, restoreWithAi: Boolean): Bitmap? {
        val page = page ?: return null
        val key = Triple(look, intensity, restoreWithAi)
        return drawing.withLock {
            drawn[key] ?: page.drawnIn(look, intensity, restoreWithAi).also { image ->
                // The page itself means the look could not be drawn: try again next time.
                if (image !== page.bitmap) drawn[key] = image
            }
        }
    }

    private companion object {
        const val MAX_LOOKS = 3
    }
}

/**
 * The clean pages the editor made last. The editor, Filters and Adjust each show the same page, and
 * flattening it takes the models a while, so it is made once and shared.
 */
internal object EditorPreviewCache {
    /** The page as it is, and with one cleanup switch flipped or without adjustments (Compare). */
    private const val MAX_PAGES = 2

    private val making = Mutex()
    private val pages = RecentlyUsed<PageKey, EditorPreviewSource>(MAX_PAGES)

    /** One page is made at a time, so a second screen asking for the same page waits for it. */
    suspend fun page(
        path: String,
        rotationDegrees: Int,
        recipe: PageRecipe,
        make: suspend () -> EditorPreviewSource,
    ): EditorPreviewSource {
        // A retake can put a new photo behind the same path.
        val file = File(path)
        val key = PageKey(path, file.lastModified(), file.length(), rotationDegrees, recipe)
        return making.withLock {
            pages[key] ?: make().also {
                currentCoroutineContext().ensureActive()
                if (it.page != null) pages[key] = it
            }
        }
    }

    /** Lets go of the images; screens that show one keep it. */
    fun clear() = pages.clear()

    private data class PageKey(
        val path: String,
        val modifiedAt: Long,
        val bytes: Long,
        val rotationDegrees: Int,
        val recipe: PageRecipe,
    )
}

/** Keeps the [limit] entries used last. */
private class RecentlyUsed<Key, Value>(private val limit: Int) {
    private val entries = LinkedHashMap<Key, Value>()

    @Synchronized
    operator fun get(key: Key): Value? = entries.remove(key)?.also { entries[key] = it }

    @Synchronized
    operator fun set(key: Key, value: Value) {
        entries.remove(key)
        entries[key] = value
        while (entries.size > limit) entries.remove(entries.keys.first())
    }

    @Synchronized
    fun clear() = entries.clear()
}

/** Whether AI sharpen helps this page; null until it is measured, or if unknown. Only Adjust asks. */
@Composable
internal fun rememberPageIsBlurry(source: EditorPreviewSource?): Boolean? = key(source) {
    produceState<Boolean?>(initialValue = null) {
        if (source == null || source.isProcessedFallback) return@produceState
        value = withContext(Dispatchers.Default) { source.page?.isBlurry }
    }.value
}

/** Phase 1, the clean page. Null while it is being made. */
@Composable
internal fun rememberEditorPreviewSource(
    rawImagePath: String?,
    fallbackImagePath: String?,
    rotationDegrees: Int,
    cropQuad: DocumentCornerQuad?,
    restoreWithAi: Boolean,
    /** Only what changes the page before its look matters here: straighten, show-through and AI sharpen. */
    adjustments: PageFilterAdjustments = PageFilterAdjustments.Default,
    scanMode: ScanMode = ScanMode.DOCUMENT,
): State<EditorPreviewSource?> {
    val recipe = cleanPageRecipe(cropQuad, adjustments, scanMode, restoreWithAi)
    return key(rawImagePath, fallbackImagePath, rotationDegrees, recipe) {
        produceState<EditorPreviewSource?>(initialValue = null) {
            value = withContext(Dispatchers.Default) {
                if (rawImagePath != null) {
                    EditorPreviewCache.page(rawImagePath, rotationDegrees, recipe) {
                        EditorPreviewSource(preparePreview(rawImagePath, rotationDegrees, recipe), isProcessedFallback = false)
                    }
                } else {
                    // Already cropped, turned and cleaned when it was saved.
                    val page = fallbackImagePath?.let { preparePreview(it, rotationDegrees = 0, PageRecipe()) }
                    EditorPreviewSource(page, isProcessedFallback = true)
                }
            }
        }
    }
}

/**
 * Only the parts of the recipe that change the clean page, so it can be the key for making it again.
 * The AI setting counts only when it flattens this page: otherwise it changes nothing before the look.
 */
private fun cleanPageRecipe(
    cropQuad: DocumentCornerQuad?,
    adjustments: PageFilterAdjustments,
    scanMode: ScanMode,
    restoreWithAi: Boolean,
): PageRecipe {
    val recipe = PageRecipe(
        outline = cropQuad,
        adjustments = PageFilterAdjustments(
            aiSharpen = adjustments.aiSharpen,
            removeShowThrough = adjustments.removeShowThrough,
            straighten = adjustments.straighten,
        ),
        scanMode = scanMode,
        restoreWithAi = restoreWithAi,
    )
    return recipe.copy(restoreWithAi = recipe.flattens)
}

/** The clean page at preview size, uncropped when it cannot be cut out; null if the file is unreadable. */
private suspend fun preparePreview(path: String, rotationDegrees: Int, recipe: PageRecipe): PreparedPage? {
    val photo = PagePhotos.readPreview(path, rotationDegrees) ?: return null
    return runCatchingImageWork { PageEngine.prepare(photo, recipe) }.getOrElse {
        // The engine took the photo over, so it has to be read again.
        val uncropped = PagePhotos.readPreview(path, rotationDegrees) ?: return null
        PageEngine.prepare(uncropped, recipe.copy(outline = null))
    }
}

/** The page in this look, or the clean page itself when there is no look or it cannot be drawn. */
private fun PreparedPage.drawnIn(look: PageFilterPreset, intensity: Float, restoreWithAi: Boolean): Bitmap =
    if (look == PageFilterPreset.ORIGINAL) bitmap else {
        runCatchingImageWork { PageEngine.draw(this, look, intensity, restoreWithAi).bitmap }.getOrElse { bitmap }
    }

private data class LookRequest(
    val source: EditorPreviewSource,
    val look: PageFilterPreset,
    val intensity: Float,
    val restoreWithAi: Boolean,
)

/** Phase 2, the look. Null while it is being drawn. */
@Composable
internal fun rememberEditorFilteredBitmap(
    source: EditorPreviewSource?,
    selectedFilter: PageFilterPreset,
    intensity: Float,
    restoreWithAi: Boolean,
): Bitmap? {
    val page = source?.page ?: return null
    if (source.isProcessedFallback || selectedFilter == PageFilterPreset.ORIGINAL) return page.bitmap
    return rememberRenderedPreview(LookRequest(source, selectedFilter, intensity, restoreWithAi)) {
        it.source.draw(it.look, it.intensity, it.restoreWithAi)
    }
}

/**
 * Phase 3, the tone: the final preview for [selectedFilter] on [source]. While a slider moves, the
 * last finished image stays on screen until the next render lands; a new page, crop or preset
 * starts from Loading.
 */
@Composable
internal fun rememberEditorAdjustedPreview(
    source: EditorPreviewSource?,
    selectedFilter: PageFilterPreset,
    filtered: Bitmap?,
    adjustments: PageFilterAdjustments,
): EditorPreview {
    val preview = rememberEditorAdjustedPreviewNow(source, filtered, adjustments)
    val held = remember { HeldEditorPreview() }
    val scope = source to selectedFilter
    SideEffect {
        if (preview is EditorPreview.Ready) held.update(scope, preview)
    }
    if (preview == EditorPreview.Loading) held.readyFor(scope)?.let { return it }
    return preview
}

private class HeldEditorPreview {
    private var scope: Any? = null
    private var ready: EditorPreview.Ready? = null

    fun update(scope: Any, ready: EditorPreview.Ready) {
        this.scope = scope
        this.ready = ready
    }

    fun readyFor(scope: Any): EditorPreview.Ready? = ready?.takeIf { this.scope == scope }
}

@Composable
private fun rememberEditorAdjustedPreviewNow(
    source: EditorPreviewSource?,
    filtered: Bitmap?,
    adjustments: PageFilterAdjustments,
): EditorPreview {
    if (source == null) return EditorPreview.Loading
    if (source.page == null) return EditorPreview.Unavailable
    if (filtered == null) return EditorPreview.Loading

    // Everything else in the adjustments is already in [filtered].
    val tone = PageFilterAdjustments(
        brightness = adjustments.brightness,
        contrast = adjustments.contrast,
        saturation = adjustments.saturation,
        sharpness = adjustments.sharpness,
    )
    val adjusted = if (source.isProcessedFallback || tone.isDefault) filtered else {
        rememberRenderedPreview(filtered to tone) { (drawn, tonal) -> PageEngine.tone(drawn, tonal) }
            ?: return EditorPreview.Loading
    }
    return remember(adjusted) { EditorPreview.Ready(adjusted.asImageBitmap()) }
}

@Composable
private fun <Request, Output> rememberRenderedPreview(request: Request, render: suspend (Request) -> Output): Output? {
    val latestRequest by rememberUpdatedState(request)
    val latestRender by rememberUpdatedState(render)
    val result by produceState<Pair<Request, Output>?>(initialValue = null) {
        // Wait for a cancelled native render to finish before starting the newest request.
        snapshotFlow { latestRequest }.collectLatest { input ->
            val renderInput = latestRender
            value = input to withContext(Dispatchers.Default) { renderInput(input) }
        }
    }
    return result?.takeIf { it.first == request }?.second
}

/**
 * The whole upright photo in the page's look for the crop canvas, where the outline must sit on the
 * full frame: no crop, cleanup or tone.
 */
@Composable
internal fun rememberCropCanvasPreviewBitmap(
    rawImagePath: String?,
    fallbackImagePath: String?,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    restoreWithAi: Boolean,
): State<ImageBitmap?> = produceState<ImageBitmap?>(
    initialValue = null,
    rawImagePath,
    fallbackImagePath,
    rotationDegrees,
    selectedFilter,
    restoreWithAi,
) {
    value = withContext(Dispatchers.Default) {
        val sourcePath = rawImagePath ?: fallbackImagePath ?: return@withContext null
        val rotation = if (rawImagePath != null) rotationDegrees else 0
        val page = preparePreview(sourcePath, rotation, PageRecipe()) ?: return@withContext null
        val drawn = page.drawnIn(selectedFilter, intensity = 1f, restoreWithAi)
        if (drawn !== page.bitmap) page.bitmap.recycle()
        drawn.asImageBitmap()
    }
}

internal data class FilterPreviewState(
    val isLoading: Boolean,
    val previews: Map<PageFilterPreset, ImageBitmap>,
)

/** Every look in [presets] as a small picture of the page. */
@Composable
internal fun rememberFilterPreviewBitmaps(
    source: EditorPreviewSource?,
    presets: List<PageFilterPreset> = PageFilterPreset.entries,
    restoreWithAi: Boolean,
): State<FilterPreviewState> = key(source, presets, restoreWithAi) {
    produceState(initialValue = FilterPreviewState(isLoading = true, previews = emptyMap())) {
        if (source == null) return@produceState
        val previews = withContext(Dispatchers.Default) {
            val page = source.page ?: return@withContext emptyMap<PageFilterPreset, ImageBitmap>()
            runCatchingImageWork { PageEngine.drawThumbnails(page, presets, restoreWithAi) }
                .getOrDefault(emptyMap())
                .mapValues { (_, image) -> image.asImageBitmap() }
        }
        value = FilterPreviewState(isLoading = false, previews = previews)
    }
}

/** Looks the filter pickers offer: AI looks only with AI page restoration on, plus the page's current look. */
internal fun visibleFilterPresets(
    pageRestorationEnabled: Boolean,
    selectedFilter: PageFilterPreset,
): List<PageFilterPreset> = PageFilterPreset.entries.filter { preset ->
    !preset.isAiRestoration || preset == selectedFilter ||
        (pageRestorationEnabled && PageRestoration.isAvailable)
}
