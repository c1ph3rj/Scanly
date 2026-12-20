package `in`.c1ph3rj.scanly.feature.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.feature.components.ScanlyDetailScaffold
import `in`.c1ph3rj.scanly.feature.components.SearchPillField
import `in`.c1ph3rj.scanly.feature.components.accentFilterChipColors
import `in`.c1ph3rj.scanly.feature.pip.LocalPipPreferences
import `in`.c1ph3rj.scanly.feature.pip.PipLines
import `in`.c1ph3rj.scanly.feature.pip.PipMood
import `in`.c1ph3rj.scanly.feature.pip.PipSays
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.ToolArtStage
import `in`.c1ph3rj.scanly.feature.tools.ToolIconWell
import `in`.c1ph3rj.scanly.feature.tools.ToolTextAction
import `in`.c1ph3rj.scanly.feature.tools.ToolsEvent
import `in`.c1ph3rj.scanly.feature.tools.ToolsViewModel
import `in`.c1ph3rj.scanly.feature.tools.pdfTools
import `in`.c1ph3rj.scanly.feature.tools.utilityTools
import `in`.c1ph3rj.scanly.ui.ScanlyIcons

/**
 * Help & FAQ. [toolId] is a [ToolActionId] name: its section opens expanded at the top of the list.
 * The section's "Open" button starts the same action as the tool's tile, with a suggested name.
 */
@Composable
fun HelpRoute(
    toolId: String?,
    onNavigateUp: () -> Unit,
    onOpenToolRoute: (String) -> Unit,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onOpenScanSession: (documentId: String) -> Unit,
    onOpenFeedback: () -> Unit,
    viewModel: ToolsViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ToolsEvent.OpenScanSession -> onOpenScanSession(event.documentId)
                is ToolsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is ToolsEvent.OpenDocument -> Unit // Only the Tools tab's own import emits this.
            }
        }
    }
    HelpScreen(
        focusedTopicId = HelpCatalog.topicForToolId(toolId)?.id,
        snackbarHostState = snackbarHostState,
        onNavigateUp = onNavigateUp,
        onOpenTool = { tool ->
            when (tool) {
                ToolActionId.Scan -> onScan()
                ToolActionId.ScanIdCard -> viewModel.startSuggestedScan(ScanMode.ID_CARD)
                ToolActionId.ScanBook -> viewModel.startSuggestedScan(ScanMode.BOOK)
                ToolActionId.Import -> onImport()
                else -> (pdfTools + utilityTools).firstOrNull { it.id == tool }?.route?.let(onOpenToolRoute)
            }
        },
        onOpenFeedback = onOpenFeedback,
    )
}

@Composable
fun HelpScreen(
    focusedTopicId: String?,
    onNavigateUp: () -> Unit,
    onOpenTool: (ToolActionId) -> Unit,
    onOpenFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    val topics = rememberHelpTopics()
    var expandedIds by rememberSaveable { mutableStateOf(listOfNotNull(focusedTopicId)) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<HelpGroup?>(null) }
    val isSearching = query.isNotBlank()
    // One function for every section, so opening one leaves the others untouched.
    val toggle = remember {
        { id: String -> expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id }
    }
    val sections = remember(topics, query, selectedGroup) {
        searchHelp(topics, query, selectedGroup).groupBy { it.group }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = remember { initialHelpItemIndex(HelpCatalog.topics, focusedTopicId) },
    )
    // New results start at the top. Requested along with the change: the list would otherwise hold on
    // to the topic that was first before, wherever that ends up.
    fun showResultsFromTop() = listState.requestScrollToItem(0)

    ScanlyDetailScaffold(
        title = stringResource(R.string.settings_detail_screens_help_faq),
        onNavigateUp = onNavigateUp,
        modifier = modifier.testTag("help_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SearchPillField(
                query = query,
                onQueryChange = {
                    query = it
                    showResultsFromTop()
                },
                placeholder = stringResource(R.string.settings_detail_screens_search_help),
                modifier = Modifier.padding(
                    start = windowSizeInfo.horizontalPadding,
                    end = windowSizeInfo.horizontalPadding,
                    top = 8.dp,
                ),
            )
            HelpGroupChips(
                selectedGroup = selectedGroup,
                onSelectGroup = {
                    selectedGroup = it
                    showResultsFromTop()
                },
                horizontalPadding = windowSizeInfo.horizontalPadding,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(
                    start = windowSizeInfo.horizontalPadding,
                    end = windowSizeInfo.horizontalPadding,
                    bottom = 28.dp,
                ),
            ) {
                if (sections.isEmpty()) {
                    item(key = "help_empty") { HelpEmptyState(query = query.trim()) }
                }
                for ((group, groupTopics) in sections) {
                    item(key = "help_group_${group.name}", contentType = "heading") { HelpGroupHeading(groupTopics.first().groupTitle) }
                    itemsIndexed(
                        items = groupTopics,
                        key = { _, topic -> topic.id },
                        contentType = { _, _ -> "topic" },
                    ) { index, topic ->
                        val isLast = index == groupTopics.lastIndex
                        val expanded = isSearching || topic.id in expandedIds
                        HelpTopicSection(
                            topic = topic,
                            expanded = expanded,
                            focused = topic.id == focusedTopicId && expanded,
                            // Search results stay open, so there is nothing to toggle.
                            onToggle = if (isSearching) null else toggle,
                            onOpenTool = onOpenTool,
                            shape = helpSectionShape(isFirst = index == 0, isLast = isLast),
                            showDivider = !isLast,
                        )
                    }
                }
                item(key = "help_feedback") { HelpFeedbackFooter(onOpenFeedback) }
            }
        }
    }
}

/** The catalog in the app's current language; re-read when the language or configuration changes. */
@Composable
private fun rememberHelpTopics(): List<ResolvedHelpTopic> {
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    return remember(resources, configuration) {
        HelpCatalog.topics.map { topic ->
            ResolvedHelpTopic(
                id = topic.id,
                group = topic.group,
                groupTitle = resources.getString(topic.group.titleRes),
                title = resources.getString(topic.titleRes),
                caption = topic.captionRes?.let(resources::getString),
                tool = topic.tool,
                questions = topic.questions.map { item ->
                    ResolvedHelpQuestion(
                        id = item.id,
                        question = resources.getString(item.questionRes),
                        answer = resources.getString(item.answerRes),
                    )
                },
            )
        }
    }
}

/**
 * Position of a topic in the unfiltered list, where every group adds a heading above its topics.
 * The first topic of a group starts at the heading, so the heading is visible too.
 */
internal fun initialHelpItemIndex(topics: List<HelpTopic>, focusedTopicId: String?): Int {
    var index = 0
    for (groupTopics in topics.groupBy { it.group }.values) {
        val position = groupTopics.indexOfFirst { it.id == focusedTopicId }
        if (position == 0) return index
        if (position > 0) return index + 1 + position
        index += 1 + groupTopics.size
    }
    return 0
}

@Composable
private fun HelpGroupHeading(title: String) {
    // Same heading style as the Settings groups (SettingsGroup).
    Text(
        text = title.uppercase(LocalConfiguration.current.locales[0]),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .padding(start = 4.dp, top = 16.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

private const val ExpandMillis = 260
private const val CollapseMillis = 200

@Composable
private fun HelpTopicSection(
    topic: ResolvedHelpTopic,
    expanded: Boolean,
    focused: Boolean,
    onToggle: ((topicId: String) -> Unit)?,
    onOpenTool: (ToolActionId) -> Unit,
    shape: Shape,
    showDivider: Boolean,
) {
    val base = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("help_topic_${topic.id}"),
        color = if (focused) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f).compositeOver(base)
        } else {
            base
        },
        shape = shape,
    ) {
        Column {
            HelpTopicHeader(
                topic = topic,
                expanded = expanded,
                focused = focused,
                onToggle = onToggle?.let { toggle -> { toggle(topic.id) } },
            )
            AnimatedVisibility(
                visible = expanded,
                // The text fades in once there is room for it, and is gone before the row closes over it.
                enter = expandVertically(tween(ExpandMillis, easing = FastOutSlowInEasing), Alignment.Top) +
                    fadeIn(tween(ExpandMillis / 2, delayMillis = ExpandMillis / 4)),
                exit = shrinkVertically(tween(CollapseMillis, easing = FastOutSlowInEasing), Alignment.Top) +
                    fadeOut(tween(CollapseMillis / 2)),
            ) {
                HelpTopicAnswers(topic = topic, onOpenTool = onOpenTool)
            }
            if (showDivider) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun HelpTopicHeader(
    topic: ResolvedHelpTopic,
    expanded: Boolean,
    focused: Boolean,
    onToggle: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onToggle != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onToggle)
                        .semantics {
                            if (expanded) {
                                collapse { onToggle(); true }
                            } else {
                                expand { onToggle(); true }
                            }
                        }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (topic.tool != null) {
            ToolArtStage(
                id = topic.tool,
                modifier = Modifier.size(width = 54.dp, height = 40.dp),
                artHeightFraction = 0.92f,
            )
        } else {
            Box(modifier = Modifier.width(54.dp), contentAlignment = Alignment.Center) {
                ToolIconWell(icon = helpTopicIcon(topic.id), size = 40.dp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = topic.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
            )
            if (topic.caption != null) {
                Text(
                    text = topic.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onToggle != null) {
            val rotation = animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = tween(if (expanded) ExpandMillis else CollapseMillis, easing = FastOutSlowInEasing),
                label = "help_chevron",
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                // Read while drawing: turning the arrow redraws one layer and recomposes nothing.
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation.value },
            )
        }
    }
}

@Composable
private fun HelpTopicAnswers(
    topic: ResolvedHelpTopic,
    onOpenTool: (ToolActionId) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = if (topic.tool != null) 4.dp else 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            topic.questions.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.question,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = item.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (topic.tool != null) {
            // "Scan ID card" is already an action; "Merge" reads better as "Open Merge".
            val label = when (topic.tool) {
                ToolActionId.Scan, ToolActionId.ScanIdCard, ToolActionId.ScanBook -> topic.title
                else -> stringResource(R.string.help_open_tool, topic.title)
            }
            ToolTextAction(
                label = label,
                onClick = { onOpenTool(topic.tool) },
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
    }
}

/** Icons of the sections that aren't a tool; tools show their own illustration. */
private fun helpTopicIcon(topicId: String): ImageVector = when (topicId) {
    "pages" -> Icons.Outlined.Edit
    "search" -> Icons.Outlined.Search
    "organise" -> Icons.Outlined.Folder
    "text" -> ScanlyIcons.RecognizeText
    "trash" -> ScanlyIcons.RecentlyDeleted
    "export" -> ScanlyIcons.Export
    "tools_home" -> ScanlyIcons.Tools
    "widgets" -> ScanlyIcons.Widgets
    "privacy" -> ScanlyIcons.Privacy
    "tablets" -> Icons.Outlined.TabletAndroid
    else -> ScanlyIcons.Help
}

@Composable
private fun HelpGroupChips(
    selectedGroup: HelpGroup?,
    onSelectGroup: (HelpGroup?) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedGroup == null,
            onClick = { onSelectGroup(null) },
            label = { Text(stringResource(R.string.settings_detail_screens_all)) },
            colors = accentFilterChipColors(),
        )
        HelpGroup.entries.forEach { group ->
            FilterChip(
                selected = selectedGroup == group,
                onClick = { onSelectGroup(group) },
                label = { Text(stringResource(group.titleRes)) },
                colors = accentFilterChipColors(),
            )
        }
    }
}

@Composable
private fun HelpEmptyState(query: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (LocalPipPreferences.current.enabled) {
            PipSays(
                line = PipLines.FAQ_EMPTY,
                mood = PipMood.DIZZY,
                size = 64.dp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Text(
            text = stringResource(R.string.settings_detail_screens_no_answers_for, query),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_detail_screens_try_a_different_word_or),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Under the last section and under an empty search: the way out when no answer fits. */
@Composable
private fun HelpFeedbackFooter(onOpenFeedback: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.help_feedback_prompt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onOpenFeedback) { Text(stringResource(R.string.feedback_title)) }
    }
}

@Composable
private fun helpSectionShape(isFirst: Boolean, isLast: Boolean): Shape {
    val corner = MaterialTheme.shapes.extraLarge
    return when {
        isFirst && isLast -> corner
        isFirst -> corner.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))
        isLast -> corner.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp))
        else -> RectangleShape
    }
}
