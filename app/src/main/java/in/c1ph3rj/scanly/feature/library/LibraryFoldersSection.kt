package `in`.c1ph3rj.scanly.feature.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.domain.model.DocumentGroup
import `in`.c1ph3rj.scanly.feature.components.LibraryFolderTile
import `in`.c1ph3rj.scanly.feature.components.LibraryNewFolderTile
import `in`.c1ph3rj.scanly.feature.components.LibraryViewAllFoldersTile

/** Material's emphasized decelerate curve: quick to start, gentle to land. */
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

internal const val LibraryFoldersMotionMillis = 380

private val FolderBoundsTransform = BoundsTransform { _, _ ->
    tween(LibraryFoldersMotionMillis, easing = EmphasizedDecelerate)
}

/**
 * The Library's folders, as a shelf or, after "See all", as a grid in the same place.
 *
 * One block that animates between the two, so nothing else in the list is rebuilt: each folder
 * tile moves (and scales) from its spot on the shelf to its spot in the grid and back, the header
 * cross-fades, and the block grows or shrinks to its new height while the documents below move
 * with it.
 *
 * @param header the section header for each state; it fades between the two.
 * @param previewGroups the folders the shelf shows, newest first.
 * @param groups every folder, in the chosen sort order, for the grid.
 */
@Composable
internal fun LibraryFoldersSection(
    expanded: Boolean,
    groups: List<DocumentGroup>,
    previewGroups: List<DocumentGroup>,
    folderColumns: Int,
    shelfTileWidth: Dp,
    rowInset: Dp,
    onNewFolder: () -> Unit,
    onViewAll: () -> Unit,
    onOpenGroup: (DocumentGroup) -> Unit,
    onRenameGroup: (DocumentGroup) -> Unit,
    onDeleteGroup: (DocumentGroup) -> Unit,
    header: @Composable (expanded: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The "New folder" tile leads both the shelf and the grid.
    val gridRows = remember(groups, folderColumns) {
        (listOf<DocumentGroup?>(null) + groups).chunked(folderColumns)
    }
    SharedTransitionLayout(modifier = modifier) {
        val shared = this
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(120)))
                    .using(
                        SizeTransform(clip = true) { _, _ ->
                            tween(LibraryFoldersMotionMillis, easing = EmphasizedDecelerate)
                        },
                    )
            },
            label = "libraryFolders",
        ) { isExpanded ->
            val visibility = this
            Column {
                header(isExpanded)
                if (isExpanded) {
                    Column(modifier = Modifier.padding(horizontal = rowInset)) {
                        gridRows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            ) {
                                rowItems.forEach { group ->
                                    FolderSlot(
                                        group = group,
                                        shared = shared,
                                        visibility = visibility,
                                        onNewFolder = onNewFolder,
                                        onOpenGroup = onOpenGroup,
                                        onRenameGroup = onRenameGroup,
                                        onDeleteGroup = onDeleteGroup,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(folderColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                        contentPadding = PaddingValues(horizontal = rowInset),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        item(key = "new_folder") {
                            FolderSlot(
                                group = null,
                                shared = shared,
                                visibility = visibility,
                                onNewFolder = onNewFolder,
                                onOpenGroup = onOpenGroup,
                                onRenameGroup = onRenameGroup,
                                onDeleteGroup = onDeleteGroup,
                                modifier = Modifier.width(shelfTileWidth),
                            )
                        }
                        items(previewGroups, key = { it.id }) { group ->
                            FolderSlot(
                                group = group,
                                shared = shared,
                                visibility = visibility,
                                onNewFolder = onNewFolder,
                                onOpenGroup = onOpenGroup,
                                onRenameGroup = onRenameGroup,
                                onDeleteGroup = onDeleteGroup,
                                modifier = Modifier.width(shelfTileWidth),
                            )
                        }
                        if (groups.size > previewGroups.size) {
                            item(key = "view_all_folders") {
                                LibraryViewAllFoldersTile(
                                    onClick = onViewAll,
                                    modifier = Modifier.width(shelfTileWidth),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One folder (or, for null, the "New folder" tile), tied to its twin in the other layout. */
@Composable
private fun FolderSlot(
    group: DocumentGroup?,
    shared: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onNewFolder: () -> Unit,
    onOpenGroup: (DocumentGroup) -> Unit,
    onRenameGroup: (DocumentGroup) -> Unit,
    onDeleteGroup: (DocumentGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    // sharedBounds, not sharedElement: sharedElement re-measures its content at the in-between
    // size on every frame, which laid out each title and folder picture again about 25 times per
    // switch. Scaling measures the tile once. Both copies look the same, so neither fades.
    val sharedModifier = with(shared) {
        modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "library_folder_${group?.id ?: "new"}"),
            animatedVisibilityScope = visibility,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = FolderBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth),
        )
    }
    if (group == null) {
        LibraryNewFolderTile(onClick = onNewFolder, modifier = sharedModifier)
    } else {
        LibraryFolderTile(
            group = group,
            onOpen = { onOpenGroup(group) },
            onRename = { onRenameGroup(group) },
            onDelete = { onDeleteGroup(group) },
            modifier = sharedModifier,
        )
    }
}
