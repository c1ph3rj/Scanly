package `in`.c1ph3rj.scanly.navigation

import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.text.TextAutoSize
import `in`.c1ph3rj.scanly.feature.library.LibraryWideScope
import `in`.c1ph3rj.scanly.core.ui.LocalLeaveGuard
import `in`.c1ph3rj.scanly.core.ui.LeaveGuard
import androidx.compose.ui.unit.Constraints
import android.net.Uri
import `in`.c1ph3rj.scanly.ui.ScanlyIcons
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.core.ui.ScanlyTestTags
import `in`.c1ph3rj.scanly.feature.components.ScanlyModalBottomSheet
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.domain.model.PdfToolSource
import `in`.c1ph3rj.scanly.feature.camera.ScanSessionDestination
import `in`.c1ph3rj.scanly.feature.camera.ScanSessionRoute
import `in`.c1ph3rj.scanly.feature.document.DocumentDestination
import `in`.c1ph3rj.scanly.feature.document.DocumentDetailRoute
import `in`.c1ph3rj.scanly.feature.editor.PageCropDestination
import `in`.c1ph3rj.scanly.feature.editor.PageCropRoute
import `in`.c1ph3rj.scanly.feature.editor.PageEditorDestination
import `in`.c1ph3rj.scanly.feature.editor.PageEditorRoute
import `in`.c1ph3rj.scanly.feature.home.HomeRoute
import `in`.c1ph3rj.scanly.feature.library.GroupDetailRoute
import `in`.c1ph3rj.scanly.feature.library.LibraryRoute
import `in`.c1ph3rj.scanly.feature.library.LibrarySearchRoute
import `in`.c1ph3rj.scanly.feature.text.PageTextDestination
import `in`.c1ph3rj.scanly.feature.text.PageTextRoute
import `in`.c1ph3rj.scanly.feature.library.LibraryTab
import `in`.c1ph3rj.scanly.feature.placeholder.FeaturePlaceholderRoute
import `in`.c1ph3rj.scanly.feature.preview.PageImagePreviewDestination
import `in`.c1ph3rj.scanly.feature.preview.PageImagePreviewRoute
import `in`.c1ph3rj.scanly.feature.settings.LegalDocumentRoute
import `in`.c1ph3rj.scanly.feature.settings.LegalDocumentType
import `in`.c1ph3rj.scanly.feature.settings.ModelBenchmarkRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsFeedbackRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsAboutRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsAppearanceRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsLanguageRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsPipRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsDetectionRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsTextRecognitionRoute
import `in`.c1ph3rj.scanly.feature.help.HelpRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsLicensesRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsRoute
import `in`.c1ph3rj.scanly.feature.settings.SettingsStorageRoute
import `in`.c1ph3rj.scanly.feature.library.RecentlyDeletedRoute
import `in`.c1ph3rj.scanly.feature.library.TrashUndoSnackbarHost
import `in`.c1ph3rj.scanly.feature.settings.SettingsWidgetsRoute
import `in`.c1ph3rj.scanly.feature.tags.TagsManageRoute
import `in`.c1ph3rj.scanly.feature.naming.NamingTemplatesRoute
import `in`.c1ph3rj.scanly.feature.tools.ToolsRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfCompressRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfMergeRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfSplitRoute
import `in`.c1ph3rj.scanly.feature.document.DocumentSplitDestination
import `in`.c1ph3rj.scanly.feature.document.DocumentSplitRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfPasswordRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfReaderRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfReaderTool
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfWatermarkRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfSignRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfImportRoute
import `in`.c1ph3rj.scanly.feature.tools.pdf.PdfToImagesRoute
import `in`.c1ph3rj.scanly.feature.sign.create.SignatureCreateRoute
import `in`.c1ph3rj.scanly.feature.sign.document.DocumentSignRoute
import `in`.c1ph3rj.scanly.feature.sign.manage.SignatureManageRoute
import `in`.c1ph3rj.scanly.feature.tools.qr.QrToolMode
import `in`.c1ph3rj.scanly.feature.tools.qr.QrToolRoute
import `in`.c1ph3rj.scanly.feature.tools.text.ImageTextRoute
import `in`.c1ph3rj.scanly.feature.update.AppUpdateUiState
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource
import `in`.c1ph3rj.scanly.core.common.appString

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomNavItems get() = listOf(
    BottomNavItem(
        route = ScanlyDestination.Home.route,
        label = appString(R.string.scanly_destination_home),
        icon = Icons.Outlined.Home,
    ),
    BottomNavItem(
        route = ScanlyDestination.Library.route,
        label = appString(R.string.library_library),
        icon = Icons.AutoMirrored.Outlined.LibraryBooks,
    ),
    BottomNavItem(
        route = ScanlyDestination.Tools.route,
        label = appString(R.string.settings_hub_sub_screens_tools),
        icon = ScanlyIcons.Tools,
    ),
    BottomNavItem(
        route = ScanlyDestination.Settings.route,
        label = appString(R.string.settings_settings),
        icon = Icons.Outlined.Settings,
    ),
)

private val topLevelRoutes = setOf(
    ScanlyDestination.Home.route,
    ScanlyDestination.Library.route,
    ScanlyDestination.Tools.route,
    ScanlyDestination.Settings.route,
)

@Composable
fun ScanlyNavHost(
    navController: NavHostController,
    appUpdateUiState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier = Modifier,
    onScan: () -> Unit = {},
    onImport: () -> Unit = {},
) {
    val captureActions = remember(onScan, onImport) { ScanlyCaptureActions(onScan, onImport) }
    TrackToolOpens(navController)
    CompositionLocalProvider(LocalScanlyCaptureActions provides captureActions) {
        ScanlyNavHostLayout(navController, appUpdateUiState, onCheckForUpdates, modifier)
    }
}

/** Actions behind the center capture button; same flows as the launcher Scan / Import shortcuts. */
private class ScanlyCaptureActions(val onScan: () -> Unit, val onImport: () -> Unit)

private val LocalScanlyCaptureActions = staticCompositionLocalOf { ScanlyCaptureActions({}, {}) }

@Composable
private fun ScanlyNavHostLayout(
    navController: NavHostController,
    appUpdateUiState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomNav = currentRoute in topLevelRoutes

    // The bottom bar is drawn by each tab (TopLevelDestinationShell), so this container keeps
    // one size through every navigation and the bar animates with its tab. Only the undo
    // snackbar needs to know where the bar is.
    val snackbarModifier = if (showBottomNav && !windowSizeInfo.useNavigationRail) {
        Modifier.padding(bottom = compactNavBarHeight())
    } else {
        Modifier.navigationBarsPadding()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ScanlyNavHostContent(
            navController = navController,
            appUpdateUiState = appUpdateUiState,
            onCheckForUpdates = onCheckForUpdates,
            useTabletNavigationRail = windowSizeInfo.useNavigationRail,
            modifier = Modifier.fillMaxSize(),
        )
        TrashUndoSnackbarHost(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(snackbarModifier)
                .padding(16.dp),
        )
    }
}

/** A single long word (some languages' "Settings") shrinks to one line instead of breaking inside. */
private fun navLabelMaxLines(label: String): Int = if (' ' in label) 2 else 1

private fun navLabelAutoSize(maxFontSize: TextUnit) =
    TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = maxFontSize, stepSize = 0.5.sp)

/** Height of the bottom bar's body, without the strip the capture button rises into. */
@Composable
private fun compactNavBarHeight(): Dp {
    val labelLineHeight = MaterialTheme.typography.labelSmall.lineHeight
    return maxOf(
        CompactNavBarHeight,
        with(LocalDensity.current) { labelLineHeight.toDp() * 2 } + 36.dp,
    )
}

@Composable
private fun ScanlyNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    val navHeight = compactNavBarHeight()
    var chooserVisible by rememberSaveable { mutableStateOf(false) }
    val barColor = MaterialTheme.colorScheme.surfaceContainer
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    // The rise strip keeps the overlapping capture button inside this Box, so all of it is touchable.
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CaptureButtonRise)
                .drawBehind {
                    // Hairline top edge so the bar separates from same-tone content scrolling under it.
                    val stroke = 1.dp.toPx()
                    drawRect(color = dividerColor, size = Size(size.width, stroke))
                },
            color = barColor,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(navHeight)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                bottomNavItems.forEachIndexed { index, item ->
                    if (index == bottomNavItems.size / 2) {
                        // Same stack as CompactNavItem (30dp icon slot + 2dp gap + label), so the
                        // label lines up with its neighbours instead of being pinned to the bottom.
                        Column(
                            modifier = Modifier.weight(1f).height(navHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Spacer(Modifier.height(32.dp))
                            Text(
                                text = stringResource(R.string.home_scan),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                        }
                    }
                    val selected = currentRoute == item.route
                    CompactNavItem(
                        item = item,
                        height = navHeight,
                        selected = selected,
                        onClick = { if (!selected) onNavigate(item.route) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        CaptureButton(
            onClick = { chooserVisible = true },
            // Page-colour ring, as in the design: the button reads as sitting in a notch.
            ringColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
    if (chooserVisible) {
        CaptureChooserSheet(onDismiss = { chooserVisible = false })
    }
}

@Composable
private fun CompactNavItem(
    item: BottomNavItem,
    height: Dp,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .height(height)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .testTag(ScanlyTestTags.navTag(item.route)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Ripple and selection pill share the icon's 56 x 30 shape.
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = navLabelMaxLines(item.label),
            autoSize = navLabelAutoSize(MaterialTheme.typography.labelSmall.fontSize),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CaptureButton(
    onClick: () -> Unit,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(CaptureButtonSize)
            .testTag(ScanlyTestTags.NAV_SCAN)
            .semantics { contentDescription = appString(R.string.document_detail_scan_or_import) },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        border = BorderStroke(4.dp, ringColor),
        shadowElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(ScanlyIcons.Scan, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

/** Asks whether to capture with the camera or import photos, then hands off to that flow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CaptureChooserSheet(onDismiss: () -> Unit) {
    val actions = LocalScanlyCaptureActions.current
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = { MaterialTheme.colorScheme.surfaceContainerLow },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.scanly_nav_host_add_a_document),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
            CaptureChoiceRow(
                icon = ScanlyIcons.Scan,
                title = stringResource(R.string.scanly_nav_host_scan_with_camera),
                subtitle = stringResource(R.string.scanly_nav_host_capture_pages_now),
                onClick = {
                    onDismiss()
                    actions.onScan()
                },
            )
            CaptureChoiceRow(
                icon = Icons.Outlined.AddPhotoAlternate,
                title = stringResource(R.string.scanly_nav_host_import_from_gallery),
                subtitle = stringResource(R.string.scanly_nav_host_up_to_images, ImageImportSupport.MAX_IMAGES_PER_IMPORT),
                onClick = {
                    onDismiss()
                    actions.onImport()
                },
            )
        }
    }
}

@Composable
private fun CaptureChoiceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val CompactNavBarHeight = 64.dp
private val CaptureButtonSize = 52.dp
private val CaptureButtonRise = 16.dp

@Composable
private fun ScanlyNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    isDetailScreen: Boolean = false,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    // Short windows (phone landscape, small split screen) drop the Scan label and tighten spacing so
    // every destination stays reachable; the column scrolls if even that does not fit.
    val compact = windowSizeInfo.isHeightConstrained
    val railColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    // The app root pads the start cutout and the bottom navigation/task bar, so the rail cannot
    // lay out there. Paint its surface out into those strips instead of leaving page-colour gaps.
    val safeDrawing = WindowInsets.safeDrawing
    var chooserVisible by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(RailWidth)
            .fillMaxHeight()
            .drawBehind {
                val rtl = layoutDirection == LayoutDirection.Rtl
                val startBleed = if (rtl) {
                    safeDrawing.getRight(this, layoutDirection)
                } else {
                    safeDrawing.getLeft(this, layoutDirection)
                }.toFloat()
                val bottomBleed = safeDrawing.getBottom(this).toFloat()
                val stroke = 1.dp.toPx()
                drawRect(
                    color = railColor,
                    topLeft = Offset(if (rtl) 0f else -startBleed, 0f),
                    size = Size(size.width + startBleed, size.height + bottomBleed),
                )
                drawRect(
                    color = dividerColor,
                    topLeft = Offset(if (rtl) 0f else size.width - stroke, 0f),
                    size = Size(stroke, size.height + bottomBleed),
                )
            }
            .selectableGroup()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(vertical = if (compact) 8.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = { chooserVisible = true },
            modifier = Modifier
                .size(if (compact) 48.dp else 56.dp)
                .testTag(ScanlyTestTags.NAV_SCAN)
                .semantics { contentDescription = appString(R.string.document_detail_scan_or_import) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(ScanlyIcons.Scan, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        if (!compact) {
            Text(
                text = stringResource(R.string.home_scan),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clearAndSetSemantics {},
            )
        }
        Spacer(modifier = Modifier.height(if (compact) 12.dp else 24.dp))
        bottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            RailNavItem(
                item = item,
                selected = selected,
                compact = compact,
                // From a detail screen the highlighted tab still leads back to that tab.
                onClick = { if (!selected || isDetailScreen) onNavigate(item.route) },
            )
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 8.dp))
        }
    }
    if (chooserVisible) {
        CaptureChooserSheet(onDismiss = { chooserVisible = false })
    }
}

/** Rail destination: the bottom bar's pill indicator with the label underneath (Material 3 rail). */
@Composable
private fun RailNavItem(
    item: BottomNavItem,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .width(RailWidth)
            .heightIn(min = if (compact) 68.dp else 76.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .testTag(ScanlyTestTags.navTag(item.route)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            maxLines = navLabelMaxLines(item.label),
            autoSize = navLabelAutoSize(MaterialTheme.typography.labelMedium.fontSize),
            textAlign = TextAlign.Center,
        )
    }
}

private val RailWidth = 80.dp

/**
 * Tabs scroll edge to edge; without this their headings slide under the clock and status icons.
 * Paints the page colour behind the status bar, over the scrolled content.
 */
@Composable
private fun Modifier.statusBarScrim(): Modifier {
    val statusBars = WindowInsets.statusBars
    val color = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        val top = statusBars.getTop(this).toFloat()
        if (top > 0f) drawRect(color = color, size = Size(size.width, top))
    }
}

/** Navigation chrome around a screen. */
private enum class ShellChrome { BOTTOM_BAR, RAIL, NONE }

@Composable
private fun TopLevelDestinationShell(
    useTabletNavigationRail: Boolean,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit,
) = DestinationShell(
    chrome = if (useTabletNavigationRail) ShellChrome.RAIL else ShellChrome.BOTTOM_BAR,
    currentRoute = currentRoute,
    onNavigate = onNavigate,
    content = content,
)

/**
 * Places [content] beside the rail, above the bottom bar, or on its own. There is one call to
 * [content] whatever the chrome: saved state is keyed by call position, so a second call site
 * would reset the screen whenever rotating or resizing the window swaps the chrome.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationShell(
    chrome: ShellChrome,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    isDetailScreen: Boolean = false,
    content: @Composable () -> Unit,
) {
    // The bar's measured height includes the transparent strip the capture button rises
    // into. Content runs under that strip (padding by the full height left an opaque band
    // of background cutting through the button), so only the button overlaps it.
    val risePx = with(LocalDensity.current) { CaptureButtonRise.roundToPx() }
    Layout(
        content = {
            // Detail screens have their own top bars and full-screen overlays; only tabs scroll
            // under the status bar.
            Box(
                propagateMinConstraints = true,
                modifier = if (isDetailScreen) Modifier else Modifier.statusBarScrim(),
            ) { content() }
            when {
                chrome == ShellChrome.RAIL -> ScanlyNavigationRail(
                    currentRoute = currentRoute,
                    onNavigate = onNavigate,
                    isDetailScreen = isDetailScreen,
                )
                // With the keyboard up (e.g. naming a new scan) the bar would ride up on top of it.
                chrome == ShellChrome.NONE || WindowInsets.isImeVisible -> Spacer(Modifier)
                else -> ScanlyNavigationBar(currentRoute = currentRoute, onNavigate = onNavigate)
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) { measurables, constraints ->
        val bar = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val rail = chrome == ShellChrome.RAIL
        val contentWidth = if (rail) (constraints.maxWidth - bar.width).coerceAtLeast(0) else constraints.maxWidth
        val contentHeight = if (rail) constraints.maxHeight else {
            (constraints.maxHeight - (bar.height - risePx).coerceAtLeast(0)).coerceAtLeast(0)
        }
        val body = measurables[0].measure(Constraints.fixed(contentWidth, contentHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            body.placeRelative(if (rail) bar.width else 0, 0)
            bar.placeRelative(0, if (rail) 0 else constraints.maxHeight - bar.height)
        }
    }
}

/**
 * Library detail screens (a document, a folder, search, page text) keep the navigation rail on
 * tablet-sized windows with enough height for the rail. Compact detail destinations are full width.
 */
@Composable
private fun LibraryDetailShell(
    keepRail: Boolean,
    navController: NavHostController,
    content: @Composable () -> Unit,
) {
    val leaveGuard = remember { LeaveGuard() }
    CompositionLocalProvider(LocalLeaveGuard provides leaveGuard) {
        DestinationShell(
            chrome = if (keepRail) ShellChrome.RAIL else ShellChrome.NONE,
            currentRoute = ScanlyDestination.Library.route,
            onNavigate = { route -> leaveGuard.leave { leaveDetailScreen(navController, route) } },
            isDetailScreen = true,
            content = content,
        )
    }
}

/** A rail tap on a detail screen: closes it and shows the tab. */
private fun leaveDetailScreen(navController: NavHostController, route: String) {
    // A second tap while the screen is already leaving must not rebuild the tab underneath.
    if (navController.currentDestination?.route == route) return
    when (route) {
        // Home is the start destination: saving and restoring its stack, as a tab switch does,
        // would bring this very screen straight back.
        ScanlyDestination.Home.route -> navController.popBackStack(route, inclusive = false)
        ScanlyDestination.Library.route -> if (!navController.popBackStack(route, inclusive = false)) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id)
                launchSingleTop = true
            }
        }
        else -> navigateToTopLevel(navController, route)
    }
}

/** Pushes [route] unless it is already on top, so a fast double-tap can't stack duplicate screens. */
private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) { launchSingleTop = true }
}

fun navigateScanlyTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private fun navigateToTopLevel(navController: NavHostController, route: String) {
    navigateScanlyTopLevel(navController, route)
}

@Composable
private fun ScanlyNavHostContent(
    navController: NavHostController,
    appUpdateUiState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    useTabletNavigationRail: Boolean,
    modifier: Modifier = Modifier,
) {
    val window = rememberWindowSizeInfo()
    val keepRailOnDetails = window.useNavigationRail && !window.isHeightConstrained
    // One-shot request from Home's "See all" actions for how the Library should open.
    var libraryTabRequest by remember { mutableStateOf<LibraryTab?>(null) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NavHost(
            navController = navController,
            startDestination = ScanlyDestination.Home.route,
            modifier = Modifier.fillMaxSize(),
            // One motion system for every destination (see scanlyEnter and friends below), so a
            // new screen animates correctly without opting in.
            enterTransition = { scanlyEnter() },
            exitTransition = { scanlyExit() },
            popEnterTransition = { scanlyPopEnter() },
            popExitTransition = { scanlyPopExit() },
        ) {
        composable(
            route = ScanlyDestination.Home.route,
        ) {
            TopLevelDestinationShell(
                useTabletNavigationRail = useTabletNavigationRail,
                currentRoute = ScanlyDestination.Home.route,
                onNavigate = { route -> navigateToTopLevel(navController, route) },
            ) {
                HomeRoute(
                    onOpenSearch = { navController.navigateSingleTop(LibrarySearchDestination.route) },
                    onOpenDocument = { documentId ->
                        navController.navigateSingleTop(DocumentDestination.route(documentId))
                    },
                    onOpenScanSession = { documentId ->
                        navController.navigateSingleTop(ScanSessionDestination.route(documentId))
                    },
                    onOpenGroup = { groupId ->
                        navController.navigateSingleTop(GroupDetailDestination.route(groupId))
                    },
                    onNavigateToLibrary = {
                        libraryTabRequest = LibraryTab.All
                        navigateToTopLevel(navController, ScanlyDestination.Library.route)
                    },
                    onSeeAllFolders = {
                        libraryTabRequest = LibraryTab.Folders
                        navigateToTopLevel(navController, ScanlyDestination.Library.route)
                    },
                    onOpenTool = { route -> navController.navigateSingleTop(route) },
                    onViewAllTools = { navigateToTopLevel(navController, ScanlyDestination.Tools.route) },
                    onOpenToolHelp = { tool ->
                        navController.navigateSingleTop(SettingsFaqDestination.createRoute(tool.name))
                    },
                )
            }
        }
        composable(
            route = ScanlyDestination.Library.route,
        ) {
            TopLevelDestinationShell(
                useTabletNavigationRail = useTabletNavigationRail,
                currentRoute = ScanlyDestination.Library.route,
                onNavigate = { route -> navigateToTopLevel(navController, route) },
            ) {
                LibraryRoute(
                    tabRequest = libraryTabRequest,
                    onTabRequestHandled = { libraryTabRequest = null },
                    onOpenTrash = { navController.navigateSingleTop(LibraryTrashDestination.route) },
                    onOpenSearch = { scopeKey ->
                        navController.navigateSingleTop(LibrarySearchDestination.route(scopeKey))
                    },
                    onOpenFolder = { groupId, action ->
                        navController.navigateSingleTop(GroupDetailDestination.route(groupId, action))
                    },
                    onMergeDocuments = { ids ->
                        navController.navigateSingleTop(
                            ToolsPdfMergeDestination.route + "?documents=" + Uri.encode(ids.joinToString(",")),
                        )
                    },
                    onOpenDocument = { documentId ->
                        navController.navigateSingleTop(DocumentDestination.route(documentId))
                    },
                    onOpenScanSession = { documentId ->
                        navController.navigateSingleTop(ScanSessionDestination.route(documentId))
                    },
                    onOpenGroup = { groupId ->
                        navController.navigateSingleTop(GroupDetailDestination.route(groupId))
                    },
                )
            }
        }
        composable(
            route = LibraryTrashDestination.route,
        ) {
            RecentlyDeletedRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = LibrarySearchDestination.routePattern,
            arguments = listOf(navArgument(LibrarySearchDestination.scopeArgument) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
        ) {
            LibraryDetailShell(keepRailOnDetails, navController) {
                LibrarySearchRoute(
                    onBack = navController::navigateUp,
                    onOpenDocument = { navController.navigateSingleTop(DocumentDestination.route(it)) },
                    onOpenGroup = { navController.navigateSingleTop(GroupDetailDestination.route(it)) },
                    onOpenPageText = { documentId, pageIndex, query, pageId ->
                        navController.navigateSingleTop(
                            if (keepRailOnDetails) DocumentDestination.textRoute(documentId, pageIndex, query, pageId)
                            else PageTextDestination.route(documentId, pageIndex, query),
                        )
                    },
                )
            }
        }
        composable(
            route = PageTextDestination.routePattern,
            arguments = listOf(
                navArgument(PageTextDestination.documentIdArgument) { type = NavType.StringType },
                navArgument(PageTextDestination.pageArgument) {
                    type = NavType.StringType
                    defaultValue = "0"
                },
                navArgument(PageTextDestination.queryArgument) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) {
            LibraryDetailShell(keepRailOnDetails, navController) {
                PageTextRoute(onNavigateUp = navController::navigateUp)
            }
        }
        composable(
            route = ScanlyDestination.Tools.route,
        ) {
            TopLevelDestinationShell(
                useTabletNavigationRail = useTabletNavigationRail,
                currentRoute = ScanlyDestination.Tools.route,
                onNavigate = { route -> navigateToTopLevel(navController, route) },
            ) {
                ToolsRoute(
                    onOpenDocument = { documentId ->
                        navController.navigateSingleTop(DocumentDestination.route(documentId))
                    },
                    onOpenScanSession = { documentId ->
                        navController.navigateSingleTop(ScanSessionDestination.route(documentId))
                    },
                    onOpenTool = { route ->
                        navController.navigateSingleTop(route)
                    },
                    onOpenToolHelp = { tool ->
                        navController.navigateSingleTop(SettingsFaqDestination.createRoute(tool.name))
                    },
                )
            }
        }
        composable(
            route = ToolsQrDestination.routePattern,
            arguments = listOf(
                navArgument(ToolsQrDestination.modeArgument) {
                    type = NavType.StringType
                    defaultValue = "scan"
                },
            ),
        ) { backStackEntry ->
            val mode = when (
                backStackEntry.arguments?.getString(ToolsQrDestination.modeArgument)?.lowercase()
            ) {
                "generate" -> QrToolMode.Generate
                else -> QrToolMode.Scan
            }
            QrToolRoute(
                onNavigateUp = navController::navigateUp,
                initialMode = mode,
            )
        }
        composable(
            route = ToolsImageTextDestination.route,
        ) {
            ImageTextRoute(
                onNavigateUp = navController::navigateUp,
                onOpenText = { documentId, replaceTool ->
                    navController.navigate(PageTextDestination.route(documentId)) {
                        // Imported photos: Back from the text returns to Tools, not to a stale picker.
                        if (replaceTool) popUpTo(ToolsImageTextDestination.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = ToolsPdfReaderDestination.routePattern,
            arguments = listOf(
                navArgument(ToolsPdfReaderDestination.filePathArgument) {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument(ToolsPdfReaderDestination.fileNameArgument) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { backStackEntry ->
            val filePath = backStackEntry.arguments
                ?.getString(ToolsPdfReaderDestination.filePathArgument)
                .orEmpty()
            val fileName = backStackEntry.arguments
                ?.getString(ToolsPdfReaderDestination.fileNameArgument)
                .orEmpty()
            PdfReaderRoute(
                onNavigateUp = navController::navigateUp,
                onOpenTool = { tool, source ->
                    navController.navigateSingleTop(pdfToolRoute(pdfReaderToolRoute(tool), source))
                },
                initialSource = filePath.takeIf(String::isNotBlank)?.let {
                    PdfToolSource.AppFile(
                        filePath = it,
                        displayName = fileName.ifBlank { stringResource(R.string.pdf_tool_shared_scanly_pdf) },
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfMergeDestination.route) + "&documents={documents}",
            arguments = listOf(
                pdfToolSourceNavArgument(),
                navArgument("documents") { type = NavType.StringType; defaultValue = "" },
            ),
        ) {
            PdfMergeRoute(
                initialSource = it.pdfToolSource(),
                initialDocumentIds = it.arguments?.getString("documents").orEmpty().split(',').filter(String::isNotBlank),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfSplitDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfSplitRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfCompressDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfCompressRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfToImagesDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfToImagesRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfImportDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfImportRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onOpenDocument = { documentId ->
                    // Replace the tool so Back from the new document returns to where the import started.
                    navController.navigate(DocumentDestination.route(documentId)) {
                        popUpTo(pdfToolRoutePattern(ToolsPdfImportDestination.route)) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfPasswordDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfPasswordRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfWatermarkDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfWatermarkRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
            )
        }
        composable(
            route = pdfToolRoutePattern(ToolsPdfSignDestination.route),
            arguments = listOf(pdfToolSourceNavArgument()),
        ) {
            PdfSignRoute(
                initialSource = it.pdfToolSource(),
                onNavigateUp = navController::navigateUp,
                onPreviewPdf = { artifact ->
                    navController.navigateSingleTop(
                        ToolsPdfReaderDestination.route(artifact.filePath, artifact.fileName),
                    )
                },
                onManageSignatures = { navController.navigateSingleTop(SignatureManageDestination.route) },
                onCreateSignature = { kind -> navController.navigateSingleTop(SignatureCreateDestination.route(kind)) },
            )
        }
        composable(
            route = DocumentSignDestination.routePattern,
            arguments = listOf(
                navArgument(DocumentSignDestination.documentIdArgument) { type = NavType.StringType },
                navArgument(DocumentSignDestination.pageArgument) {
                    type = NavType.StringType
                    defaultValue = "0"
                },
            ),
        ) {
            DocumentSignRoute(
                onNavigateUp = navController::navigateUp,
                onManageSignatures = { navController.navigateSingleTop(SignatureManageDestination.route) },
                onCreateSignature = { kind -> navController.navigateSingleTop(SignatureCreateDestination.route(kind)) },
            )
        }
        composable(
            route = SignatureManageDestination.route,
        ) {
            SignatureManageRoute(
                onNavigateUp = navController::navigateUp,
                onCreate = { kind -> navController.navigateSingleTop(SignatureCreateDestination.route(kind)) },
                onSignPdf = {
                    // Opened from the Sign tool: go back to it rather than stacking a second one.
                    val returned = navController.popBackStack(
                        pdfToolRoutePattern(ToolsPdfSignDestination.route),
                        inclusive = false,
                    )
                    if (!returned) navController.navigateSingleTop(ToolsPdfSignDestination.route)
                },
            )
        }
        composable(
            route = SignatureCreateDestination.routePattern,
            arguments = listOf(
                navArgument(SignatureCreateDestination.kindArgument) {
                    type = NavType.StringType
                    defaultValue = "signature"
                },
            ),
        ) {
            SignatureCreateRoute(onNavigateUp = navController::navigateUp)
        }
        composable(ScanlyDestination.Camera.route) {
            FeaturePlaceholderRoute(
                destination = ScanlyDestination.Camera,
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(ScanlyDestination.Review.route) {
            FeaturePlaceholderRoute(
                destination = ScanlyDestination.Review,
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(ScanlyDestination.Editor.route) {
            FeaturePlaceholderRoute(
                destination = ScanlyDestination.Editor,
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(
            route = ScanlyDestination.Settings.route,
        ) {
            TopLevelDestinationShell(
                useTabletNavigationRail = useTabletNavigationRail,
                currentRoute = ScanlyDestination.Settings.route,
                onNavigate = { route -> navigateToTopLevel(navController, route) },
            ) {
                SettingsRoute(
                    onOpenFaqs = { navController.navigateSingleTop(SettingsFaqDestination.createRoute()) },
                    onOpenStorage = { navController.navigateSingleTop(SettingsStorageDestination.route) },
                    onOpenRecentlyDeleted = { navController.navigateSingleTop(LibraryTrashDestination.route) },
                    onOpenAppearance = { navController.navigateSingleTop(SettingsAppearanceDestination.route) },
                    onOpenLanguage = { navController.navigateSingleTop(SettingsLanguageDestination.route) },
                    onOpenDetection = { navController.navigateSingleTop(SettingsDetectionDestination.route) },
                    onOpenTextRecognition = {
                        navController.navigateSingleTop(SettingsTextRecognitionDestination.route)
                    },
                    onOpenWidgets = { navController.navigateSingleTop(SettingsWidgetsDestination.route) },
                    onOpenAbout = { navController.navigateSingleTop(SettingsAboutDestination.route) },
                    onOpenFeedback = { navController.navigateSingleTop(SettingsFeedbackDestination.route) },
                    onOpenPip = { navController.navigateSingleTop(SettingsPipDestination.route) },
                    onOpenTags = { navController.navigateSingleTop(SettingsTagsDestination.route) },
                    onOpenNamingTemplates = {
                        navController.navigateSingleTop(SettingsNamingTemplatesDestination.route)
                    },
                )
            }
        }
        composable(
            route = SettingsAppearanceDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsAppearanceRoute(
                onNavigateUp = navController::navigateUp,
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsLanguageDestination.route,
        ) {
            SettingsLanguageRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = SettingsPipDestination.route,
        ) {
            SettingsPipRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = SettingsTagsDestination.route,
        ) {
            TagsManageRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = SettingsNamingTemplatesDestination.route,
        ) {
            NamingTemplatesRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = SettingsDetectionDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsDetectionRoute(
                onNavigateUp = navController::navigateUp,
                onOpenModelBenchmark = {
                    navController.navigateSingleTop(SettingsModelBenchmarkDestination.route)
                },
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsTextRecognitionDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsTextRecognitionRoute(
                onNavigateUp = navController::navigateUp,
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsWidgetsDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsWidgetsRoute(
                onNavigateUp = navController::navigateUp,
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsFeedbackDestination.route,
        ) {
            SettingsFeedbackRoute(onNavigateUp = { navController.navigateUp() })
        }
        composable(
            route = SettingsAboutDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsAboutRoute(
                onNavigateUp = navController::navigateUp,
                appUpdateUiState = appUpdateUiState,
                onCheckForUpdates = onCheckForUpdates,
                onOpenLegalDocument = { documentType ->
                    navController.navigateSingleTop(LegalDocumentDestination.route(documentType))
                },
                onOpenFaqs = { navController.navigateSingleTop(SettingsFaqDestination.createRoute()) },
                onOpenLicenses = { navController.navigateSingleTop(SettingsLicensesDestination.route) },
                onOpenFeedback = { navController.navigateSingleTop(SettingsFeedbackDestination.route) },
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsModelBenchmarkDestination.route,
        ) {
            ModelBenchmarkRoute(onNavigateUp = navController::navigateUp)
        }
        composable(
            route = SettingsFaqDestination.routePattern,
            arguments = listOf(
                navArgument(SettingsFaqDestination.toolIdArgument) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            val captureActions = LocalScanlyCaptureActions.current
            HelpRoute(
                toolId = it.arguments?.getString(SettingsFaqDestination.toolIdArgument),
                onNavigateUp = navController::navigateUp,
                onOpenToolRoute = { route -> navController.navigateSingleTop(route) },
                onScan = captureActions.onScan,
                onImport = captureActions.onImport,
                onOpenScanSession = { documentId ->
                    navController.navigateSingleTop(ScanSessionDestination.route(documentId))
                },
                onOpenFeedback = { navController.navigateSingleTop(SettingsFeedbackDestination.route) },
            )
        }
        composable(
            route = SettingsLicensesDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsLicensesRoute(
                onNavigateUp = navController::navigateUp,
                parentEntry = parentEntry,
            )
        }
        composable(
            route = SettingsStorageDestination.route,
        ) {
            val parentEntry = remember(it) {
                navController.getBackStackEntry(ScanlyDestination.Settings.route)
            }
            SettingsStorageRoute(
                onNavigateUp = navController::navigateUp,
                parentEntry = parentEntry,
                onOpenRecentlyDeleted = { navController.navigateSingleTop(LibraryTrashDestination.route) },
            )
        }
        composable(
            route = LegalDocumentDestination.routePattern,
            arguments = listOf(
                navArgument(LegalDocumentDestination.typeArgument) {
                    type = NavType.StringType
                },
            ),
        ) {
            val documentTypeName =
                it.arguments?.getString(LegalDocumentDestination.typeArgument).orEmpty()
            val documentType = LegalDocumentType.entries.firstOrNull { type ->
                type.name == documentTypeName
            } ?: LegalDocumentType.Privacy

            LegalDocumentRoute(
                documentType = documentType,
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(
            route = DocumentDestination.routePattern,
            arguments = listOf(
                navArgument(DocumentDestination.documentIdArgument) { type = NavType.StringType },
                navArgument(DocumentDestination.textPageArgument) {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument(DocumentDestination.textPageIdArgument) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(PageTextDestination.queryArgument) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) {
            val documentId =
                it.arguments?.getString(DocumentDestination.documentIdArgument).orEmpty()
            LibraryDetailShell(keepRailOnDetails, navController) {
                DocumentDetailRoute(
                    onNavigateUp = navController::navigateUp,
                    onOpenCamera = {
                        navController.navigateSingleTop(ScanSessionDestination.route(documentId))
                    },
                    onOpenPageEditor = { pageId ->
                        navController.navigateSingleTop(PageImagePreviewDestination.route(pageId))
                    },
                    // Edit in the tablet workspace goes straight to the editor; tapping a page
                    // on a phone still opens the full-screen preview first.
                    onEditPage = { pageId ->
                        navController.navigateSingleTop(PageEditorDestination.route(pageId))
                    },
                    onOpenText = { pageIndex ->
                        navController.navigateSingleTop(PageTextDestination.route(documentId, pageIndex))
                    },
                    onOpenSign = { pageIndex ->
                        navController.navigateSingleTop(DocumentSignDestination.route(documentId, pageIndex))
                    },
                    onReplacePage = { pageId ->
                        navController.navigateSingleTop(ScanSessionDestination.route(documentId, replacePageId = pageId))
                    },
                    onSplitDocument = {
                        navController.navigateSingleTop(DocumentSplitDestination.route(documentId))
                    },
                    onOpenTool = { tool, source ->
                        navController.navigateSingleTop(pdfToolRoute(pdfReaderToolRoute(tool), source))
                    },
                    onOpenToolHelp = { tool ->
                        navController.navigateSingleTop(SettingsFaqDestination.createRoute(tool.actionId.name))
                    },
                )
            }
        }
        composable(
            route = DocumentSplitDestination.routePattern,
            arguments = listOf(
                navArgument(DocumentSplitDestination.documentIdArgument) { type = NavType.StringType },
            ),
        ) {
            DocumentSplitRoute(
                onNavigateUp = navController::navigateUp,
                onDone = { groupId, originalKept ->
                    // Show the new documents where they live. The split screen always leaves the
                    // stack; the original's screen too when it went to Recently deleted.
                    navController.popBackStack()
                    if (!originalKept) navController.popBackStack()
                    if (groupId != null) {
                        navController.navigateSingleTop(GroupDetailDestination.route(groupId))
                    } else {
                        navigateToTopLevel(navController, ScanlyDestination.Library.route)
                    }
                },
            )
        }
        composable(
            route = ScanSessionDestination.routePattern,
            arguments = listOf(
                navArgument(ScanSessionDestination.documentIdArgument) {
                    type = NavType.StringType
                },
                navArgument(ScanSessionDestination.replacePageIdArgument) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            ScanSessionRoute(
                onNavigateUp = navController::navigateUp,
                onOpenDocument = { documentId ->
                    val documentRoute = DocumentDestination.route(documentId)
                    // Prefer returning to an existing document detail under this session.
                    if (!navController.popBackStack(route = documentRoute, inclusive = false)) {
                        // No document detail under us (e.g. Home → Scan). Leave the scan
                        // session so deleting the document cannot resume a dead camera screen.
                        navController.navigate(documentRoute) {
                            popUpTo(ScanSessionDestination.routePattern) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                },
                onReplacementCompleted = { pageId ->
                    val editorRoute = PageEditorDestination.route(pageId)
                    if (!navController.popBackStack(route = editorRoute, inclusive = false)) {
                        val previewRoute = PageImagePreviewDestination.route(pageId)
                        if (!navController.popBackStack(route = previewRoute, inclusive = false)) {
                            navController.popBackStack()
                            navController.navigate(editorRoute) {
                                launchSingleTop = true
                            }
                        }
                    }
                },
            )
        }
        composable(
            route = PageImagePreviewDestination.routePattern,
            arguments = listOf(
                navArgument(PageImagePreviewDestination.pageIdArgument) {
                    type = NavType.StringType
                },
            ),
        ) {
            PageImagePreviewRoute(
                onNavigateUp = navController::navigateUp,
                onEditPage = { pageId ->
                    navController.navigateSingleTop(PageEditorDestination.route(pageId))
                },
                onRetakePage = { documentId, pageId ->
                    navController.navigateSingleTop(
                        ScanSessionDestination.route(documentId, replacePageId = pageId),
                    )
                },
                onSignPage = { documentId, pageIndex ->
                    navController.navigateSingleTop(DocumentSignDestination.route(documentId, pageIndex))
                },
            )
        }
        composable(
            route = PageEditorDestination.routePattern,
            arguments = listOf(
                navArgument(PageEditorDestination.pageIdArgument) {
                    type = NavType.StringType
                },
            ),
        ) {
            PageEditorRoute(
                onNavigateUp = navController::navigateUp,
                onOpenCrop = { pageId ->
                    navController.navigateSingleTop(PageCropDestination.route(pageId))
                },
                onRetakePage = { documentId, pageId ->
                    navController.navigateSingleTop(ScanSessionDestination.route(documentId, replacePageId = pageId))
                },
                onOpenSign = { documentId, pageIndex ->
                    navController.navigateSingleTop(DocumentSignDestination.route(documentId, pageIndex))
                },
            )
        }
        composable(
            route = PageCropDestination.routePattern,
            arguments = listOf(
                navArgument(PageCropDestination.pageIdArgument) {
                    type = NavType.StringType
                },
            ),
        ) {
            PageCropRoute(
                onNavigateUp = navController::navigateUp,
            )
        }
        composable(
            route = GroupDetailDestination.routePattern,
            arguments = listOf(
                navArgument(GroupDetailDestination.groupIdArgument) {
                    type = NavType.StringType
                },
                navArgument(GroupDetailDestination.actionArgument) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            LibraryDetailShell(keepRailOnDetails, navController) {
                GroupDetailRoute(
                    onNavigateUp = navController::navigateUp,
                    onSearchFolder = { folderId ->
                        navController.navigateSingleTop(
                            LibrarySearchDestination.route(LibraryWideScope.Folder(folderId).toKey()),
                        )
                    },
                    initialAction = it.arguments?.getString(GroupDetailDestination.actionArgument),
                    onOpenDocument = { documentId ->
                        navController.navigateSingleTop(DocumentDestination.route(documentId))
                    },
                )
            }
        }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Screen motion
//
// Three movements, picked from where a navigation starts and ends, so a destination never has
// to declare its own:
//
//  * Push / Back — the new screen glides in from the trailing edge across the full width while
//    the screen it covers drifts a quarter of the way out, as if sliding underneath. Back plays
//    the same movement in reverse, so a back swipe drags the screen off under the finger.
//  * Rise — the camera comes up from the bottom over a screen that stays put, and drops back
//    down when it is closed.
//  * Tab switch — a short cross-fade; the bottom bar is identical in both tabs, so it reads as
//    standing still.
//
// Slides run on a critically damped spring rather than a timed curve: it starts quickly, settles
// without overshoot, and when a transition is interrupted (a fast double Back, a swipe that
// changes its mind) it carries on from the current position and speed instead of restarting.
// Nothing fades during a slide, so each screen is moved as an opaque layer and never shows the
// page background through itself.
// ---------------------------------------------------------------------------------------------

/** Settles in roughly 450 ms on a phone-width slide. */
private const val NavSpringStiffness = 380f

private val NavSlideSpec = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = NavSpringStiffness,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

/** How far the covered screen drifts: container size divided by this. */
private const val NavParallaxDivisor = 4

private const val TabFadeDuration = 150
private const val CoveredTabFadeDuration = 60

private val NavBackStackEntry.isTopLevel: Boolean
    get() = destination.route in topLevelRoutes

/** Screens that rise from the bottom instead of sliding in from the side. */
private val NavBackStackEntry.risesFromBottom: Boolean
    get() = destination.route == ScanSessionDestination.routePattern

private val AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch: Boolean
    get() = initialState.isTopLevel && targetState.isTopLevel

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scanlyEnter(): EnterTransition = when {
    isTabSwitch -> fadeIn(animationSpec = tween(TabFadeDuration, easing = LinearOutSlowInEasing))
    targetState.risesFromBottom -> slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Up,
        animationSpec = NavSlideSpec,
    )
    else -> slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = NavSlideSpec,
    )
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scanlyExit(): ExitTransition = when {
    // Stays opaque under the tab fading in on top, then goes over the last few frames.
    isTabSwitch -> fadeOut(
        animationSpec = tween(
            durationMillis = CoveredTabFadeDuration,
            delayMillis = TabFadeDuration - CoveredTabFadeDuration,
        ),
    )
    targetState.risesFromBottom -> ExitTransition.KeepUntilTransitionsFinished
    else -> slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = NavSlideSpec,
        targetOffset = { fullDistance -> fullDistance / NavParallaxDivisor },
    )
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scanlyPopEnter(): EnterTransition = when {
    // The screen being uncovered is already in place underneath; only the one on top moves.
    isTabSwitch || initialState.risesFromBottom -> EnterTransition.None
    else -> slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = NavSlideSpec,
        initialOffset = { fullDistance -> fullDistance / NavParallaxDivisor },
    )
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.scanlyPopExit(): ExitTransition = when {
    isTabSwitch -> fadeOut(animationSpec = tween(TabFadeDuration, easing = FastOutLinearInEasing))
    initialState.risesFromBottom -> slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Down,
        animationSpec = NavSlideSpec,
    )
    else -> slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = NavSlideSpec,
    )
}

/** The tool screen a PDF reader (or document) menu entry opens. */
private fun pdfReaderToolRoute(tool: PdfReaderTool): String = when (tool) {
    PdfReaderTool.SIGN -> ToolsPdfSignDestination.route
    PdfReaderTool.COMPRESS -> ToolsPdfCompressDestination.route
    PdfReaderTool.MERGE -> ToolsPdfMergeDestination.route
    PdfReaderTool.SPLIT -> ToolsPdfSplitDestination.route
    PdfReaderTool.PASSWORD -> ToolsPdfPasswordDestination.route
    PdfReaderTool.WATERMARK -> ToolsPdfWatermarkDestination.route
    PdfReaderTool.TO_IMAGES -> ToolsPdfToImagesDestination.route
    PdfReaderTool.IMPORT -> ToolsPdfImportDestination.route
}
