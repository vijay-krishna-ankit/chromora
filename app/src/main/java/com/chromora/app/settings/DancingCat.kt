package com.chromora.app.settings

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Original vector artwork drawn in Compose; motion follows the app's motion preference. */
@Composable
internal fun DancingCat(animate: Boolean, modifier: Modifier = Modifier) {
    val angle = if (animate) {
        val transition = rememberInfiniteTransition(label = "cat dance")
        val value by transition.animateFloat(-8f, 8f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "cat sway")
        value
    } else 0f
    Canvas(modifier.semantics { contentDescription = "Dancing cat" }) {
        val s = size.minDimension
        val center = Offset(size.width / 2, size.height / 2)
        rotate(angle, center) {
            val fur = Color(0xFFA881D2)
            val dark = Color(0xFF352541)
            drawCircle(fur, s * .27f, Offset(center.x, center.y + s * .22f))
            drawCircle(fur, s * .25f, Offset(center.x, center.y - s * .07f))
            val ears = Path().apply {
                moveTo(center.x - s * .23f, center.y - s * .18f)
                lineTo(center.x - s * .20f, center.y - s * .39f)
                lineTo(center.x - s * .04f, center.y - s * .27f)
                moveTo(center.x + s * .23f, center.y - s * .18f)
                lineTo(center.x + s * .20f, center.y - s * .39f)
                lineTo(center.x + s * .04f, center.y - s * .27f)
                close()
            }
            drawPath(ears, fur)
            drawCircle(dark, s * .018f, Offset(center.x - s * .09f, center.y - s * .07f))
            drawCircle(dark, s * .018f, Offset(center.x + s * .09f, center.y - s * .07f))
            drawCircle(Color(0xFFFFC3D3), s * .022f, Offset(center.x, center.y))
            drawCircle(fur, s * .085f, Offset(center.x - s * .25f, center.y + s * .12f))
            drawCircle(fur, s * .085f, Offset(center.x + s * .25f, center.y + s * .12f))
        }
    }
}
