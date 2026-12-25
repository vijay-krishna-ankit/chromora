package com.chromora.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private class SelectionTarget(var bounds: Rect, var motionEnabled: Boolean)

@Composable
internal fun LiquidDockSelection(bounds: Rect, color: Color, contentColor: Color, idleMotion: Float,
    idleSecondary: Float, motionEnabled: Boolean) {
    val left = remember { Animatable(bounds.left) }
    val right = remember { Animatable(bounds.right) }
    val target = remember { SelectionTarget(bounds, motionEnabled) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    SideEffect {
        if (target.bounds != bounds || target.motionEnabled != motionEnabled) {
            target.bounds = bounds
            target.motionEnabled = motionEnabled
            // Choose roles from the current position, including during a reversal.
            val movingRight = bounds.center.x >= (left.value + right.value) / 2f
            val leading = spring<Float>(dampingRatio = 0.68f, stiffness = 850f)
            val trailing = spring<Float>(dampingRatio = 0.62f, stiffness = 420f)
            // New Animatable requests interrupt their predecessors and inherit their live velocity.
            scope.launch { if (motionEnabled) left.animateTo(bounds.left, if (movingRight) trailing else leading) else left.snapTo(bounds.left) }
            scope.launch { if (motionEnabled) right.animateTo(bounds.right, if (movingRight) leading else trailing) else right.snapTo(bounds.right) }
        }
    }
    val leftEdge = if (motionEnabled) left.value else bounds.left
    val rightEdge = if (motionEnabled) right.value else bounds.right
    val rawWidth = (rightEdge - leftEdge).coerceAtLeast(1f)
    val width = rawWidth.coerceAtMost(bounds.width * 1.22f)
    val lensLeft = (leftEdge + rightEdge - width) / 2f
    val deformation = (width - bounds.width) / bounds.height.coerceAtLeast(1f)
    val stretch = deformation.coerceIn(0f, 1f)
    val compression = (-deformation).coerceIn(0f, 0.5f)
    val squeeze by animateFloatAsState(
        targetValue = if (motionEnabled) 0.09f * stretch + 0.10f * compression else 0f,
        animationSpec = if (motionEnabled) spring(dampingRatio = 0.55f, stiffness = 260f) else tween(0),
        label = "liquid selection recovery"
    )
    // Smooth the rebound through zero without making the droplet exceed the dock's height.
    val roundedSqueeze = if (motionEnabled) {
        (0.14f * stretch + 0.08f * compression + sqrt(squeeze * squeeze + 0.0004f) - 0.02f).coerceIn(0f, 0.24f)
    } else 0f
    val height = bounds.height * (1f - roundedSqueeze)
    val top = bounds.center.y - height / 2f
    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.align(AbsoluteAlignment.TopLeft).graphicsLayer { translationX = lensLeft; translationY = top }
                .width(with(density) { width.toDp() }).height(with(density) { height.toDp() })
                .testTag("navigation_highlight").semantics { this[blobIdleMotionKey] = idleMotion },
            shape = CircleShape, color = color, border = BorderStroke(0.75.dp, contentColor.copy(alpha = 0.16f))
        ) {

        }
    }
}
