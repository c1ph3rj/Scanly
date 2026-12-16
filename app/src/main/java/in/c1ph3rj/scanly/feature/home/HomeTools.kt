package `in`.c1ph3rj.scanly.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.domain.tools.FavoriteToolsPolicy
import `in`.c1ph3rj.scanly.feature.components.LibrarySectionTitle
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.ToolArtStage
import `in`.c1ph3rj.scanly.feature.tools.ToolItem
import `in`.c1ph3rj.scanly.feature.tools.ToolTokens
import `in`.c1ph3rj.scanly.feature.tools.catalogItem
import `in`.c1ph3rj.scanly.feature.tools.favoriteToolActions

/** How the three tools are arranged for the width and text size at hand. */
internal enum class HomeToolsLayout {
    /** Picture over title, three across: phones and the start pane. */
    Columns,

    /** Picture beside title and caption, three across: tablets and phone landscape. */
    WideColumns,

    /** One full-width row per tool, when large text would no longer fit in thirds. */
    Rows,
}

internal fun homeToolsLayout(width: Dp, fontScale: Float): HomeToolsLayout {
    val scale = fontScale.coerceAtLeast(1f)
    val cell = (width - HomeToolGap * (FavoriteToolsPolicy.SLOT_COUNT - 1)) / FavoriteToolsPolicy.SLOT_COUNT
    return when {
        cell >= 176.dp * scale -> HomeToolsLayout.WideColumns
        cell >= 84.dp * scale -> HomeToolsLayout.Columns
        else -> HomeToolsLayout.Rows
    }
}

/**
 * "Tools" on Home: the user's three favourite tools and the way to all of them. Kept low so that
 * recent documents stay in view. Holding a tool opens its help.
 *
 * @param tools null while the favourites are read; the tiles are drawn empty to hold their space.
 */
@Composable
internal fun HomeToolsSection(
    tools: List<ToolActionId>?,
    onOpenTool: (ToolItem) -> Unit,
    onOpenToolHelp: (ToolActionId) -> Unit,
    onViewAllTools: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val layout = homeToolsLayout(maxWidth, fontScale)
        val actionMaxWidth = maxWidth * 0.62f
        val ids = tools ?: favoriteToolActions(emptyList())
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LibrarySectionTitle(
                    title = stringResource(R.string.settings_hub_sub_screens_tools),
                    count = null,
                    modifier = Modifier.weight(1f),
                )
                // The offset lines the chevron up with the content edge, as in the other sections.
                TextButton(
                    onClick = onViewAllTools,
                    modifier = Modifier
                        .offset(x = 8.dp)
                        .widthIn(max = actionMaxWidth)
                        .heightIn(min = 48.dp)
                        .testTag("home_view_all_tools"),
                    contentPadding = PaddingValues(start = 14.dp, end = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_tools_view_all),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.size(2.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (layout == HomeToolsLayout.Rows) {
                Column(verticalArrangement = Arrangement.spacedBy(HomeToolGap)) {
                    ids.forEach { id ->
                        HomeToolTile(id, layout, tools != null, onOpenTool, onOpenToolHelp, Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(HomeToolGap),
                ) {
                    ids.forEach { id ->
                        HomeToolTile(
                            id = id,
                            layout = layout,
                            loaded = tools != null,
                            onOpenTool = onOpenTool,
                            onOpenToolHelp = onOpenToolHelp,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeToolTile(
    id: ToolActionId,
    layout: HomeToolsLayout,
    loaded: Boolean,
    onOpenTool: (ToolItem) -> Unit,
    onOpenToolHelp: (ToolActionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tool = id.catalogItem()
    val shape = RoundedCornerShape(ToolTokens.CardRadius)
    val haptics = LocalHapticFeedback.current
    val interaction = if (loaded) {
        Modifier
            .combinedClickable(
                role = Role.Button,
                // Performed below, so it doesn't depend on the library's default.
                hapticFeedbackEnabled = false,
                onLongClickLabel = stringResource(R.string.help_hold_action),
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenToolHelp(id)
                },
                onClick = { onOpenTool(tool) },
            )
            .testTag("home_tool_${id.name}")
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Surface(
        modifier = modifier.heightIn(min = 56.dp).clip(shape).then(interaction),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        // Tiles in a row share one height; the content sits in the middle of it.
        Box(
            modifier = Modifier.alpha(if (loaded) 1f else 0f),
            contentAlignment = Alignment.Center,
        ) {
            HomeToolContent(tool, layout)
        }
    }
}

@Composable
private fun HomeToolContent(tool: ToolItem, layout: HomeToolsLayout) {
    if (layout == HomeToolsLayout.Columns) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolArtStage(
                id = tool.id,
                modifier = Modifier.size(width = 56.dp, height = 40.dp),
                artHeightFraction = 0.9f,
            )
            HomeToolTitle(tool.title, TextAlign.Center)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolArtStage(
                id = tool.id,
                modifier = Modifier.size(width = 56.dp, height = 42.dp),
                artHeightFraction = 0.9f,
            )
            Column(modifier = Modifier.weight(1f)) {
                HomeToolTitle(tool.title, TextAlign.Start)
                if (layout == HomeToolsLayout.WideColumns) {
                    Text(
                        text = tool.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeToolTitle(title: String, textAlign: TextAlign) {
    Text(
        text = title,
        // Long translated names break at a hyphen instead of in the middle of a word. Indic scripts
        // show no hyphen at such a break, so there words stay whole.
        style = MaterialTheme.typography.labelLarge.copy(
            hyphens = if (title.any { it in '\u0900'..'\u0DFF' }) Hyphens.None else Hyphens.Auto,
            lineBreak = LineBreak.Paragraph,
        ),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
    )
}

private val HomeToolGap = 8.dp
