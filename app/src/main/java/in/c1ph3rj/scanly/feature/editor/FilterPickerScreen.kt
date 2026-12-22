package `in`.c1ph3rj.scanly.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.ui.ChromeIconButton
import `in`.c1ph3rj.scanly.core.ui.MetricChip
import `in`.c1ph3rj.scanly.core.ui.WindowSizeInfo
import `in`.c1ph3rj.scanly.core.ui.WindowWidthClass
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.feature.components.ShimmerBlock
import `in`.c1ph3rj.scanly.feature.components.rememberShimmerProgress
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.flow.first

/**
 * Full-screen filter picker with a large live preview so users can see how each
 * preset affects the cropped page (same pattern as [FilterCustomizeScreen]).
 */
@Composable
fun FilterPickerScreen(
    page: ScanPage,
    cropQuad: DocumentCornerQuad,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    pageRestorationEnabled: Boolean,
    filterAdjustments: PageFilterAdjustments,
    applyFilterToAllPages: Boolean,
    isSaving: Boolean,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    onDone: () -> Unit,
    onNavigateUp: () -> Unit,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    val layout = rememberFilterPickerLayout(windowSizeInfo)

    // Large live preview: crop + selected filter + current adjustments.
    val source by rememberEditorPreviewSource(
        rawImagePath = page.rawImagePath,
        fallbackImagePath = page.processedImagePath,
        rotationDegrees = rotationDegrees,
        cropQuad = cropQuad,
        restoreWithAi = pageRestorationEnabled,
        adjustments = filterAdjustments,
        scanMode = page.scanMode,
    )
    val filtered = rememberEditorFilteredBitmap(source, selectedFilter, filterAdjustments.intensity, pageRestorationEnabled)
    val livePreview = rememberEditorAdjustedPreview(source, selectedFilter, filtered, filterAdjustments)
    val presets = visibleFilterPresets(pageRestorationEnabled, selectedFilter)
    val previewState by rememberFilterPreviewBitmaps(source, presets, pageRestorationEnabled)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FilterPickerTopBar(
                selectedFilter = selectedFilter,
                onNavigateUp = onNavigateUp,
                onDone = onDone,
                contentMaxWidth = layout.chromeMaxWidth,
                horizontalPadding = layout.horizontalPadding,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (layout.mode) {
                FilterPickerLayoutMode.TwoPane -> {
                    TwoPaneFilterPickerBody(
                        livePreview = livePreview,
                        previewState = previewState,
                        presets = presets,
                        selectedFilter = selectedFilter,
                        applyFilterToAllPages = applyFilterToAllPages,
                        isSaving = isSaving,
                        onSelectFilter = onSelectFilter,
                        onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
                        layout = layout,
                    )
                }

                FilterPickerLayoutMode.Stacked -> {
                    StackedFilterPickerBody(
                        livePreview = livePreview,
                        previewState = previewState,
                        presets = presets,
                        selectedFilter = selectedFilter,
                        applyFilterToAllPages = applyFilterToAllPages,
                        isSaving = isSaving,
                        onSelectFilter = onSelectFilter,
                        onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
                        layout = layout,
                    )
                }
            }
        }
    }
}

private enum class FilterPickerLayoutMode {
    TwoPane,
    Stacked,
}

private data class FilterPickerLayoutSpec(
    val mode: FilterPickerLayoutMode,
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val chromeMaxWidth: Dp,
    val controlsMaxWidth: Dp,
    val controlsMaxHeight: Dp,
    val previewWeight: Float,
    val controlsWeight: Float,
    val paneSpacing: Dp,
)

@Composable
private fun rememberFilterPickerLayout(windowSizeInfo: WindowSizeInfo): FilterPickerLayoutSpec {
    val shared = rememberEditorTwoPaneSpec(windowSizeInfo)
    if (shared != null) {
        return FilterPickerLayoutSpec(
            mode = FilterPickerLayoutMode.TwoPane,
            horizontalPadding = shared.horizontalPadding,
            contentMaxWidth = shared.contentMaxWidth,
            chromeMaxWidth = shared.chromeMaxWidth,
            controlsMaxWidth = shared.controlsMaxWidth,
            controlsMaxHeight = Dp.Unspecified,
            previewWeight = shared.previewWeight,
            controlsWeight = shared.controlsWeight,
            paneSpacing = shared.paneSpacing,
        )
    }

    val controlsMaxHeight = when {
        windowSizeInfo.useCompactLandscapeLayout -> 210.dp
        windowSizeInfo.isTablet && !windowSizeInfo.isLandscape -> 400.dp
        windowSizeInfo.widthClass == WindowWidthClass.Medium -> 340.dp
        else -> 300.dp
    }

    return FilterPickerLayoutSpec(
        mode = FilterPickerLayoutMode.Stacked,
        horizontalPadding = if (windowSizeInfo.isTablet) {
            windowSizeInfo.horizontalPadding
        } else {
            16.dp
        },
        contentMaxWidth = if (windowSizeInfo.isTablet) {
            windowSizeInfo.contentMaxWidth
        } else {
            Dp.Unspecified
        },
        chromeMaxWidth = if (windowSizeInfo.isTablet) 900.dp else Dp.Unspecified,
        controlsMaxWidth = if (windowSizeInfo.isTablet) {
            windowSizeInfo.toolFormMaxWidth
        } else {
            Dp.Unspecified
        },
        controlsMaxHeight = controlsMaxHeight,
        previewWeight = 0.55f,
        controlsWeight = 0.45f,
        paneSpacing = 16.dp,
    )
}

@Composable
private fun TwoPaneFilterPickerBody(
    livePreview: EditorPreview,
    previewState: FilterPreviewState,
    presets: List<PageFilterPreset>,
    selectedFilter: PageFilterPreset,
    applyFilterToAllPages: Boolean,
    isSaving: Boolean,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    layout: FilterPickerLayoutSpec,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = layout.contentMaxWidth)
            .padding(horizontal = layout.horizontalPadding)
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(layout.paneSpacing),
    ) {
        FilterLivePreviewPane(
            previewBitmap = livePreview,
            selectedFilter = selectedFilter,
            modifier = Modifier
                .weight(layout.previewWeight)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
        )
        Box(
            modifier = Modifier
                .weight(layout.controlsWeight)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            FilterControlsPane(
                previewState = previewState,
                presets = presets,
                selectedFilter = selectedFilter,
                applyFilterToAllPages = applyFilterToAllPages,
                isSaving = isSaving,
                fillHeight = true,
                onSelectFilter = onSelectFilter,
                onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = layout.controlsMaxWidth),
            )
        }
    }
}

@Composable
private fun StackedFilterPickerBody(
    livePreview: EditorPreview,
    previewState: FilterPreviewState,
    presets: List<PageFilterPreset>,
    selectedFilter: PageFilterPreset,
    applyFilterToAllPages: Boolean,
    isSaving: Boolean,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    layout: FilterPickerLayoutSpec,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = layout.contentMaxWidth)
            .navigationBarsPadding()
            .padding(horizontal = layout.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilterLivePreviewPane(
            previewBitmap = livePreview,
            selectedFilter = selectedFilter,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
        )

        var controlsModifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
        if (layout.controlsMaxWidth != Dp.Unspecified) {
            controlsModifier = controlsModifier.widthIn(max = layout.controlsMaxWidth)
        }
        if (layout.controlsMaxHeight != Dp.Unspecified) {
            controlsModifier = controlsModifier.heightIn(max = layout.controlsMaxHeight)
        }

        FilterControlsPane(
            previewState = previewState,
            presets = presets,
            selectedFilter = selectedFilter,
            applyFilterToAllPages = applyFilterToAllPages,
            isSaving = isSaving,
            fillHeight = false,
            onSelectFilter = onSelectFilter,
            onApplyFilterToAllPagesChange = onApplyFilterToAllPagesChange,
            modifier = controlsModifier,
        )
    }
}

@Composable
private fun FilterPickerTopBar(
    selectedFilter: PageFilterPreset,
    onNavigateUp: () -> Unit,
    onDone: () -> Unit,
    contentMaxWidth: Dp,
    horizontalPadding: Dp,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = contentMaxWidth)
                .padding(horizontal = horizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChromeIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.zoomable_image_back),
                onClick = onNavigateUp,
                containerColor = colorScheme.surfaceContainerHighest,
                contentColor = colorScheme.onSurface,
            )
            MetricChip(
                label = selectedFilter.toDisplayLabel(),
                containerColor = colorScheme.surfaceContainerHighest,
                contentColor = colorScheme.onSurface,
            )
            ChromeIconButton(
                icon = Icons.Filled.Check,
                contentDescription = stringResource(R.string.camera_capture_chrome_done),
                onClick = onDone,
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun FilterLivePreviewPane(
    previewBitmap: EditorPreview,
    selectedFilter: PageFilterPreset,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            EditorPreviewContent(
                previewBitmap,
                stringResource(R.string.filter_picker_filter_preview, selectedFilter.toDisplayLabel()),
            )
            // No filter-name badge here: the top bar already names the selected filter.
        }
    }
}

@Composable
private fun FilterControlsPane(
    previewState: FilterPreviewState,
    presets: List<PageFilterPreset>,
    selectedFilter: PageFilterPreset,
    applyFilterToAllPages: Boolean,
    isSaving: Boolean,
    fillHeight: Boolean,
    onSelectFilter: (PageFilterPreset) -> Unit,
    onApplyFilterToAllPagesChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(top = 14.dp, bottom = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.filter_picker_filters),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.filter_picker_tap_a_preset_to_update),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillHeight) Modifier.weight(1f) else Modifier)
                    .padding(horizontal = 16.dp)
                    .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FilterScopeOption(
                    applyToAllPages = applyFilterToAllPages,
                    enabled = !isSaving,
                    onApplyToAllPagesChange = onApplyFilterToAllPagesChange,
                )

                FilterSelector(
                    presets = presets,
                    selectedFilter = selectedFilter,
                    previewState = previewState,
                    onSelectFilter = onSelectFilter,
                    gridLayout = fillHeight,
                    modifier = if (fillHeight) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                )

                if (!fillHeight) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
internal fun FilterScopeOption(
    applyToAllPages: Boolean,
    enabled: Boolean,
    onApplyToAllPagesChange: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Toggleable Surface: the ripple is clipped to the rounded card, and the whole card is one
    // switch for accessibility (the Switch below only mirrors the state).
    Surface(
        checked = applyToAllPages,
        onCheckedChange = onApplyToAllPagesChange,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(
            width = 1.dp,
            color = if (applyToAllPages) colorScheme.primary else colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.filter_picker_apply_filter_to_all_pages),
                    color = colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = stringResource(R.string.filter_picker_filter_only_crop_rotation_and),
                    color = colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = applyToAllPages,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colorScheme.onPrimary,
                    checkedTrackColor = colorScheme.primary,
                    checkedBorderColor = colorScheme.primary,
                    uncheckedThumbColor = colorScheme.outline,
                    uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = colorScheme.outline,
                    disabledCheckedThumbColor = colorScheme.onPrimary.copy(alpha = 0.72f),
                    disabledCheckedTrackColor = colorScheme.primary.copy(alpha = 0.42f),
                    disabledCheckedBorderColor = colorScheme.primary.copy(alpha = 0.42f),
                    disabledUncheckedThumbColor = colorScheme.onSurface.copy(alpha = 0.38f),
                    disabledUncheckedTrackColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    disabledUncheckedBorderColor = colorScheme.outline.copy(alpha = 0.5f),
                ),
            )
        }
    }
}

@Composable
internal fun FilterSelector(
    presets: List<PageFilterPreset>,
    selectedFilter: PageFilterPreset,
    previewState: FilterPreviewState,
    onSelectFilter: (PageFilterPreset) -> Unit,
    gridLayout: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val shimmer = if (previewState.isLoading) rememberShimmerProgress() else null

    LaunchedEffect(selectedFilter, gridLayout, presets) {
        val targetIndex = presets.indexOf(selectedFilter)
        if (targetIndex < 0) return@LaunchedEffect
        if (gridLayout) {
            val layout = snapshotFlow { gridState.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
            val item = layout.visibleItemsInfo.find { it.index == targetIndex }
            if (item == null || item.offset.y < layout.viewportStartOffset ||
                item.offset.y + item.size.height > layout.viewportEndOffset
            ) {
                gridState.animateScrollToItem(targetIndex)
            }
        } else {
            val layout = snapshotFlow { listState.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
            val item = layout.visibleItemsInfo.find { it.index == targetIndex }
            if (item == null || item.offset < layout.viewportStartOffset ||
                item.offset + item.size > layout.viewportEndOffset
            ) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (gridLayout) {
            // Landscape side panel: 2-column grid uses vertical space instead of
            // a short horizontal strip with empty chrome around it.
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(presets, key = { it.storageValue }) { filter ->
                    FilterItem(
                        filter = filter,
                        isSelected = selectedFilter == filter,
                        preview = previewState.previews[filter],
                        shimmer = shimmer,
                        onSelect = { onSelectFilter(filter) },
                        modifier = Modifier.fillMaxWidth(),
                        compact = true,
                    )
                }
            }
        } else {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(presets, key = { it.storageValue }) { filter ->
                    FilterItem(
                        filter = filter,
                        isSelected = selectedFilter == filter,
                        preview = previewState.previews[filter],
                        shimmer = shimmer,
                        onSelect = { onSelectFilter(filter) },
                        modifier = Modifier.width(112.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterItem(
    filter: PageFilterPreset,
    isSelected: Boolean,
    preview: ImageBitmap?,
    shimmer: State<Float>?,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val thumbHeight = if (compact) 96.dp else 120.dp
    Surface(
        onClick = onSelect,
        modifier = modifier,
        color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
        ),
    ) {
        Box(
            modifier = Modifier
                .padding(if (compact) 6.dp else 8.dp)
                .fillMaxWidth()
                .height(thumbHeight),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(16.dp),
            ) {
                if (preview == null && shimmer != null) {
                    ShimmerBlock(shimmer, RoundedCornerShape(16.dp), Modifier.fillMaxSize())
                } else if (preview == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = filter.shortLabel(),
                            color = colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Image(
                        bitmap = preview,
                        contentDescription = stringResource(R.string.filter_picker_filter_thumbnail, filter.toDisplayLabel()),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = filter.toDisplayLabel(),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.filter_picker_selected_filter),
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun PageFilterPreset.toDisplayLabel(): String = when (this) {
    PageFilterPreset.ORIGINAL -> appString(R.string.filter_customize_original)
    PageFilterPreset.AUTO -> appString(R.string.filter_customize_auto)
    PageFilterPreset.AI_SHADOW_FREE -> appString(R.string.filter_ai_shadow_free)
    PageFilterPreset.AI_CLEAN -> appString(R.string.filter_ai_clean)
    PageFilterPreset.AI_BLACK_AND_WHITE -> appString(R.string.filter_ai_black_and_white)
    PageFilterPreset.MAGIC_COLOR -> appString(R.string.filter_customize_magic_color)
    PageFilterPreset.NATURAL_COLOR -> appString(R.string.filter_customize_natural)
    PageFilterPreset.VIVID_COLOR -> appString(R.string.filter_customize_vivid)
    PageFilterPreset.SCREEN -> appString(R.string.filter_customize_screen)
    PageFilterPreset.GRAYSCALE -> appString(R.string.filter_customize_grayscale)
    PageFilterPreset.BLACK_AND_WHITE -> "B&W"
    PageFilterPreset.WHITEBOARD -> appString(R.string.filter_customize_whiteboard)
    PageFilterPreset.FADED -> appString(R.string.filter_customize_faded_text)
}

private fun PageFilterPreset.shortLabel(): String = when (this) {
    PageFilterPreset.ORIGINAL -> "O"
    PageFilterPreset.AUTO -> "A"
    PageFilterPreset.AI_SHADOW_FREE -> "AI"
    PageFilterPreset.AI_CLEAN -> "AI"
    PageFilterPreset.AI_BLACK_AND_WHITE -> "AI"
    PageFilterPreset.MAGIC_COLOR -> "M"
    PageFilterPreset.NATURAL_COLOR -> "N"
    PageFilterPreset.VIVID_COLOR -> "V"
    PageFilterPreset.SCREEN -> "SC"
    PageFilterPreset.GRAYSCALE -> "G"
    PageFilterPreset.BLACK_AND_WHITE -> "B&W"
    PageFilterPreset.WHITEBOARD -> "WB"
    PageFilterPreset.FADED -> "FT"
}
