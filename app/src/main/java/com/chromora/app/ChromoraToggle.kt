package com.chromora.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Theme-aware split-capsule switch with a full-sized accessible touch target. */
@Composable
internal fun ChromoraToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, motionEnabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dragThreshold = with(LocalDensity.current) { 8.dp.toPx() }
    val progress by animateFloatAsState(if (checked) 1f else 0f,
        animationSpec = tween(if (motionEnabled) 180 else 0), label = "toggle thumb")
    var drag by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { drag += it }
    Canvas(modifier.size(width = 68.dp, height = 48.dp)
        // Keep press and focus feedback inside the visible track, while retaining the 48dp touch target.
        .drawWithCache {
            val trackHeight = 32.dp.toPx()
            val top = (size.height - trackHeight) / 2f
            val track = Path().apply {
                addRoundRect(RoundRect(Rect(0f, top, size.width, top + trackHeight), CornerRadius(trackHeight / 2f)))
            }
            onDrawWithContent { clipPath(track) { this@onDrawWithContent.drawContent() } }
        }
        .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
        .draggable(state = dragState, orientation = Orientation.Horizontal, enabled = enabled,
            onDragStarted = { drag = 0f }, onDragStopped = {
                val directedDrag = if (rtl) -drag else drag
                if (kotlin.math.abs(directedDrag) > dragThreshold) {
                    val target = directedDrag > 0f
                    if (target != checked) onCheckedChange(target)
                }
                drag = 0f
            })) {
        val alpha = if (enabled) 1f else 0.38f
        val trackHeight = 32.dp.toPx()
        val top = (size.height - trackHeight) / 2f
        val radius = CornerRadius(trackHeight / 2f)
        val base = lerp(scheme.surfaceContainerHighest, scheme.primaryContainer, progress).copy(alpha = alpha)
        val halfColor = lerp(scheme.onSurface.copy(alpha = 0.10f), scheme.primary, progress)
        val half = halfColor.copy(alpha = halfColor.alpha * alpha)
        drawRoundRect(base, Offset(0f, top), Size(size.width, trackHeight), radius)
        // Clip the accent to the first half while retaining the capsule's outer curve.
        val split = size.width / 2f
        clipRect(left = if (rtl) split else 0f, top = top, right = if (rtl) size.width else split, bottom = top + trackHeight) {
            drawRoundRect(half, Offset(0f, top), Size(size.width, trackHeight), radius)
        }
        val inset = 3.dp.toPx()
        val thumbWidth = split - inset * 2f
        val thumbHeight = trackHeight - inset * 2f
        val physicalProgress = if (rtl) 1f - progress else progress
        val x = inset + physicalProgress * split
        val y = top + inset
        drawRoundRect(scheme.surface.copy(alpha = alpha), Offset(x, y), Size(thumbWidth, thumbHeight), CornerRadius(9.dp.toPx()))
        val icon = lerp(scheme.onSurfaceVariant, scheme.primary, progress).copy(alpha = alpha)
        val cx = x + thumbWidth / 2f; val cy = y + thumbHeight / 2f
        val stroke = 2.dp.toPx()
        if (checked) {
            val path = Path().apply {
                moveTo(cx - 5.dp.toPx(), cy); lineTo(cx - 1.5.dp.toPx(), cy + 3.5.dp.toPx()); lineTo(cx + 5.dp.toPx(), cy - 3.5.dp.toPx())
            }
            drawPath(path, icon, style = Stroke(width = stroke, cap = StrokeCap.Round))
        } else drawLine(icon, Offset(cx - 4.dp.toPx(), cy), Offset(cx + 4.dp.toPx(), cy), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
