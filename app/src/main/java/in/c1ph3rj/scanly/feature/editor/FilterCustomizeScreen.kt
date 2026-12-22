package `in`.c1ph3rj.scanly.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import kotlin.math.roundToInt
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.compose.ui.res.stringResource

/**
 * Full-screen filter customization with adaptive large-screen layouts.
 *
 * - Hold **Compare** to preview the selected filter without custom adjustments
 * - Controls scroll with a thin Material scrollbar when content overflows
 * - Preview stays fixed; only the controls region scrolls when needed
 */
@Composable
fun FilterCustomizeScreen(
    page: ScanPage,
    cropQuad: DocumentCornerQuad,
    rotationDegrees: Int,
    selectedFilter: PageFilterPreset,
    pageRestorationEnabled: Boolean,
    filterAdjustments: PageFilterAdjustments,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    onNavigateUp: () -> Unit,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    var comparing by remember { mutableStateOf(false) }

    val source by rememberEditorPreviewSource(
        rawImagePath = page.rawImagePath,
        fallbackImagePath = page.processedImagePath,
        rotationDegrees = rotationDegrees,
        cropQuad = cropQuad,
        restoreWithAi = pageRestorationEnabled,
        adjustments = filterAdjustments,
        scanMode = page.scanMode,
    )
    val aiSharpen = aiSharpenControl(pageRestorationEnabled, filterAdjustments, rememberPageIsBlurry(source))
    val baseFilter = rememberEditorFilteredBitmap(source, selectedFilter, intensity = 1f, pageRestorationEnabled)
    val currentFilter = if (filterAdjustments.intensity == 1f) baseFilter else {
        rememberEditorFilteredBitmap(source, selectedFilter, filterAdjustments.intensity, pageRestorationEnabled)
    }
    val adjustedPreview = rememberEditorAdjustedPreview(
        source,
        selectedFilter,
        currentFilter,
        filterAdjustments,
    )

    val showCompare = comparing && !filterAdjustments.isDefault
    val displayedPreview = if (showCompare) {
        rememberEditorAdjustedPreview(source, selectedFilter, baseFilter, PageFilterAdjustments.Default)
    } else adjustedPreview
    val layout = rememberCustomizeLayout(windowSizeInfo)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CustomizeTopBar(
                onNavigateUp = onNavigateUp,
                onReset = onReset,
                onDone = onDone,
                resetEnabled = !filterAdjustments.isDefault,
                compareEnabled = !filterAdjustments.isDefault,
                comparing = showCompare,
                onComparePressedChange = { pressed -> comparing = pressed },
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
                CustomizeLayoutMode.TwoPane -> {
                    TwoPaneCustomizeBody(
                        previewBitmap = displayedPreview,
                        comparing = showCompare,
                        selectedFilter = selectedFilter,
                        filterAdjustments = filterAdjustments,
                        aiSharpen = aiSharpen,
                        scanMode = page.scanMode,
                        onAdjustmentsChange = onAdjustmentsChange,
                        layout = layout,
                    )
                }

                CustomizeLayoutMode.Stacked -> {
                    StackedCustomizeBody(
                        previewBitmap = displayedPreview,
                        comparing = showCompare,
                        selectedFilter = selectedFilter,
                        filterAdjustments = filterAdjustments,
                        aiSharpen = aiSharpen,
                        scanMode = page.scanMode,
                        onAdjustmentsChange = onAdjustmentsChange,
                        layout = layout,
                    )
                }
            }
        }
    }
}

private enum class CustomizeLayoutMode {
    TwoPane,
    Stacked,
}

private data class CustomizeLayoutSpec(
    val mode: CustomizeLayoutMode,
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val chromeMaxWidth: Dp,
    val controlsMaxWidth: Dp,
    val controlsMaxHeight: Dp,
    val useTwoColumnSliders: Boolean,
    val previewWeight: Float,
    val controlsWeight: Float,
    val paneSpacing: Dp,
)

@Composable
private fun rememberCustomizeLayout(windowSizeInfo: WindowSizeInfo): CustomizeLayoutSpec {
    val shared = rememberEditorTwoPaneSpec(windowSizeInfo)
    if (shared != null) {
        return CustomizeLayoutSpec(
            mode = CustomizeLayoutMode.TwoPane,
            horizontalPadding = shared.horizontalPadding,
            contentMaxWidth = shared.contentMaxWidth,
            chromeMaxWidth = shared.chromeMaxWidth,
            controlsMaxWidth = shared.controlsMaxWidth,
            controlsMaxHeight = Dp.Unspecified,
            // Single-column sliders read cleaner in the narrower tool rail.
            useTwoColumnSliders = false,
            previewWeight = shared.previewWeight,
            controlsWeight = shared.controlsWeight,
            paneSpacing = shared.paneSpacing,
        )
    }

    val controlsMaxHeight = when {
        windowSizeInfo.useCompactLandscapeLayout -> 200.dp
        windowSizeInfo.isTablet && !windowSizeInfo.isLandscape -> 420.dp
        windowSizeInfo.widthClass == WindowWidthClass.Medium -> 360.dp
        else -> 320.dp
    }

    return CustomizeLayoutSpec(
        mode = CustomizeLayoutMode.Stacked,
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
        useTwoColumnSliders = false,
        previewWeight = 0.58f,
        controlsWeight = 0.42f,
        paneSpacing = 16.dp,
    )
}

@Composable
private fun TwoPaneCustomizeBody(
    previewBitmap: EditorPreview,
    comparing: Boolean,
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    aiSharpen: AiSharpenControl?,
    scanMode: ScanMode,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    layout: CustomizeLayoutSpec,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = layout.contentMaxWidth)
            .padding(horizontal = layout.horizontalPadding)
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(layout.paneSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CustomizePreviewPane(
            previewBitmap = previewBitmap,
            comparing = comparing,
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
            CustomizeControlsPane(
                selectedFilter = selectedFilter,
                filterAdjustments = filterAdjustments,
                aiSharpen = aiSharpen,
                scanMode = scanMode,
                onAdjustmentsChange = onAdjustmentsChange,
                useTwoColumnSliders = layout.useTwoColumnSliders,
                fillHeight = true,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = layout.controlsMaxWidth),
            )
        }
    }
}

@Composable
private fun StackedCustomizeBody(
    previewBitmap: EditorPreview,
    comparing: Boolean,
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    aiSharpen: AiSharpenControl?,
    scanMode: ScanMode,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    layout: CustomizeLayoutSpec,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = layout.contentMaxWidth)
            .navigationBarsPadding()
            .padding(horizontal = layout.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CustomizePreviewPane(
            previewBitmap = previewBitmap,
            comparing = comparing,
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
        CustomizeControlsPane(
            selectedFilter = selectedFilter,
            filterAdjustments = filterAdjustments,
            aiSharpen = aiSharpen,
            scanMode = scanMode,
            onAdjustmentsChange = onAdjustmentsChange,
            useTwoColumnSliders = false,
            fillHeight = false,
            modifier = controlsModifier,
        )
    }
}

@Composable
private fun CustomizeTopBar(
    onNavigateUp: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    resetEnabled: Boolean,
    compareEnabled: Boolean,
    comparing: Boolean,
    onComparePressedChange: (Boolean) -> Unit,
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
                label = if (comparing) stringResource(R.string.filter_customize_compare) else stringResource(R.string.filter_customize_adjust),
                containerColor = if (comparing) {
                    colorScheme.primaryContainer
                } else {
                    colorScheme.surfaceContainerHighest
                },
                contentColor = if (comparing) {
                    colorScheme.onPrimaryContainer
                } else {
                    colorScheme.onSurface
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompareIconButton(
                    enabled = compareEnabled,
                    active = comparing,
                    onPressedChange = onComparePressedChange,
                )
                ChromeIconButton(
                    icon = Icons.Outlined.RestartAlt,
                    contentDescription = stringResource(R.string.filter_customize_reset_adjustments),
                    onClick = onReset,
                    enabled = resetEnabled,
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
}

/**
 * Hold to compare the selected filter without custom adjustments.
 * Releases back to the adjusted preview.
 */
@Composable
internal fun CompareIconButton(
    enabled: Boolean,
    active: Boolean,
    onPressedChange: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = when {
        !enabled -> colorScheme.surfaceContainer
        active -> colorScheme.primary
        else -> colorScheme.surfaceContainerHighest
    }
    val contentColor = when {
        !enabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
        active -> colorScheme.onPrimary
        else -> colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .size(44.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        onPressedChange(false)
                    }
                }
            },
        color = containerColor,
        shape = MaterialTheme.shapes.large,
        border = if (active) {
            BorderStroke(1.dp, colorScheme.primary)
        } else {
            null
        },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Compare,
                contentDescription = stringResource(R.string.filter_customize_hold_to_compare_with_filter),
                tint = contentColor,
            )
        }
    }
}

@Composable
private fun CustomizePreviewPane(
    previewBitmap: EditorPreview,
    comparing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            EditorPreviewContent(
                preview = previewBitmap,
                description = if (comparing) {
                    stringResource(R.string.filter_customize_selected_filter_without_adjustments)
                } else {
                    stringResource(R.string.filter_customize_filter_adjustment_preview)
                },
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                // Opaque enough to read over the black letterbox as well as over the page.
                color = if (comparing) {
                    colorScheme.primary.copy(alpha = 0.92f)
                } else {
                    Color(0xE6252A29)
                },
                border = if (comparing) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                shape = CircleShape,
            ) {
                Text(
                    text = if (comparing) stringResource(R.string.filter_customize_filter_only) else stringResource(R.string.filter_customize_adjusted),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CustomizeControlsPane(
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    aiSharpen: AiSharpenControl?,
    scanMode: ScanMode,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    useTwoColumnSliders: Boolean,
    fillHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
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
                .padding(top = 16.dp, bottom = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.filter_customize_customize_filter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.filter_customize_fine_tune_on_this_page, selectedFilter.toDisplayLabel()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable sliders + trailing scrollbar in the leftover space.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillHeight) Modifier.weight(1f) else Modifier)
                    .padding(start = 18.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(scrollState)
                        .padding(end = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (useTwoColumnSliders) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IntensityAdjustmentSlider(
                                selectedFilter = selectedFilter,
                                filterAdjustments = filterAdjustments,
                                onAdjustmentsChange = onAdjustmentsChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                AdjustmentSlider(
                                    label = stringResource(R.string.filter_customize_brightness),
                                    valuePercent = filterAdjustments.brightnessPercent(),
                                    valueRange = -100f..100f,
                                    onValueChange = { percent ->
                                        onAdjustmentsChange(
                                            filterAdjustments.copy(brightness = percent / 100f).sanitized(),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AdjustmentSlider(
                                    label = stringResource(R.string.filter_customize_contrast),
                                    valuePercent = filterAdjustments.contrastPercent(),
                                    valueRange = -100f..100f,
                                    onValueChange = { percent ->
                                        onAdjustmentsChange(
                                            filterAdjustments.copy(contrast = percent / 100f).sanitized(),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                AdjustmentSlider(
                                    label = stringResource(R.string.filter_customize_saturation),
                                    valuePercent = filterAdjustments.saturationPercent(),
                                    valueRange = -100f..100f,
                                    onValueChange = { percent ->
                                        onAdjustmentsChange(
                                            filterAdjustments.copy(saturation = percent / 100f).sanitized(),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AdjustmentSlider(
                                    label = stringResource(R.string.filter_customize_sharpness),
                                    valuePercent = filterAdjustments.sharpnessPercent(),
                                    valueRange = 0f..100f,
                                    onValueChange = { percent ->
                                        onAdjustmentsChange(
                                            filterAdjustments.copy(sharpness = percent / 100f).sanitized(),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        IntensityAdjustmentSlider(
                            selectedFilter = selectedFilter,
                            filterAdjustments = filterAdjustments,
                            onAdjustmentsChange = onAdjustmentsChange,
                        )
                        AdjustmentSlider(
                            label = stringResource(R.string.filter_customize_brightness),
                            valuePercent = filterAdjustments.brightnessPercent(),
                            valueRange = -100f..100f,
                            onValueChange = { percent ->
                                onAdjustmentsChange(
                                    filterAdjustments.copy(brightness = percent / 100f).sanitized(),
                                )
                            },
                        )
                        AdjustmentSlider(
                            label = stringResource(R.string.filter_customize_contrast),
                            valuePercent = filterAdjustments.contrastPercent(),
                            valueRange = -100f..100f,
                            onValueChange = { percent ->
                                onAdjustmentsChange(
                                    filterAdjustments.copy(contrast = percent / 100f).sanitized(),
                                )
                            },
                        )
                        AdjustmentSlider(
                            label = stringResource(R.string.filter_customize_saturation),
                            valuePercent = filterAdjustments.saturationPercent(),
                            valueRange = -100f..100f,
                            onValueChange = { percent ->
                                onAdjustmentsChange(
                                    filterAdjustments.copy(saturation = percent / 100f).sanitized(),
                                )
                            },
                        )
                        AdjustmentSlider(
                            label = stringResource(R.string.filter_customize_sharpness),
                            valuePercent = filterAdjustments.sharpnessPercent(),
                            valueRange = 0f..100f,
                            onValueChange = { percent ->
                                onAdjustmentsChange(
                                    filterAdjustments.copy(sharpness = percent / 100f).sanitized(),
                                )
                            },
                        )
                    }
                    CleanUpRows(scanMode, filterAdjustments, onAdjustmentsChange)
                    if (aiSharpen != null) {
                        AiSharpenRow(aiSharpen, filterAdjustments, onAdjustmentsChange)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                VerticalContentScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .width(6.dp),
                )
            }
        }
    }
}

/**
 * The adjustment sliders on their own (strength, brightness, contrast, saturation, sharpness), for
 * the tablet editor's tool panel where they sit beside the page instead of on a separate screen.
 */
@Composable
internal fun FilterAdjustmentSliders(
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    modifier: Modifier = Modifier,
    scanMode: ScanMode,
    aiSharpen: AiSharpenControl? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IntensityAdjustmentSlider(
            selectedFilter = selectedFilter,
            filterAdjustments = filterAdjustments,
            onAdjustmentsChange = onAdjustmentsChange,
        )
        AdjustmentSlider(
            label = stringResource(R.string.filter_customize_brightness),
            valuePercent = filterAdjustments.brightnessPercent(),
            valueRange = -100f..100f,
            onValueChange = { percent ->
                onAdjustmentsChange(filterAdjustments.copy(brightness = percent / 100f).sanitized())
            },
        )
        AdjustmentSlider(
            label = stringResource(R.string.filter_customize_contrast),
            valuePercent = filterAdjustments.contrastPercent(),
            valueRange = -100f..100f,
            onValueChange = { percent ->
                onAdjustmentsChange(filterAdjustments.copy(contrast = percent / 100f).sanitized())
            },
        )
        AdjustmentSlider(
            label = stringResource(R.string.filter_customize_saturation),
            valuePercent = filterAdjustments.saturationPercent(),
            valueRange = -100f..100f,
            onValueChange = { percent ->
                onAdjustmentsChange(filterAdjustments.copy(saturation = percent / 100f).sanitized())
            },
        )
        AdjustmentSlider(
            label = stringResource(R.string.filter_customize_sharpness),
            valuePercent = filterAdjustments.sharpnessPercent(),
            valueRange = 0f..100f,
            onValueChange = { percent ->
                onAdjustmentsChange(filterAdjustments.copy(sharpness = percent / 100f).sanitized())
            },
        )
        CleanUpRows(scanMode, filterAdjustments, onAdjustmentsChange)
        if (aiSharpen != null) {
            AiSharpenRow(aiSharpen, filterAdjustments, onAdjustmentsChange)
        }
    }
}

/** Straighten and show-through switches in Adjust. ID cards are placed by their edges, so they never straighten. */
@Composable
private fun CleanUpRows(
    scanMode: ScanMode,
    filterAdjustments: PageFilterAdjustments,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
) {
    if (scanMode != ScanMode.ID_CARD) {
        AdjustSwitchRow(
            title = stringResource(R.string.page_straighten_title),
            summary = stringResource(R.string.page_straighten_summary),
            checked = filterAdjustments.straighten,
            onCheckedChange = { onAdjustmentsChange(filterAdjustments.copy(straighten = it)) },
        )
    }
    AdjustSwitchRow(
        title = stringResource(R.string.page_show_through_title),
        summary = stringResource(R.string.page_show_through_summary),
        checked = filterAdjustments.removeShowThrough,
        onCheckedChange = { onAdjustmentsChange(filterAdjustments.copy(removeShowThrough = it)) },
    )
}

/** The AI sharpen switch in Adjust. [pageIsBlurry] stays true once the page was sharpened; null if unknown. */
internal data class AiSharpenControl(val pageIsBlurry: Boolean?)

/**
 * Shown when AI page restoration is on (or the page already uses AI sharpen, so it can be turned
 * off again); null hides the switch.
 */
internal fun aiSharpenControl(
    pageRestorationEnabled: Boolean,
    filterAdjustments: PageFilterAdjustments,
    pageIsBlurry: Boolean?,
): AiSharpenControl? =
    if (filterAdjustments.aiSharpen || (pageRestorationEnabled && PageRestoration.isAvailable)) {
        AiSharpenControl(pageIsBlurry)
    } else {
        null
    }

@Composable
private fun AiSharpenRow(
    control: AiSharpenControl,
    filterAdjustments: PageFilterAdjustments,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
) {
    val checked = filterAdjustments.aiSharpen
    val alreadySharp = control.pageIsBlurry == false
    // A sharp page is left unchanged, so the switch only stays usable to turn it back off.
    val enabled = checked || !alreadySharp
    AdjustSwitchRow(
        title = stringResource(R.string.filter_ai_sharpen_title),
        summary = stringResource(
            if (alreadySharp) R.string.filter_ai_sharpen_already_sharp else R.string.filter_ai_sharpen_summary,
        ),
        checked = checked,
        enabled = enabled,
        onCheckedChange = { onAdjustmentsChange(filterAdjustments.copy(aiSharpen = it)) },
    )
}

@Composable
private fun AdjustSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * Strength slider for the selected preset. Stays at 100% (the preset as designed) by default and
 * is disabled on Original, where there is no filter look to scale.
 */
@Composable
private fun IntensityAdjustmentSlider(
    selectedFilter: PageFilterPreset,
    filterAdjustments: PageFilterAdjustments,
    onAdjustmentsChange: (PageFilterAdjustments) -> Unit,
    modifier: Modifier = Modifier,
) {
    AdjustmentSlider(
        label = stringResource(R.string.filter_customize_intensity),
        valuePercent = filterAdjustments.intensityPercent(),
        valueRange = 0f..150f,
        onValueChange = { percent ->
            onAdjustmentsChange(
                filterAdjustments.copy(intensity = percent.roundToInt() / 100f).sanitized(),
            )
        },
        modifier = modifier,
        signed = false,
        suffix = "%",
        enabled = selectedFilter != PageFilterPreset.ORIGINAL,
    )
}

@Composable
private fun AdjustmentSlider(
    label: String,
    valuePercent: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    signed: Boolean = true,
    suffix: String = "",
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val contentAlpha = if (enabled) 1f else 0.38f
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface.copy(alpha = contentAlpha),
            )
            Surface(
                color = colorScheme.surfaceContainerHighest.copy(alpha = contentAlpha),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = when {
                        !signed -> "$valuePercent$suffix"
                        valuePercent > 0 -> "+$valuePercent$suffix"
                        else -> "$valuePercent$suffix"
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                )
            }
        }
        Slider(
            value = valuePercent.toFloat(),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = colorScheme.primary,
                activeTrackColor = colorScheme.primary,
                inactiveTrackColor = colorScheme.surfaceContainerHighest,
            ),
        )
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
