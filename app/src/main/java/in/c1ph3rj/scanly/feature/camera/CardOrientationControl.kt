package `in`.c1ph3rj.scanly.feature.camera

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.feature.components.ScanlyDropdownMenu

/**
 * Sets which way round the ID card guide is: a button showing the current guide, with a menu to
 * fix it or hand it back to detection. Lit while the user has fixed it, like the other controls.
 */
@Composable
internal fun CardOrientationButton(
    guide: CardGuideState,
    enabled: Boolean,
    onModeSelected: (CardOrientationMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val fixed = guide.mode != CardOrientationMode.AUTOMATIC
    val tint = when {
        !enabled -> Color.White.copy(alpha = 0.38f)
        fixed -> CameraAccent
        else -> Color.White
    }
    val description = stringResource(R.string.id_card_orientation_current, stringResource(guide.mode.labelRes))
    Box(modifier) {
        Surface(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    contentDescription = description
                    role = Role.DropdownList
                },
            color = if (fixed) Color.White.copy(alpha = 0.14f) else Color.Transparent,
            shape = CircleShape,
        ) {
            Box(contentAlignment = Alignment.Center) {
                CardIcon(guide.orientation, tint)
            }
        }
        ScanlyDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                stringResource(R.string.id_card_orientation_title),
                modifier = Modifier
                    .semantics { heading() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.selectableGroup()) {
                CardOrientationMode.entries.forEach { mode ->
                    val selected = mode == guide.mode
                    DropdownMenuItem(
                        text = { Text(stringResource(mode.labelRes)) },
                        leadingIcon = {
                            // Automatic shows what it currently sees.
                            CardIcon(mode.fixed ?: guide.orientation, MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        } else {
                            null
                        },
                        onClick = {
                            expanded = false
                            onModeSelected(mode)
                        },
                        modifier = Modifier.semantics {
                            this.selected = selected
                            role = Role.RadioButton
                        },
                    )
                }
            }
        }
    }
}

/** A card with a photo and two text lines, turning with the guide. */
@Composable
private fun CardIcon(orientation: CardOrientation, tint: Color) {
    val turn by animateFloatAsState(if (orientation == CardOrientation.PORTRAIT) 90f else 0f, label = "card_icon_turn")
    Canvas(Modifier.size(24.dp)) {
        val card = Size(size.width * 0.86f, size.width * 0.56f)
        val origin = Offset((size.width - card.width) / 2f, (size.height - card.height) / 2f)
        val stroke = 1.8.dp.toPx()
        rotate(turn) {
            drawRoundRect(tint, origin, card, CornerRadius(2.5.dp.toPx()), style = Stroke(stroke))
            drawCircle(tint, card.height * 0.17f, origin + Offset(card.width * 0.28f, card.height * 0.5f))
            for (line in listOf(0.36f, 0.64f)) {
                val y = origin.y + card.height * line
                drawLine(tint, Offset(origin.x + card.width * 0.52f, y), Offset(origin.x + card.width * 0.80f, y), stroke * 0.8f)
            }
        }
    }
}

@get:StringRes
private val CardOrientationMode.labelRes: Int
    get() = when (this) {
        CardOrientationMode.AUTOMATIC -> R.string.id_card_orientation_auto
        CardOrientationMode.LANDSCAPE -> R.string.id_card_orientation_landscape
        CardOrientationMode.PORTRAIT -> R.string.id_card_orientation_portrait
    }
