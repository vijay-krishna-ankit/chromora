package com.chromora.app

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun showStartupSplash(page: Int, error: String?, timedOut: Boolean): Boolean = page == 0 && error == null && !timedOut

@Composable
internal fun ChromoraSplash(animate: Boolean, selectedIcon: Int) {
    val background = chromoraIconBackground(selectedIcon)
    Box(Modifier.fillMaxSize().background(background).semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) {
        val iconTexture = when (selectedIcon) {
            2 -> R.drawable.ic_chromora_cyberpunk_launcher_background
            3 -> R.drawable.ic_chromora_aurora_sky
            7 -> R.drawable.ic_chromora_retro_paper
            else -> null
        }
        if (iconTexture != null) {
            Image(painterResource(iconTexture), contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ChromoraBrandMark(selectedIcon, Modifier.size(144.dp))
            Spacer(Modifier.height(6.dp))
            Text("CHROMORA", color = chromoraIconForeground(selectedIcon), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Spacer(Modifier.height(28.dp))
            ChromoraLoadingBar(animate, iconTheme = selectedIcon)
            Spacer(Modifier.height(12.dp))
            Text("Loading wallpapers…", color = chromoraIconForeground(selectedIcon), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun ChromoraBrandMark(icon: Int, modifier: Modifier = Modifier, standalone: Boolean = false) {
    val resource = if (standalone && icon == 8) R.drawable.chromora_cosmic_mark else if (standalone && icon == 11) R.drawable.chromora_stained_glass_mark else chromoraIconMark(icon)
    Image(painterResource(resource), contentDescription = null, modifier = modifier)
}

internal fun chromoraIconMark(icon: Int): Int = when (icon) {
    0 -> R.drawable.chromora_mark_default
    2 -> R.drawable.chromora_mark_cyberpunk_v2
    3 -> R.drawable.chromora_mark_aurora_v2
    7 -> R.drawable.chromora_mark_retro_v2
    8 -> R.drawable.chromora_cosmic
    11 -> R.drawable.chromora_stained_glass
    10 -> R.drawable.chromora_mark_pastel_v2
    else -> R.drawable.chromora_mark_spectrum_v2
}

internal fun chromoraIconBackground(icon: Int): Color = when (icon) {
    1 -> Color(0xFF26366F)
    2 -> Color(0xFF080913)
    3 -> Color(0xFF071D3A)
    7 -> Color(0xFFF2E2BF)
    8 -> Color(0xFF10071F)
    11 -> Color(0xFF0B1420)
    10 -> Color(0xFFFFF0E5)
    else -> Color(0xFFFFF4DF)
}

internal fun chromoraIconForeground(icon: Int): Color = when (icon) {
    1, 2, 3, 8, 11 -> Color(0xFFF5F4FF)
    7 -> Color(0xFF392D1C)
    else -> Color(0xFF211C18)
}

@Composable
internal fun ChromoraLoadingBar(animate: Boolean, modifier: Modifier = Modifier, iconTheme: Int = 1) {
    val baseColors = when (iconTheme) {
        2 -> listOf(Color(0xFF00F4EC), Color(0xFFAB42FF), Color(0xFFFFE822), Color(0xFFFF714D), Color(0xFFFF3BAF))
        3 -> listOf(Color(0xFF16D8D1), Color(0xFF4FE29C), Color(0xFFB4DF69), Color(0xFF8876EE), Color(0xFFD063F0))
        7 -> listOf(Color(0xFF2787BB), Color(0xFF3F9860), Color(0xFFD6B842), Color(0xFFDF8834), Color(0xFFBA3E31))
        8 -> listOf(Color(0xFF72E7FF), Color(0xFF5487FF), Color(0xFFAD73FF), Color(0xFFFF71DB), Color(0xFFE6BCFF))
        11 -> listOf(Color(0xFF36D5F5), Color(0xFF13BEA4), Color(0xFFA9D832), Color(0xFFFFC43D), Color(0xFFF1532C))
        10 -> listOf(Color(0xFF8EC8F5), Color(0xFF95DEBF), Color(0xFFF2D79A), Color(0xFFEDB8AE), Color(0xFFCEAEEF))
        else -> listOf(Color(0xFF0489D1), Color(0xFF36AD50), Color(0xFFF8C400), Color(0xFFF28A00), Color(0xFFE64128))
    }
    val phase = if (animate && ValueAnimator.areAnimatorsEnabled()) {
        val transition = rememberInfiniteTransition(label = "splash color movement")
        val movement by transition.animateFloat(initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(when (iconTheme) { 2 -> 1200; 3 -> 2400; 7 -> 2000; 8 -> 2200; 10 -> 1800; else -> 1400 }, easing = LinearEasing), RepeatMode.Restart), label = "loading")
        movement
    } else 0.5f
    Canvas(modifier.width(148.dp).height(if (iconTheme == 0) 6.dp else 26.dp).semantics { contentDescription = "Loading" }) {
        if (iconTheme != 0) {
            drawThemedLoading(iconTheme, phase, baseColors)
            return@Canvas
        }
        val track = Color(0xFF8B7D72).copy(alpha = 0.2f)
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val length = size.width * 0.45f
        val start = (size.width + length) * phase - length
        drawRoundRect(brush = Brush.linearGradient(baseColors, start = Offset(start, 0f), end = Offset(start + length, 0f)),
            topLeft = Offset(start.coerceAtLeast(0f), 0f), size = Size((start + length).coerceAtMost(size.width) - start.coerceAtLeast(0f), size.height),
            cornerRadius = CornerRadius(size.height / 2))
    }
}

/** Each launcher style has a distinct silhouette and a seamless repeating motion. */
private fun DrawScope.drawThemedLoading(theme: Int, phase: Float, colors: List<Color>) {
    val w = size.width
    val h = size.height
    val t = phase * 2f * PI.toFloat()
    fun wave(offset: Float) = (sin(t + offset) + 1f) / 2f
    when (theme) {
        2 -> { // C7: neon frame, circuitry and a scanning signal.
            val cx = w / 2f
            val cy = h / 2f
            val frame = Path().apply {
                moveTo(cx - h * 0.30f, cy - h * 0.43f)
                lineTo(cx + h * 0.25f, cy - h * 0.43f)
                lineTo(cx + h * 0.43f, cy - h * 0.25f)
                lineTo(cx + h * 0.43f, cy + h * 0.25f)
                lineTo(cx + h * 0.25f, cy + h * 0.43f)
                lineTo(cx - h * 0.25f, cy + h * 0.43f)
                lineTo(cx - h * 0.43f, cy + h * 0.25f)
                lineTo(cx - h * 0.43f, cy - h * 0.25f)
                close()
            }
            drawPath(frame, colors[4], style = Stroke(width = h * 0.07f))
            val scan = wave(0f)
            drawLine(colors[0].copy(alpha = 0.32f), Offset(w * 0.10f, cy), Offset(cx - h * 0.43f, cy), h * 0.055f)
            drawLine(colors[0].copy(alpha = 0.32f), Offset(cx + h * 0.43f, cy), Offset(w * 0.90f, cy), h * 0.055f)
            val leftPulse = w * 0.10f + (cx - h * 0.43f - w * 0.10f) * scan
            val rightPulse = w * 0.90f - (w * 0.90f - cx - h * 0.43f) * scan
            drawCircle(colors[0], h * 0.085f, Offset(leftPulse, cy))
            drawCircle(colors[0], h * 0.085f, Offset(rightPulse, cy))
            drawLine(colors[2], Offset(cx - h * 0.16f, cy - h * 0.48f), Offset(cx + h * 0.16f, cy - h * 0.48f), h * 0.09f)
            drawLine(colors[2], Offset(cx - h * 0.16f, cy + h * 0.48f), Offset(cx + h * 0.16f, cy + h * 0.48f), h * 0.09f)
            val scanY = cy - h * 0.23f + scan * h * 0.46f
            drawLine(colors[4].copy(alpha = 0.3f), Offset(cx - h * 0.23f, scanY), Offset(cx + h * 0.23f, scanY), h * 0.16f)
            drawLine(colors[0], Offset(cx - h * 0.23f, scanY), Offset(cx + h * 0.23f, scanY), h * 0.045f)
        }
        3 -> { // Aurora: three flowing ribbons.
            colors.take(3).forEachIndexed { index, color ->
                val path = Path()
                for (step in 0..40) {
                    val x = w * (0.12f + 0.76f * step / 40f)
                    val y = h * (0.32f + index * 0.18f) + sin(t + step * 0.16f + index * 0.8f) * h * 0.12f
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color.copy(alpha = 0.85f), style = Stroke(width = h * 0.1f, cap = StrokeCap.Round))
            }
        }
        7 -> { // Retro: a pair of spinning cassette reels.
            val ink = Color(0xFF805137)
            val radius = h * 0.32f
            val centers = listOf(Offset(w * 0.39f, h / 2), Offset(w * 0.61f, h / 2))
            drawLine(ink.copy(alpha = 0.45f), Offset(centers[0].x, h * 0.82f), Offset(centers[1].x, h * 0.82f), h * 0.08f)
            centers.forEachIndexed { index, center ->
                drawCircle(ink, radius, center, style = Stroke(width = h * 0.07f))
                for (spoke in 0..2) {
                    val angle = t + spoke * 2f * PI.toFloat() / 3f
                    drawCircle(colors[(spoke + index) % colors.size], h * 0.09f,
                        center + Offset(cos(angle) * radius * 0.57f, sin(angle) * radius * 0.57f))
                }
                drawCircle(ink, h * 0.07f, center)
            }
        }
        8 -> { // Cosmic: stars orbit a softly pulsing nebula.
            val center = Offset(w / 2f, h / 2f)
            drawOval(colors[4].copy(alpha = 0.38f), Offset(w * 0.34f, h * 0.22f), Size(w * 0.32f, h * 0.56f), style = Stroke(width = h * 0.045f))
            drawCircle(colors[2].copy(alpha = 0.18f + wave(0f) * 0.12f), h * 0.30f, center)
            drawCircle(colors[3].copy(alpha = 0.65f + wave(1f) * 0.25f), h * 0.13f, center)
            for (index in 0..1) {
                val angle = t + index * PI.toFloat()
                val point = center + Offset(cos(angle) * w * 0.16f, sin(angle) * h * 0.28f)
                drawCircle(colors[index], h * 0.075f, point)
                drawCircle(Color.White.copy(alpha = 0.8f), h * 0.028f, point)
            }
        }
        11 -> { // Stained glass: light moves through five colored panes.
            colors.forEachIndexed { index, color ->
                val x = w * (0.3f + index * 0.1f)
                val brightness = 0.45f + wave(-index * 0.75f) * 0.55f
                val pane = Path().apply { moveTo(x, h * 0.14f); lineTo(x + h * 0.16f, h * 0.5f); lineTo(x, h * 0.86f); lineTo(x - h * 0.16f, h * 0.5f); close() }
                drawPath(pane, color.copy(alpha = brightness))
                drawPath(pane, Color(0xFFFFDB86), style = Stroke(width = h * 0.035f))
            }
        }
        10 -> { // Pastel: soft bubbles rise and fall in sequence.
            colors.forEachIndexed { index, color ->
                val lift = wave(-index * 1.05f)
                val center = Offset(w * (0.3f + index * 0.1f), h * (0.7f - lift * 0.42f))
                drawCircle(color, h * (0.11f + lift * 0.04f), center)
                drawCircle(Color.White.copy(alpha = 0.55f), h * 0.035f, center + Offset(-h * 0.035f, -h * 0.04f))
            }
        }
        else -> { // Spectrum: a five-column color equalizer.
            colors.forEachIndexed { index, color ->
                val barHeight = h * (0.22f + 0.55f * wave(-index * 0.9f))
                val barWidth = h * 0.20f
                drawRoundRect(color, Offset(w * (0.34f + index * 0.08f) - barWidth / 2f, h - barHeight), Size(barWidth, barHeight), CornerRadius(barWidth / 2f))
            }
        }
    }
}
