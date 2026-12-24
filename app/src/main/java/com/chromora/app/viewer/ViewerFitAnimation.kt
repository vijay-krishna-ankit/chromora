package com.chromora.app.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween

internal data class ViewerTransform(val scale: Float, val panX: Float, val panY: Float)

/** Cancellation leaves the last displayed transform intact for the next gesture. */
internal suspend fun animateViewerFit(start: ViewerTransform, target: ViewerTransform, update: (ViewerTransform) -> Unit) {
    Animatable(0f).animateTo(1f, tween(280, easing = FastOutSlowInEasing)) {
        update(ViewerTransform(
            scale = start.scale + (target.scale - start.scale) * value,
            panX = start.panX + (target.panX - start.panX) * value,
            panY = start.panY + (target.panY - start.panY) * value
        ))
    }
}
