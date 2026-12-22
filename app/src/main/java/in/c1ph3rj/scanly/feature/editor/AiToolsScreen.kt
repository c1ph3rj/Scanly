package `in`.c1ph3rj.scanly.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.AiCleanup
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.feature.components.ShimmerBlock
import `in`.c1ph3rj.scanly.feature.components.rememberShimmerProgress

/** The AI tools of one page, with a large live preview. Filters are drawn on top of what is chosen here. */
@Composable
internal fun AiToolsScreen(
    page: ScanPage,
    cropQuad: DocumentCornerQuad,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    applyToAllPages: Boolean,
    isSaving: Boolean,
    onChange: (AiPageTools) -> Unit,
    onApplyToAllPagesChange: (Boolean) -> Unit,
    onDone: () -> Unit,
    onNavigateUp: () -> Unit,
) {
    val layout = rememberFilterPickerLayout(rememberWindowSizeInfo())
    val source by rememberEditorPreviewSource(
        rawImagePath = page.rawImagePath,
        fallbackImagePath = page.processedImagePath,
        rotationDegrees = rotationDegrees,
        cropQuad = cropQuad,
        adjustments = filterAdjustments,
        scanMode = page.scanMode,
    )
    val clean = rememberCleanedUpSource(source, filterAdjustments.ai.cleanup, filterAdjustments.cleanupStrength(selectedFilter))
    val filtered = rememberEditorFilteredBitmap(clean, selectedFilter, filterAdjustments.intensity)
    val preview = rememberEditorAdjustedPreview(source, selectedFilter, filtered, filterAdjustments)
    val title = stringResource(R.string.ai_tools_title)

    val previewPane: @Composable (Modifier) -> Unit = { modifier ->
        FilterLivePreviewPane(preview, stringResource(R.string.page_editor_page_editor_preview), modifier)
    }
    val controls: @Composable (Modifier) -> Unit = { modifier ->
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                AiToolsOptions(
                    source = source,
                    cleanupFailed = clean?.cleanupFailed == true,
                    ai = filterAdjustments.ai,
                    canFlatten = BookPageFlattening.appliesTo(page.scanMode, cropQuad),
                    applyToAllPages = applyToAllPages,
                    enabled = !isSaving,
                    onChange = onChange,
                    onApplyToAllPagesChange = onApplyToAllPagesChange,
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FilterPickerTopBar(
                label = title,
                onNavigateUp = onNavigateUp,
                onDone = onDone,
                contentMaxWidth = layout.chromeMaxWidth,
                horizontalPadding = layout.horizontalPadding,
            )
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            if (layout.mode == FilterPickerLayoutMode.TwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = layout.contentMaxWidth)
                        .padding(horizontal = layout.horizontalPadding)
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(layout.paneSpacing),
                ) {
                    previewPane(Modifier.weight(layout.previewWeight).fillMaxHeight())
                    controls(Modifier.weight(layout.controlsWeight).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = layout.contentMaxWidth)
                        .navigationBarsPadding()
                        .padding(horizontal = layout.horizontalPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    previewPane(Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp))
                    controls(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .widthIn(max = layout.controlsMaxWidth)
                            // Room for every option on a phone; shorter screens scroll it.
                            .heightIn(max = layout.controlsMaxHeight + ExtraControlsHeight),
                    )
                }
            }
        }
    }
}

private val ExtraControlsHeight: Dp = 110.dp

/** Clean up, flatten and sharpen, shared by the AI tools screen and the tablet's tool panel. */
@Composable
internal fun AiToolsOptions(
    source: EditorPreviewSource?,
    cleanupFailed: Boolean,
    ai: AiPageTools,
    canFlatten: Boolean,
    applyToAllPages: Boolean,
    enabled: Boolean,
    onChange: (AiPageTools) -> Unit,
    onApplyToAllPagesChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val previews = rememberCleanupPreviews(source)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.ai_tools_summary),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        if (cleanupFailed) {
            Text(
                text = stringResource(R.string.ai_tools_could_not_run),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.error,
            )
        }
        Row(Modifier.widthIn(max = 420.dp).fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiCleanup.entries.forEach { cleanup ->
                CleanupChoice(
                    label = cleanup.label(),
                    selected = ai.cleanup == cleanup,
                    isLoading = previews == null,
                    preview = previews?.get(cleanup),
                    enabled = enabled,
                    onSelect = { onChange(ai.copy(cleanup = cleanup)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (canFlatten) {
            AdjustSwitchRow(
                title = stringResource(R.string.ai_tools_flatten),
                summary = stringResource(R.string.ai_tools_flatten_summary),
                checked = ai.flatten,
                enabled = enabled,
                onCheckedChange = { onChange(ai.copy(flatten = it)) },
            )
        }
        val alreadySharp = rememberPageIsBlurry(source) == false
        AdjustSwitchRow(
            title = stringResource(R.string.filter_ai_sharpen_title),
            summary = stringResource(
                if (alreadySharp) R.string.filter_ai_sharpen_already_sharp else R.string.filter_ai_sharpen_summary,
            ),
            checked = ai.sharpen,
            // A sharp page is left unchanged, so the switch only stays usable to turn it back off.
            enabled = enabled && (ai.sharpen || !alreadySharp),
            onCheckedChange = { onChange(ai.copy(sharpen = it)) },
        )
        AdjustSwitchRow(
            title = stringResource(R.string.ai_tools_all_pages),
            summary = stringResource(R.string.ai_tools_all_pages_summary),
            checked = applyToAllPages,
            enabled = enabled,
            onCheckedChange = onApplyToAllPagesChange,
        )
    }
}

@Composable
private fun CleanupChoice(
    label: String,
    selected: Boolean,
    isLoading: Boolean,
    preview: ImageBitmap?,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(0.8f),
            shape = shape,
            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
        ) {
            val inner = Modifier.padding(5.dp).fillMaxSize().clip(RoundedCornerShape(11.dp))
            when {
                preview != null -> Image(
                    bitmap = preview,
                    contentDescription = null,
                    modifier = inner,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                )
                isLoading -> ShimmerBlock(rememberShimmerProgress(), RoundedCornerShape(11.dp), inner)
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Whether the editor offers AI tools: with the models in the app, or to turn off what a page uses. */
internal fun showsAiTools(ai: AiPageTools): Boolean = PageRestoration.isAvailable || !ai.isOff

/** These tools without Flatten where it does nothing: on ID cards and pages that fill the photo. */
internal fun AiPageTools.inUseOn(page: ScanPage?, cropQuad: DocumentCornerQuad?): AiPageTools =
    copy(flatten = flatten && page != null && BookPageFlattening.appliesTo(page.scanMode, cropQuad))

@Composable
private fun AiCleanup.label(): String = stringResource(
    when (this) {
        AiCleanup.OFF -> R.string.export_share_off
        AiCleanup.NO_SHADOW -> R.string.filter_ai_shadow_free
        AiCleanup.CLEAN -> R.string.filter_ai_clean
        AiCleanup.BLACK_AND_WHITE -> R.string.filter_ai_black_and_white
    },
)

/** The tools in use, such as "AI Clean + Flatten page"; null when there are none. */
@Composable
internal fun AiPageTools.summary(): String? = listOfNotNull(
    if (cleanup != AiCleanup.OFF) cleanup.label() else null,
    if (flatten) stringResource(R.string.ai_tools_flatten) else null,
    if (sharpen) stringResource(R.string.filter_ai_sharpen_title) else null,
).joinToString(" + ").ifEmpty { null }
