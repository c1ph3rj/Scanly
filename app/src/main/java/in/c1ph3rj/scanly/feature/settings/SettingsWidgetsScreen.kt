package `in`.c1ph3rj.scanly.feature.settings

import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.feature.components.ScanlyDetailScaffold
import `in`.c1ph3rj.scanly.feature.widget.ScanlyWidget
import `in`.c1ph3rj.scanly.feature.widget.ScanlyWidgetSupport
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SettingsWidgetsRoute(
    onNavigateUp: () -> Unit,
    parentEntry: NavBackStackEntry,
    viewModel: SettingsViewModel = hiltViewModel(parentEntry),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pinSupported = remember(context) { ScanlyWidgetSupport.isPinSupported(context) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    SettingsWidgetsScreen(
        pinWidgetsSupported = pinSupported,
        snackbarHostState = snackbarHostState,
        onNavigateUp = onNavigateUp,
        onAddWidget = { widget ->
            val message = when (ScanlyWidgetSupport.requestPin(context, widget)) {
                ScanlyWidgetSupport.PinResult.Requested -> null
                ScanlyWidgetSupport.PinResult.Unsupported ->
                    R.string.settings_hub_sub_screens_your_launcher_doesn_t_support
                ScanlyWidgetSupport.PinResult.Failed -> R.string.settings_hub_sub_screens_could_not_open_the_add
            }
            if (message != null) scope.launch { snackbarHostState.showSnackbar(appString(message)) }
        },
    )
}

/** Every widget with a picture of it and, where the launcher allows it, a button that adds it. */
@Composable
fun SettingsWidgetsScreen(
    pinWidgetsSupported: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onAddWidget: (ScanlyWidget) -> Unit,
) {
    val window = rememberWindowSizeInfo()
    ScanlyDetailScaffold(
        title = stringResource(R.string.settings_hub_sub_screens_widgets),
        onNavigateUp = onNavigateUp,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(minSize = 300.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(
                start = window.horizontalPadding,
                end = window.horizontalPadding,
                top = 8.dp,
                bottom = 28.dp,
            ),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hint", span = StaggeredGridItemSpan.FullLine) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (pinWidgetsSupported) {
                                R.string.settings_hub_sub_screens_tap_to_add_a_widget
                            } else {
                                R.string.settings_hub_sub_screens_long_press_home_screen_widgets
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // The resizable ones come first, followed by the hint that applies to all of them.
            val (resizable, fixed) = ScanlyWidget.entries.partition { it.isResizable }
            fun widgetCards(widgets: List<ScanlyWidget>) = items(widgets, key = { it.name }) { widget ->
                WidgetCard(
                    widget = widget,
                    onAdd = if (pinWidgetsSupported) ({ onAddWidget(widget) }) else null,
                )
            }
            widgetCards(resizable)
            item(key = "resize_hint", span = StaggeredGridItemSpan.FullLine) {
                Text(
                    text = stringResource(R.string.settings_widgets_resize_hint),
                    modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            widgetCards(fixed)
        }
    }
}

@Composable
private fun WidgetCard(widget: ScanlyWidget, onAdd: (() -> Unit)?) {
    val title = stringResource(widget.titleRes)
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("widget_card_${widget.name}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                // Stands in for the wallpaper, so the widget's own background stays visible.
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                    WidgetPreview(widget)
                }
            }
            Column(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(widget.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onAdd != null) {
                val label = stringResource(R.string.settings_widgets_add_named, title)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledTonalButton(
                        onClick = onAdd,
                        // Several "Add" buttons on one screen: say which widget this one adds.
                        modifier = Modifier.semantics { contentDescription = label },
                    ) {
                        Text(stringResource(R.string.settings_widgets_add))
                    }
                }
            }
        }
    }
}

/** The widget's own layout, so the picture always matches what ends up on the home screen. */
@Composable
private fun WidgetPreview(widget: ScanlyWidget) {
    // Inflated again when the language, text size or dark mode changes.
    key(LocalConfiguration.current) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    LayoutInflater.from(context).inflate(widget.previewLayout, this, true)
                }
            },
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(widget.previewHeight)
                .clearAndSetSemantics {},
        )
    }
}

private val ScanlyWidget.isResizable: Boolean
    get() = this == ScanlyWidget.Actions || this == ScanlyWidget.Tools || this == ScanlyWidget.Recent

private val ScanlyWidget.previewHeight: Dp
    get() = when (this) {
        ScanlyWidget.Tools -> 96.dp
        ScanlyWidget.Recent -> 174.dp
        ScanlyWidget.Actions, ScanlyWidget.Scan, ScanlyWidget.IdCard, ScanlyWidget.Qr -> 60.dp
    }
