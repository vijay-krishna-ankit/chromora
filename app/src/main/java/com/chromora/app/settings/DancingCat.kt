package com.chromora.app.settings

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Original cartoon character. The tap phase selects a pose; motion can be disabled independently. */
@Composable
internal fun CartoonCat(phase: Int, happy: Boolean, animate: Boolean, modifier: Modifier = Modifier) {
    val breathing = if (animate) {
        val transition = rememberInfiniteTransition(label = "cat breathing")
        val value by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(if (happy) 450 else 1400), RepeatMode.Reverse), label = "cat movement")
        value
    } else 0f
    val pawTarget = if (happy || phase == 1 || phase == 4 || phase == 6) 1f else 0f
    val paw by animateFloatAsState(pawTarget, tween(if (animate) 220 else 0), label = "cat paw")
    val facing = if (phase == 2 || phase == 5) -1f else 1f
    val awake = happy || phase == 1 || phase == 3 || phase == 4 || phase == 6
    val description = if (happy) "Happy cat" else "Sleeping cat"
    Canvas(modifier.semantics { contentDescription = description }) {
        val unit = size.minDimension / 100f
        translate(left = (size.width - unit * 100f) / 2f, top = (size.height - unit * 100f) / 2f) {
            scale(unit, pivot = Offset.Zero) {
                scale(scaleX = facing, scaleY = 1f, pivot = Offset(50f, 50f)) {
                    val ink = Color(0xFF392D3B)
                    val fur = Color(0xFFF69A43)
                    val shade = Color(0xFFDC7132)
                    val cream = Color(0xFFFFE3B5)
                    val pink = Color(0xFFEA8484)
                    fun path(vararg points: Float): Path = Path().apply {
                        moveTo(points[0], points[1]); for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1]); close()
                    }
                    fun outlined(shape: Path, color: Color) {
                        drawPath(shape, color); drawPath(shape, ink, style = Stroke(width = 2.8f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    }
                    val lift = if (happy) -breathing * 2f else -breathing * 0.7f
                    translate(top = lift) {
                        // A broad curled tail, chunky silhouette, and oversized head keep the character readable at small sizes.
                        val tail = Path().apply { moveTo(70f, 74f); cubicTo(98f, 89f, 96f, 48f, 84f, 52f); cubicTo(78f, 54f, 91f, 67f, 76f, 65f) }
                        drawPath(tail, ink, style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(tail, shade, style = Stroke(width = 6f, cap = StrokeCap.Round))
                        val body = Path().apply { moveTo(23f, 70f); cubicTo(23f, 51f, 39f, 45f, 58f, 51f); cubicTo(77f, 54f, 83f, 70f, 75f, 81f); cubicTo(67f, 90f, 29f, 90f, 23f, 80f); close() }
                        outlined(body, fur)
                        drawOval(cream, Offset(38f, 66f), Size(27f, 16f))
                        outlined(path(22f, 46f, 20f, 18f, 38f, 28f), fur)
                        outlined(path(54f, 28f, 73f, 18f, 73f, 48f), fur)
                        drawPath(path(24f, 39f, 24f, 25f, 33f, 32f), pink)
                        drawPath(path(61f, 32f, 69f, 25f, 69f, 39f), pink)
                        val face = Path().apply { moveTo(18f, 47f); cubicTo(17f, 30f, 29f, 25f, 47f, 27f); cubicTo(67f, 25f, 77f, 35f, 76f, 49f); cubicTo(75f, 65f, 63f, 71f, 46f, 70f); cubicTo(28f, 71f, 17f, 62f, 18f, 47f); close() }
                        outlined(face, fur)
                        // Forehead stripes and an oversized cream muzzle give the face personality.
                        drawLine(shade, Offset(40f, 29f), Offset(42f, 36f), 3f, cap = StrokeCap.Round)
                        drawLine(shade, Offset(49f, 28f), Offset(49f, 35f), 3f, cap = StrokeCap.Round)
                        drawLine(shade, Offset(58f, 30f), Offset(56f, 37f), 3f, cap = StrokeCap.Round)
                        drawOval(cream, Offset(34f, 50f), Size(27f, 15f))
                        if (awake) {
                            if (happy) {
                                drawArc(ink, 200f, 140f, false, Offset(26f, 38f), Size(13f, 11f), style = Stroke(2.5f, cap = StrokeCap.Round))
                                drawArc(ink, 200f, 140f, false, Offset(54f, 38f), Size(13f, 11f), style = Stroke(2.5f, cap = StrokeCap.Round))
                            } else {
                                drawOval(ink, Offset(30f, 39f), Size(7f, 10f)); drawOval(ink, Offset(58f, 39f), Size(7f, 10f))
                                drawCircle(Color.White, 1.5f, Offset(32f, 41f)); drawCircle(Color.White, 1.5f, Offset(60f, 41f))
                            }
                        } else {
                            drawArc(ink, 15f, 150f, false, Offset(27f, 39f), Size(12f, 9f), style = Stroke(2.5f, cap = StrokeCap.Round))
                            drawArc(ink, 15f, 150f, false, Offset(55f, 39f), Size(12f, 9f), style = Stroke(2.5f, cap = StrokeCap.Round))
                        }
                        drawPath(path(44f, 52f, 51f, 52f, 47.5f, 56f), ink)
                        drawLine(ink, Offset(47.5f, 56f), Offset(47.5f, 59f), 1.8f, cap = StrokeCap.Round)
                        drawArc(ink, 10f, 160f, false, Offset(39f, 55f), Size(9f, 7f), style = Stroke(1.8f, cap = StrokeCap.Round))
                        drawArc(ink, 10f, 160f, false, Offset(47f, 55f), Size(9f, 7f), style = Stroke(1.8f, cap = StrokeCap.Round))
                        for (y in listOf(53f, 58f)) {
                            drawLine(ink, Offset(32f, y), Offset(22f, y - 2f), 1.4f, cap = StrokeCap.Round)
                            drawLine(ink, Offset(63f, y), Offset(73f, y - 2f), 1.4f, cap = StrokeCap.Round)
                        }
                        val pawY = 75f - paw * (if (happy) 20f + breathing * 3f else 24f)
                        drawCircle(ink, 8.2f, Offset(73f, pawY)); drawCircle(fur, 5.8f, Offset(73f, pawY))
                        drawLine(shade, Offset(71f, pawY - 2f), Offset(71f, pawY + 1f), 1.3f, cap = StrokeCap.Round)
                        drawLine(shade, Offset(75f, pawY - 2f), Offset(75f, pawY + 1f), 1.3f, cap = StrokeCap.Round)
                        if (!awake) {
                            drawLine(ink.copy(alpha = .55f), Offset(81f, 26f), Offset(87f, 26f), 1.8f, cap = StrokeCap.Round)
                            drawLine(ink.copy(alpha = .55f), Offset(87f, 26f), Offset(81f, 33f), 1.8f, cap = StrokeCap.Round)
                            drawLine(ink.copy(alpha = .55f), Offset(81f, 33f), Offset(87f, 33f), 1.8f, cap = StrokeCap.Round)
                        }
                    }
                }
            }
        }
    }
}
