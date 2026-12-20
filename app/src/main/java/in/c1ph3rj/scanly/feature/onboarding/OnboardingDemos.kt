package `in`.c1ph3rj.scanly.feature.onboarding

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import kotlin.math.abs

internal val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

internal fun trailCue(position: Float, chapter: Int): Float {
    val t = (1f - abs(position - chapter)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * One receipt on one board. The board is stationary on roomy portrait phones; its cues
 * follow the pager during drag and play once when a chapter settles. No bitmap decode,
 * endless loop or separate overlapping card transitions. With motion off, show outcomes.
 */
@Composable
internal fun PaperTrailScene(
    chapter: Int,
    position: () -> Float,
    active: Boolean,
    motion: Boolean,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(chapter, active, motion) {
        if (!motion) {
            progress.snapTo(1f)
        } else if (active) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1040, easing = LinearEasing))
        }
    }
    val colors = MaterialTheme.colorScheme
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    } }
    val tag = when (chapter) {
        0 -> "onboarding_art_capture"
        1 -> "onboarding_search_preview"
        else -> "onboarding_art_finish"
    }
    Canvas(modifier.testTag(tag)) {
        val s = minOf(size.width / 352f, size.height / 294f)
        val x = (size.width - 352f * s) / 2f
        val y = (size.height - 294f * s) / 2f
        withTransform({
            translate(x, y)
            scale(s, s, Offset.Zero)
        }) {
            val page = if (motion) position().coerceIn(0f, 2f) else chapter.toFloat()
            val time = if (active) progress.value else 1f
            val capture = trailCue(page, 0)
            val find = trailCue(page, 1)
            val finish = trailCue(page, 2)
            val accent = colors.primary
            val board = colors.surfaceContainerLow
            val border = colors.outlineVariant
            val paper = Color(0xFFFFFDF9)
            val ink = Color(0xFF192E29)
            val rule = Color(0xFFCFDDD6)
            val inkTeal = Color(0xFF12685E)
            fun step(start: Float, end: Float) =
                EmphasizedEasing.transform(((time - start) / (end - start)).coerceIn(0f, 1f))
            val align = if (chapter == 0) step(0f, 0.44f) else 1f
            val match = if (chapter == 1) step(0.40f, 0.72f) else 1f
            val stack = if (chapter == 2) step(0.08f, 0.64f) else 1f
            val lock = if (chapter == 2) step(0.57f, 0.88f) else 1f
            val look = step(0.12f, 0.60f)
            val px = 106f - 13f * (1f - align) * capture
            val py = 47f + 10f * (1f - align) * capture

            rect(board, 0f, 0f, 352f, 294f, 18f)
            rim(border, 0.5f, 0.5f, 351f, 293f, 18f)

            if (finish > 0f) {
                val sx = px + 10f + 30f * (1f - stack)
                val sy = py + 8f - 12f * (1f - stack)
                rect(colors.secondaryContainer.copy(alpha = finish), sx, sy, 144f, 177f, 8f)
                rim(border.copy(alpha = finish), sx, sy, 144f, 177f, 8f)
            }
            rect(colors.scrim.copy(alpha = .11f), px + 3f, py + 5f, 144f, 177f, 8f)
            rect(paper, px, py, 144f, 177f, 8f)
            rim(rule, px, py, 144f, 177f, 8f)
            label(paint, "RENT RECEIPT", px + 13f, py + 25f, 12f, ink)
            drawLine(rule, Offset(px + 13f, py + 36f), Offset(px + 131f, py + 36f))
            label(paint, "December 2026", px + 13f, py + 58f, 11f, ink.copy(alpha = .70f))
            if (find * match > 0f) {
                rect(Color(0xFFA9E5D4).copy(alpha = find), px + 10f, py + 70f, 58f * match, 19f, 4f)
            }
            label(paint, "Deposit", px + 13f, py + 84f, 12f, ink)
            label(paint, "₹ 6,000", px + 91f, py + 84f, 11f, ink)
            listOf(105f, 76f, 92f, 63f).forEachIndexed { i, width ->
                rect(rule, px + 13f, py + 103f + i * 11f, width, 3f, 2f)
            }

            if (capture > 0f) {
                val a = capture * (1f - .68f * align)
                for (side in 0..1) for (edge in 0..1) {
                    val dx = if (side == 0) -1f else 1f
                    val dy = if (edge == 0) -1f else 1f
                    val cx = px + 72f + dx * (82f + 7f * (1f - align))
                    val cy = py + 88.5f + dy * (98f + 4f * (1f - align))
                    drawLine(accent.copy(alpha = a), Offset(cx, cy), Offset(cx - dx * 12, cy), 2f, StrokeCap.Round)
                    drawLine(accent.copy(alpha = a), Offset(cx, cy), Offset(cx, cy - dy * 12), 2f, StrokeCap.Round)
                }
                if (chapter == 0 && active && time in 0.26f..0.90f) {
                    val sweep = step(.26f, .90f)
                    val lineY = py + 8f + 161f * sweep
                    val opacity = (1f - abs(sweep - .5f).times(2f)).coerceIn(0f, 1f)
                    rect(inkTeal.copy(alpha = .12f * opacity * capture), px + 7f, lineY - 5f, 130f, 11f, 3f)
                    drawLine(inkTeal.copy(alpha = opacity * capture), Offset(px + 7f, lineY),
                        Offset(px + 137f, lineY), 1.6f, StrokeCap.Round)
                }
                status(176f, 255f, accent, capture * if (chapter == 0) step(.75f, .98f) else 1f)
            }
            if (find > 0f) {
                val by = 26f + 19f * (1f - find)
                rect(colors.surface.copy(alpha = find), 74f, by, 204f, 32f, 8f)
                rim(border.copy(alpha = find), 74f, by, 204f, 32f, 8f)
                drawCircle(accent.copy(alpha = find), 4f, Offset(91f, by + 14f), style = Stroke(1.6f))
                drawLine(accent.copy(alpha = find), Offset(94f, by + 17f), Offset(98f, by + 21f), 1.6f, StrokeCap.Round)
                val query = "deposit"
                val typed = if (chapter == 1) (query.length * look).toInt() else query.length
                label(paint, query.take(typed), 107f, by + 21f, 12f, colors.onSurface.copy(alpha = find))
                status(176f, 255f, accent, find * match)
            }
            if (finish > 0f && lock > 0f) {
                val a = finish * lock
                val sign = listOf(Offset(px + 14f, py + 162f), Offset(px + 25f, py + 151f),
                    Offset(px + 26f, py + 162f), Offset(px + 34f, py + 155f),
                    Offset(px + 43f, py + 159f), Offset(px + 52f, py + 155f))
                sign.zipWithNext().forEach { (from, to) ->
                    drawLine(inkTeal.copy(alpha = a), from, to, 1.7f, StrokeCap.Round)
                }
                rect(colors.primaryContainer.copy(alpha = a), 220f, 36f, 43f, 24f, 6f)
                label(paint, "PDF", 231f, 52f, 11f, colors.onPrimaryContainer.copy(alpha = a))
                status(176f, 255f, accent, a)
            }
        }
    }
}

private fun DrawScope.rect(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.rim(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r), style = Stroke(1f))

private fun DrawScope.label(paint: Paint, value: String, x: Float, y: Float, size: Float, color: Color) {
    paint.textSize = size
    paint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(value, x, y, paint)
}

private fun DrawScope.status(x: Float, y: Float, tint: Color, alpha: Float) {
    drawCircle(tint.copy(alpha = .14f * alpha), 11f, Offset(x, y))
    drawLine(tint.copy(alpha = alpha), Offset(x - 4f, y), Offset(x - 1f, y + 3f), 1.5f, StrokeCap.Round)
    drawLine(tint.copy(alpha = alpha), Offset(x - 1f, y + 3f), Offset(x + 5f, y - 3f), 1.5f, StrokeCap.Round)
}
