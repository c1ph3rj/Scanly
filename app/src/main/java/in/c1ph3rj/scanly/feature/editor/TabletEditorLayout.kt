package `in`.c1ph3rj.scanly.feature.editor

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.domain.model.AiPageTools
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanPage

/** The tools that work in place beside the page; the rest open their own screens. */
internal enum class TabletEditorTool { Ai, Filters, Adjust }

/**
 * Tablet page editor: the page takes the room, and every tool sits in one panel next to it (a
 * side panel in landscape, a dock under the page when held upright). AI tools, Filters and
 * Adjust change the page in place; Crop, Rotate and Sign open their own screens; Retake and Delete act at once.
 */
@Composable
internal fun TabletEditorBody(
    page: ScanPage,
    cropQuad: DocumentCornerQuad,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    applyFilterToAllPages: Boolean,
    isSaving: Boolean,
    landscape: Boolean,
    activeTool: TabletEditorTool,
    onActiveToolChange: (TabletEditorTool) -> Unit,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    applyAiToAllPages: Boolean,
    onAiToolsChange: (AiPageTools) -> Unit,
    onApplyAiToAllPagesChange: (Boolean) -> Unit,
    onFilterAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    onResetFilterAdjustments: () -> Unit,
    onOpenCrop: () -> Unit,
    onOpenSign: (() -> Unit)?,
    onRetake: () -> Unit,
    onDelete: () -> Unit,
    /** The page; `filterOnly` leaves the adjustments out while Compare is held. */
    preview: @Composable (Modifier, filterOnly: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val source by rememberEditorPreviewSource(
        rawImagePath = page.rawImagePath,
        fallbackImagePath = page.processedImagePath,
        rotationDegrees = rotationDegrees,
        cropQuad = cropQuad,
        adjustments = filterAdjustments,
        scanMode = page.scanMode,
    )
    val ai = filterAdjustments.ai
    val clean = rememberCleanedUpSource(source, ai.cleanup)
    val filterPreviews by rememberFilterPreviewBitmaps(clean)
    val enabled = !isSaving
    val adjusted = !filterAdjustments.isDefault
    var comparing by remember { mutableStateOf(false) }
    val filterOnly = comparing && adjusted

    val tools: @Composable (Modifier) -> Unit = { buttonModifier ->
        EditorToolButton(Icons.Filled.Crop, stringResource(R.string.page_crop_crop), false, enabled, buttonModifier, onClick = onOpenCrop)
        EditorToolButton(Icons.AutoMirrored.Filled.RotateRight, stringResource(R.string.page_editor_tool_rotate), false, enabled, buttonModifier, onClick = onOpenCrop)
        if (showsAiTools(ai)) {
            EditorToolButton(
                Icons.Outlined.AutoAwesome,
                stringResource(R.string.ai_tools_title),
                activeTool == TabletEditorTool.Ai,
                enabled,
                buttonModifier,
            ) { onActiveToolChange(TabletEditorTool.Ai) }
        }
        EditorToolButton(
            Icons.Outlined.PhotoFilter,
            stringResource(R.string.filter_picker_filters),
            activeTool == TabletEditorTool.Filters,
            enabled,
            buttonModifier,
        ) { onActiveToolChange(TabletEditorTool.Filters) }
        EditorToolButton(
            Icons.Outlined.Tune,
            stringResource(if (adjusted) R.string.filter_customize_adjusted else R.string.filter_customize_adjust),
            activeTool == TabletEditorTool.Adjust,
            enabled,
            buttonModifier,
        ) { onActiveToolChange(TabletEditorTool.Adjust) }
        if (onOpenSign != null) {
            EditorToolButton(Icons.Outlined.Draw, stringResource(R.string.page_image_preview_sign), false, enabled, buttonModifier, onClick = onOpenSign)
        }
    }
    val pageActions: @Composable (Modifier) -> Unit = { buttonModifier ->
        EditorToolButton(Icons.Outlined.CameraAlt, stringResource(R.string.document_detail_retake), false, enabled, buttonModifier, onClick = onRetake)
        EditorToolButton(
            Icons.Outlined.Delete,
            stringResource(R.string.library_card_presentation_delete),
            false,
            enabled,
            buttonModifier,
            contentColor = MaterialTheme.colorScheme.error,
            onClick = onDelete,
        )
    }
    val options: @Composable (Modifier, Boolean) -> Unit = { optionsModifier, grid ->
        Column(optionsModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (activeTool) {
                TabletEditorTool.Ai -> AiToolsOptions(
                    source = source,
                    cleanupFailed = clean?.cleanupFailed == true,
                    ai = ai,
                    canFlatten = BookPageFlattening.appliesTo(page.scanMode, cropQuad),
                    applyToAllPages = applyAiToAllPages,
                    enabled = enabled,
                    onChange = onAiToolsChange,
                    onApplyToAllPagesChange = onApplyAiToAllPagesChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (grid) Modifier.weight(1f) else Modifier.heightIn(max = 340.dp))
                        .verticalScroll(rememberScrollState()),
                )
                TabletEditorTool.Filters -> {
                    AiToolsBaseRow(ai.inUseOn(page, cropQuad)) { onActiveToolChange(TabletEditorTool.Ai) }
                    FilterSelector(
                        selectedFilter = selectedFilter,
                        previewState = filterPreviews,
                        onSelectFilter = onSelectFilter,
                        gridLayout = grid,
                        modifier = if (grid) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth(),
                    )
                    FilterScopeOption(
                        applyToAllPages = applyFilterToAllPages,
                        enabled = enabled,
                        onApplyToAllPagesChange = onApplyFilterToAllPagesChange,
                    )
                }
                TabletEditorTool.Adjust -> {
                    FilterAdjustmentSliders(
                        scanMode = page.scanMode,
                        selectedFilter = selectedFilter,
                        filterAdjustments = filterAdjustments,
                        onAdjustmentsChange = onFilterAdjustmentsChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (grid) Modifier.weight(1f) else Modifier.heightIn(max = 220.dp))
                            .verticalScroll(rememberScrollState()),
                    )
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompareIconButton(
                            enabled = enabled && adjusted,
                            active = filterOnly,
                            onPressedChange = { comparing = it },
                        )
                        TextButton(onClick = onResetFilterAdjustments, enabled = enabled && adjusted) {
                            Text(stringResource(R.string.page_crop_reset))
                        }
                    }
                }
            }
        }
    }

    if (landscape) {
        Row(
            modifier = modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            preview(Modifier.weight(1f).fillMaxHeight(), filterOnly)
            Surface(
                modifier = Modifier.width(408.dp).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .selectableGroup(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        tools(Modifier.fillMaxWidth())
                        HorizontalDivider(Modifier.width(48.dp).padding(vertical = 6.dp))
                        pageActions(Modifier.fillMaxWidth())
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
                        Text(
                            text = when (activeTool) {
                                TabletEditorTool.Ai -> stringResource(R.string.ai_tools_title)
                                TabletEditorTool.Filters -> stringResource(R.string.filter_picker_filters)
                                TabletEditorTool.Adjust -> stringResource(R.string.filter_customize_adjust)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(12.dp))
                        options(Modifier.fillMaxWidth().weight(1f), true)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            preview(Modifier.fillMaxWidth().weight(1f), filterOnly)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        // Equal shares: long translations shrink or wrap, and Delete always fits.
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tools(Modifier.weight(1f).fillMaxHeight())
                        VerticalDivider(Modifier.height(40.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        pageActions(Modifier.weight(1f).fillMaxHeight())
                    }
                    options(Modifier.fillMaxWidth().padding(horizontal = 4.dp), false)
                }
            }
        }
    }
}

@Composable
private fun EditorToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        selected -> colors.onSecondaryContainer
        else -> contentColor
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (selected) colors.secondaryContainer else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.semantics {
            this.selected = selected
            role = Role.Tab
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            EditorToolLabel(text = label, color = tint)
        }
    }
}
