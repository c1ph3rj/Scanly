package `in`.c1ph3rj.scanly.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.core.ui.ScanlyTestTags
import `in`.c1ph3rj.scanly.ui.ScanlyIcons

/**
 * How much of a tab's bottom edge the floating bar covers; zero beside the rail or without a bar.
 * Tabs scroll behind the bar, so each adds this to the end of its content and under its snackbars.
 */
internal val LocalTabBarSpace = compositionLocalOf { 0.dp }

/** Height of the bar with the gap beneath it, see [LocalTabBarSpace]. */
@Composable
internal fun floatingTabBarSpace(): Dp = floatingTabBarHeight() + BarBottomGap

@Composable
private fun floatingTabBarHeight(): Dp {
    // Two label lines always fit, also with large accessibility fonts.
    val labelLine = with(LocalDensity.current) { LabelLineHeight.toDp() }
    return maxOf(68.dp, labelLine * 2 + 38.dp)
}

/**
 * The phone's tab bar: a rounded bar floating over the page, with the capture button in its middle.
 * Each icon draws its own selection so the highlight never crosses the capture button.
 */
@Composable
internal fun FloatingTabBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val light = colors.background.luminance() > 0.5f
    val page = colors.background
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    Box(
        modifier = modifier
            .fillMaxWidth()
            // The page fades out behind the bar and is gone below it, where the system bar's strip
            // of page colour follows. Only drawn: touches beside the bar still reach the page.
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        0f to page.copy(alpha = 0f),
                        0.55f to page.copy(alpha = 0.8f),
                        0.9f to page,
                    ),
                )
            }
            .padding(start = 16.dp, top = FadeRise, end = 16.dp, bottom = BarBottomGap),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(floatingTabBarHeight())
                .shadow(
                    elevation = 6.dp,
                    shape = BarShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                ),
            shape = BarShape,
            color = if (light) colors.surfaceContainerLowest else colors.surfaceContainerHigh,
            // Shadows do not show on dark pages; the edge is what separates the bar there.
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = if (light) 0.45f else 1f)),
        ) {
            Row(
                modifier = Modifier
                    .padding(BarInset)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    if (index == items.size / 2) {
                        Box(Modifier.width(CaptureSlot), contentAlignment = Alignment.Center) {
                            CaptureButton(
                                onClick = onCapture,
                                container = colors.primary,
                                content = colors.onPrimary,
                            )
                        }
                    }
                    val selected = index == selectedIndex
                    FloatingTab(
                        item = item,
                        selected = selected,
                        onClick = { if (!selected) onNavigate(item.route) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingTab(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(TabFadeDuration),
        label = "tab_tint",
    )
    val emphasis = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(TabFadeDuration),
        label = "tab_emphasis",
    )
    val highlight = colors.primaryContainer
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .testTag(ScanlyTestTags.navTag(item.route))
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .drawBehind {
                    val progress = emphasis.value
                    if (progress > 0f) {
                        val width = lerp(size.height, size.width, progress)
                        drawRoundRect(
                            color = highlight,
                            topLeft = Offset((size.width - width) / 2, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(size.height / 2),
                            alpha = progress,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(3.dp))
        val label = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = LabelLineHeight)
        // The weight stays the same when selected, so labels never shift or resize.
        BasicText(
            text = item.label,
            style = label.copy(textAlign = TextAlign.Center),
            color = { tint },
            maxLines = navLabelMaxLines(item.label),
            autoSize = NavLabelAutoSize(label.fontSize),
        )
    }
}

@Composable
private fun CaptureButton(onClick: () -> Unit, container: Color, content: Color) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(50.dp)
            .testTag(ScanlyTestTags.NAV_SCAN)
            .semantics { contentDescription = appString(R.string.document_detail_scan_or_import) },
        shape = RoundedCornerShape(17.dp),
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(ScanlyIcons.Scan, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

internal data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val BarShape = RoundedCornerShape(26.dp)
private val LabelLineHeight = 15.sp
private val BarInset = 6.dp
private val BarBottomGap = 12.dp
private val CaptureSlot = 64.dp

/** How far above the bar the page starts to fade. */
private val FadeRise = 20.dp
