package `in`.c1ph3rj.scanly.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.feature.pip.Pip
import `in`.c1ph3rj.scanly.feature.pip.PipBubble
import `in`.c1ph3rj.scanly.feature.pip.PipBubbleTail
import `in`.c1ph3rj.scanly.feature.pip.PipLook
import `in`.c1ph3rj.scanly.feature.pip.PipMood
import kotlinx.coroutines.delay
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource

/** Pip beside the greeting, glancing at the actions below. Poke it for a line about itself. */
@Composable
internal fun HomeHeaderPip(onPoke: () -> Unit) {
    var hopping by remember { mutableStateOf(false) }
    var pokes by remember { mutableIntStateOf(0) }
    LaunchedEffect(pokes) {
        if (pokes == 0) return@LaunchedEffect
        hopping = true
        delay(3_600L)
        hopping = false
    }
    Pip(
        mood = if (hopping) PipMood.HAPPY else PipMood.IDLE,
        look = PipLook.LEFT,
        size = 64.dp,
        onPoke = {
            pokes++
            onPoke()
        },
    )
}

/** Header width from which Pip's note fits between the greeting and Pip. */
private val NoteBesidePipMinHeaderWidth = 600.dp

/**
 * Whether Pip's note goes beside Pip instead of under the header. Only in short windows (a phone
 * in landscape), where a row of its own would push the search and actions down.
 */
internal fun placesNoteBesidePip(compactHeight: Boolean, headerWidth: Dp): Boolean =
    compactHeight && headerWidth >= NoteBesidePipMinHeaderWidth

/**
 * Pip's note: today's tip (closable until tomorrow) or, right after a poke, what Pip had to say.
 * The tail always points at Pip, so it belongs directly under the header, or with [besidePip]
 * inside the header just before Pip. Never put anything between the two.
 */
@Composable
internal fun HomePipNote(
    line: String,
    isTip: Boolean,
    onDismissTip: () -> Unit,
    modifier: Modifier = Modifier,
    besidePip: Boolean = false,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (besidePip) Alignment.BottomEnd else Alignment.TopEnd,
    ) {
        PipBubble(
            text = line,
            tail = if (besidePip) PipBubbleTail.END else PipBubbleTail.TOP,
            tailPosition = if (besidePip) 0.6f else 0.9f,
            onDismiss = if (isTip) onDismissTip else null,
            dismissLabel = stringResource(R.string.home_pip_hide_today_s_tip),
            modifier = Modifier.widthIn(max = 340.dp),
        )
    }
}
