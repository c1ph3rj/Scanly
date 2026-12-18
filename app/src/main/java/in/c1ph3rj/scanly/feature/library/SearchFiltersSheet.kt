package `in`.c1ph3rj.scanly.feature.library

import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.domain.model.DateFilter
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.domain.model.DocumentKind
import `in`.c1ph3rj.scanly.domain.model.DocumentTag
import `in`.c1ph3rj.scanly.domain.model.FolderFilter
import `in`.c1ph3rj.scanly.domain.model.SearchFilters
import `in`.c1ph3rj.scanly.domain.model.SearchSort
import `in`.c1ph3rj.scanly.domain.model.TagMatch
import `in`.c1ph3rj.scanly.feature.components.ScanlyModalBottomSheet
import `in`.c1ph3rj.scanly.ui.ScanlyIcons
import `in`.c1ph3rj.scanly.feature.components.accentInputChipColors
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class FilterPage(val title: Int) {
    OVERVIEW(R.string.filter_picker_filters),
    DATE(R.string.search_filters_date_modified),
    FOLDER(R.string.home_folder),
    TAGS(R.string.tags_search_filter_section),
    TYPE(R.string.search_filters_type),
    SORT(R.string.search_filters_sort_by),
}

/** Selections update the search immediately. Keep the summary and action within reach on long lists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFiltersSheet(
    filters: SearchFilters,
    availableKinds: List<DocumentKind>,
    kindCounts: Map<DocumentKind, Int>,
    folders: List<DocumentGroup>,
    resultCount: Int,
    showsResults: Boolean,
    hasQuery: Boolean,
    searching: Boolean,
    onFiltersChange: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
    tags: List<DocumentTag>,
) {
    var page by rememberSaveable { mutableStateOf(FilterPage.OVERVIEW) }
    var pickingRange by rememberSaveable { mutableStateOf(false) }
    val overview = page == FilterPage.OVERVIEW
    val effectiveSort = if (!hasQuery && filters.sort == SearchSort.BEST_MATCH) SearchSort.NEWEST else filters.sort
    fun choose(value: SearchFilters) {
        onFiltersChange(value)
        page = FilterPage.OVERVIEW
    }
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        BackHandler(enabled = !overview && !pickingRange) { page = FilterPage.OVERVIEW }
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (overview) 22.dp else 6.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!overview) {
                    IconButton(onClick = { page = FilterPage.OVERVIEW }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.zoomable_image_back))
                    }
                }
                Text(
                    stringResource(page.title),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (overview) {
                    TextButton(enabled = filters.activeCount > 0, onClick = { onFiltersChange(SearchFilters()) }) {
                        Text(stringResource(R.string.page_crop_reset))
                    }
                } else if (page == FilterPage.TAGS && filters.filtersTags) {
                    TextButton(onClick = { onFiltersChange(filters.withTags(emptySet())) }) {
                        Text(stringResource(R.string.document_split_clear))
                    }
                }
            }
            key(page) {
                var search by rememberSaveable { mutableStateOf("") }
                val searchable = (page == FilterPage.TAGS && tags.size > 6) ||
                    (page == FilterPage.FOLDER && folders.size > 6)
                if (searchable) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        placeholder = { Text(stringResource(R.string.filter_find)) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                val term = if (searchable) search.trim() else ""
                val state = rememberLazyListState()
                LaunchedEffect(term) { state.scrollToItem(0) }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = searchable),
                    state = state,
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    when (page) {
                        FilterPage.OVERVIEW -> {
                            item {
                                FilterSummary(
                                    FilterPage.DATE, Icons.Outlined.CalendarToday,
                                    if (filters.date == DateFilter.CUSTOM) customRangeLabel(filters) ?: filters.date.label else filters.date.label,
                                    filters.date != DateFilter.ANY,
                                ) { page = FilterPage.DATE }
                                val folder = filters.folder
                                val folderName = when (folder) {
                                    FolderFilter.Any -> stringResource(R.string.search_filters_any_folder)
                                    FolderFilter.None -> stringResource(R.string.search_filters_not_in_a_folder)
                                    is FolderFilter.In -> folders.firstOrNull { it.id == folder.groupId }?.title.orEmpty()
                                }
                                if (folders.isNotEmpty()) {
                                    FilterSummary(FilterPage.FOLDER, Icons.Outlined.Folder, folderName, folder != FolderFilter.Any) {
                                        page = FilterPage.FOLDER
                                    }
                                }
                                val tagNames = tags.filter { it.id in filters.tagIds }.joinToString(", ") { it.name }
                                val tagsLabel = when {
                                    filters.tagMatch == TagMatch.UNTAGGED -> stringResource(R.string.filter_untagged)
                                    tags.isEmpty() -> stringResource(R.string.tags_manage_empty_title)
                                    filters.tagIds.isEmpty() -> stringResource(R.string.filter_all_documents)
                                    filters.tagIds.size == 1 -> tagNames
                                    else -> tagModeLabel(filters.tagMatch) + " · " + tagNames
                                }
                                FilterSummary(FilterPage.TAGS, ScanlyIcons.Tag, tagsLabel, filters.filtersTags) {
                                    page = FilterPage.TAGS
                                }
                                if (availableKinds.isNotEmpty()) {
                                    FilterSummary(
                                        FilterPage.TYPE, Icons.Outlined.Description,
                                        filters.kind?.label ?: stringResource(R.string.search_filters_any_type),
                                        filters.kind != null,
                                    ) { page = FilterPage.TYPE }
                                }
                                HorizontalDivider(Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
                                FilterSummary(FilterPage.SORT, Icons.AutoMirrored.Filled.Sort, effectiveSort.label, filters.sort != SearchSort.BEST_MATCH) {
                                    page = FilterPage.SORT
                                }
                            }
                        }
                        FilterPage.DATE -> items(DateFilter.entries) { option ->
                            val label = if (option == DateFilter.CUSTOM) customRangeLabel(filters) ?: option.label else option.label
                            FilterChoice(label, filters.date == option) {
                                if (option == DateFilter.CUSTOM) pickingRange = true else choose(filters.copy(date = option))
                            }
                        }
                        FilterPage.FOLDER -> {
                            if (term.isEmpty()) {
                                item {
                                    FilterChoice(stringResource(R.string.search_filters_any_folder), filters.folder == FolderFilter.Any) {
                                        choose(filters.copy(folder = FolderFilter.Any))
                                    }
                                    FilterChoice(stringResource(R.string.search_filters_not_in_a_folder), filters.folder == FolderFilter.None) {
                                        choose(filters.copy(folder = FolderFilter.None))
                                    }
                                }
                            }
                            val matches = folders.filter { it.title.contains(term, ignoreCase = true) }
                            if (matches.isEmpty() && term.isNotEmpty()) item { NoChoices() }
                            items(matches, key = { it.id }) { folder ->
                                val target = FolderFilter.In(folder.id)
                                FilterChoice(folder.title, filters.folder == target, count = folder.documentCount) {
                                    choose(filters.copy(folder = target))
                                }
                            }
                        }
                        FilterPage.TAGS -> {
                            if (tags.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(R.string.filter_tags_empty, stringResource(R.string.tags_document_edit)),
                                        Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                if (filters.tagIds.size > 1) {
                                    item {
                                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                                            listOf(TagMatch.ALL, TagMatch.ANY).forEachIndexed { index, mode ->
                                                SegmentedButton(
                                                    selected = filters.tagMatch == mode,
                                                    onClick = { onFiltersChange(filters.copy(tagMatch = mode)) },
                                                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                                                ) { Text(tagModeLabel(mode)) }
                                            }
                                        }
                                    }
                                }
                                if (term.isEmpty()) {
                                    item {
                                        FilterChoice(stringResource(R.string.filter_untagged), filters.tagMatch == TagMatch.UNTAGGED, multiple = true) {
                                            onFiltersChange(if (filters.tagMatch == TagMatch.UNTAGGED) filters.withTags(emptySet())
                                                else filters.copy(tagIds = emptySet(), tagMatch = TagMatch.UNTAGGED))
                                        }
                                        HorizontalDivider(Modifier.padding(horizontal = 22.dp))
                                    }
                                }
                                val matches = tags.filter { it.name.contains(term, ignoreCase = true) }
                                if (matches.isEmpty()) item { NoChoices() }
                                items(matches, key = { it.id }) { tag ->
                                    val checked = tag.id in filters.tagIds
                                    FilterChoice(tag.name, checked, multiple = true, count = tag.documentCount) {
                                        onFiltersChange(filters.withTags(if (checked) filters.tagIds - tag.id else filters.tagIds + tag.id))
                                    }
                                }
                            }
                        }
                        FilterPage.TYPE -> {
                            item {
                                FilterChoice(stringResource(R.string.search_filters_any_type), filters.kind == null) {
                                    choose(filters.copy(kind = null))
                                }
                            }
                            items(availableKinds) { kind ->
                                FilterChoice(kind.label, filters.kind == kind, count = kindCounts[kind]) {
                                    choose(filters.copy(kind = kind))
                                }
                            }
                        }
                        FilterPage.SORT -> items(SearchSort.entries.filter { hasQuery || it != SearchSort.BEST_MATCH }) { option ->
                            FilterChoice(option.label, effectiveSort == option) {
                                choose(filters.copy(sort = option))
                            }
                        }
                    }
                }
            }
            val noResults = showsResults && !searching && resultCount == 0
            Button(
                onClick = onDismiss,
                enabled = !noResults,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).heightIn(min = 50.dp),
            ) {
                Text(when {
                    noResults -> stringResource(R.string.library_search_no_results_found)
                    !showsResults || searching -> stringResource(R.string.camera_capture_chrome_done)
                    else -> pluralStringResource(R.plurals.search_filters_show_results, resultCount, resultCount)
                })
            }
        }
    }
    if (pickingRange) {
        CustomRangeDialog(
            filters = filters,
            onPick = { start, end ->
                pickingRange = false
                choose(filters.copy(date = DateFilter.CUSTOM, customStartUtcMillis = start, customEndUtcMillis = end))
            },
            onDismiss = { pickingRange = false },
        )
    }
}

@Composable
private fun tagModeLabel(mode: TagMatch) = stringResource(
    if (mode == TagMatch.ANY) R.string.filter_any_tags else R.string.filter_all_tags,
)

@Composable
private fun NoChoices() {
    Text(stringResource(R.string.library_search_no_results_found), Modifier.padding(22.dp))
}

@Composable
private fun FilterSummary(page: FilterPage, icon: ImageVector, value: String, active: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (active) colors.primary else colors.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(stringResource(page.title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = if (active) colors.primary else colors.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun FilterChoice(label: String, selected: Boolean, multiple: Boolean = false, count: Int? = null, onClick: () -> Unit) {
    val action = if (multiple) Modifier.toggleable(selected, role = Role.Checkbox) { onClick() }
        else Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
    Row(
        Modifier.fillMaxWidth().then(action).heightIn(min = 54.dp).padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (multiple) Checkbox(selected, onCheckedChange = null) else RadioButton(selected, onClick = null)
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (count != null) Text(count.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Removable chips for the filters in effect, shown in the filter row so they stay visible after
 * the sheet closes. Tapping one clears that filter.
 */
@Composable
fun ActiveFilterChips(
    filters: SearchFilters,
    folders: List<DocumentGroup>,
    onFiltersChange: (SearchFilters) -> Unit,
    tags: List<DocumentTag> = emptyList(),
) {
    filters.kind?.let { kind ->
        RemovableChip(kind.label) { onFiltersChange(filters.copy(kind = null)) }
    }
    if (filters.date != DateFilter.ANY) {
        val label = if (filters.date == DateFilter.CUSTOM) customRangeLabel(filters) ?: filters.date.label else filters.date.label
        RemovableChip(label) {
            onFiltersChange(filters.copy(date = DateFilter.ANY, customStartUtcMillis = null, customEndUtcMillis = null))
        }
    }
    when (val folder = filters.folder) {
        FolderFilter.Any -> Unit
        FolderFilter.None -> RemovableChip(stringResource(R.string.search_filters_not_in_a_folder)) { onFiltersChange(filters.copy(folder = FolderFilter.Any)) }
        is FolderFilter.In -> folders.firstOrNull { it.id == folder.groupId }?.let { group ->
            RemovableChip(stringResource(R.string.search_filters_in, group.title)) { onFiltersChange(filters.copy(folder = FolderFilter.Any)) }
        }
    }
    if (filters.tagMatch == TagMatch.UNTAGGED) {
        RemovableChip(stringResource(R.string.filter_untagged)) { onFiltersChange(filters.withTags(emptySet())) }
    }
    filters.tagIds.forEach { tagId ->
        tags.firstOrNull { it.id == tagId }?.let { tag ->
            RemovableChip(stringResource(R.string.tags_search_filter_chip, tag.name)) {
                onFiltersChange(filters.withTags(filters.tagIds - tagId))
            }
        }
    }
    if (filters.sort != SearchSort.BEST_MATCH) {
        RemovableChip(filters.sort.label) { onFiltersChange(filters.copy(sort = SearchSort.BEST_MATCH)) }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label, maxLines = 1) },
        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, Modifier.size(InputChipDefaults.IconSize)) },
        shape = CircleShape,
        colors = accentInputChipColors(),
        modifier = Modifier.semantics { contentDescription = appString(R.string.search_filters_remove_filter, label) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomRangeDialog(filters: SearchFilters, onPick: (start: Long, end: Long?) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = filters.customStartUtcMillis,
        initialSelectedEndDateMillis = filters.customEndUtcMillis,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedStartDateMillis?.let { onPick(it, state.selectedEndDateMillis) } },
                enabled = state.selectedStartDateMillis != null,
            ) { Text(stringResource(R.string.search_filters_apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.export_share_cancel)) } },
    ) {
        DateRangePicker(state = state, modifier = Modifier.weight(1f))
    }
}

/** "2 Nov 2026 – 9 Nov 2026" for a custom range, or null when none is chosen. */
private fun customRangeLabel(filters: SearchFilters): String? {
    val start = filters.customStartUtcMillis ?: return null
    // Built per call so a language change while the app runs is picked up.
    val dayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().format(dayFormat)
    val end = filters.customEndUtcMillis?.takeIf { it != start }
    return if (end == null) day(start) else "${day(start)} – ${day(end)}"
}
