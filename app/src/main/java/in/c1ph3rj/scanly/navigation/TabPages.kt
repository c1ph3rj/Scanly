package `in`.c1ph3rj.scanly.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import kotlinx.coroutines.delay

/**
 * Shows the [selected] tab and keeps the ones already opened, so switching back is a short fade
 * between two finished screens instead of building one from nothing while it fades in.
 *
 * A tab that is not shown is not placed: it draws nothing, takes no touches and is absent from
 * accessibility. Its lifecycle stops at CREATED, which pauses `collectAsStateWithLifecycle`,
 * `BackHandler` and anything else that follows the lifecycle. Loops and timers inside a tab must
 * follow it too, or they go on running behind another tab.
 *
 * The tabs in [warmUp] are built in the background once the first one has settled, so that even
 * their first opening is smooth.
 */
@Composable
internal fun TabPages(
    selected: String,
    warmUp: List<String>,
    modifier: Modifier = Modifier,
    page: @Composable (route: String) -> Unit,
) {
    val opened = remember { mutableStateListOf(selected) }
    if (selected !in opened) opened += selected

    LaunchedEffect(warmUp) {
        for (route in warmUp) {
            // Apart from each other and from the screen's own entrance, one long frame at a time.
            delay(WarmUpDelayMillis)
            if (route !in opened) opened += route
        }
    }

    var shown by remember { mutableStateOf(selected) }
    var leaving by remember { mutableStateOf<String?>(null) }
    if (shown != selected) {
        leaving = shown
        shown = selected
    }
    // A new one for each switch, so the arriving tab is transparent from its very first frame.
    val fade = remember(shown) { Animatable(if (leaving == null) 1f else 0f) }
    LaunchedEffect(fade) {
        fade.animateTo(1f, tween(TabFadeDuration, easing = LinearOutSlowInEasing))
        leaving = null
    }

    val savedState = rememberSaveableStateHolder()
    Layout(
        modifier = modifier,
        content = {
            opened.forEach { route ->
                key(route) {
                    val owner = rememberLifecycleOwner(
                        maxLifecycle = if (route == selected) Lifecycle.State.RESUMED else Lifecycle.State.CREATED,
                    )
                    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                        Box(propagateMinConstraints = true) {
                            savedState.SaveableStateProvider(route) { page(route) }
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val routes = opened.toList()
        val placeables = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                when (routes.getOrNull(index)) {
                    // Over the tab it replaces, which stays opaque so the page never dims.
                    shown -> placeable.placeWithLayer(0, 0, zIndex = 1f) { alpha = fade.value }
                    leaving -> placeable.placeWithLayer(0, 0)
                }
            }
        }
    }
}

internal const val TabFadeDuration = 150
private const val WarmUpDelayMillis = 600L
