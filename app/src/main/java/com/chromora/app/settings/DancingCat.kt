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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs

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
        val bounce = if (animate) -(1f - abs(angle) / 8f) * s * .025f else 0f
        translate(top = bounce) {
        rotate(angle, center) {
            val fur = Color(0xFFF2A247)
            val dark = Color(0xFF603A2C)
            val cream = Color(0xFFFFE4BB)
            val pink = Color(0xFFE8867C)
            val tail = Path().apply {
                moveTo(center.x + s * .15f, center.y + s * .31f)
                cubicTo(center.x + s * .45f, center.y + s * .43f, center.x + s * .43f, center.y + s * .05f, center.x + s * .34f, center.y + s * .08f)
            }
            drawPath(tail, fur, style = Stroke(width = s * .095f, cap = StrokeCap.Round))
            drawOval(fur, topLeft = Offset(center.x - s * .19f, center.y + s * .05f), size = Size(s * .38f, s * .36f))
            drawOval(cream, topLeft = Offset(center.x - s * .105f, center.y + s * .16f), size = Size(s * .21f, s * .21f))
            fun ear(left: Boolean, inner: Boolean): Path {
                val sign = if (left) -1f else 1f
                return Path().apply {
                    if (inner) {
                        moveTo(center.x + sign * s * .18f, center.y - s * .22f)
                        lineTo(center.x + sign * s * .19f, center.y - s * .36f)
                        lineTo(center.x + sign * s * .075f, center.y - s * .25f)
                    } else {
                        moveTo(center.x + sign * s * .25f, center.y - s * .15f)
                        lineTo(center.x + sign * s * .23f, center.y - s * .43f)
                        lineTo(center.x + sign * s * .03f, center.y - s * .27f)
                    }
                    close()
                }
            }
            drawPath(ear(true, false), fur)
            drawPath(ear(false, false), fur)
            drawPath(ear(true, true), pink)
            drawPath(ear(false, true), pink)
            drawOval(fur, topLeft = Offset(center.x - s * .255f, center.y - s * .275f), size = Size(s * .51f, s * .37f))
            drawCircle(dark, s * .019f, Offset(center.x - s * .10f, center.y - s * .11f))
            drawCircle(dark, s * .019f, Offset(center.x + s * .10f, center.y - s * .11f))
            drawOval(cream, topLeft = Offset(center.x - s * .085f, center.y - s * .065f), size = Size(s * .17f, s * .10f))
            val nose = Path().apply {
                moveTo(center.x - s * .028f, center.y - s * .055f)
                lineTo(center.x + s * .028f, center.y - s * .055f)
                lineTo(center.x, center.y - s * .022f)
                close()
            }
            drawPath(nose, pink)
            for (sign in listOf(-1f, 1f)) {
                for (dy in listOf(-.015f, .025f)) {
                    drawLine(dark, Offset(center.x + sign * s * .12f, center.y + s * dy), Offset(center.x + sign * s * .30f, center.y + s * (dy - .015f)), strokeWidth = s * .01f, cap = StrokeCap.Round)
                }
                val pawLift = if (animate) sign * (angle / 8f) * s * .045f else 0f
                drawCircle(fur, s * .065f, Offset(center.x + sign * s * .22f, center.y + s * .10f + pawLift))
                drawOval(fur, topLeft = Offset(center.x + sign * s * .10f - s * .065f, center.y + s * .35f), size = Size(s * .13f, s * .075f))
            }
        }
        }
    }
}
