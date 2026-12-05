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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun showStartupSplash(page: Int, error: String?, timedOut: Boolean): Boolean = page == 0 && error == null && !timedOut

@Composable
internal fun ChromoraSplash(animate: Boolean, selectedIcon: Int) {
    val background = chromoraIconBackground(selectedIcon)
    Box(Modifier.fillMaxSize().background(background).semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) {
        val iconTexture = when (selectedIcon) {
            2 -> R.drawable.ic_chromora_cyberpunk_circuit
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
internal fun ChromoraBrandMark(icon: Int, modifier: Modifier = Modifier) {
    Image(painterResource(chromoraIconMark(icon)), contentDescription = null, modifier = modifier)
}

internal fun chromoraIconMark(icon: Int): Int = when (icon) {
    0 -> R.drawable.chromora_mark_default
    2 -> R.drawable.chromora_mark_cyberpunk
    3 -> R.drawable.chromora_mark_aurora
    7 -> R.drawable.chromora_mark_retro
    8 -> R.drawable.chromora_mark_holo
    10 -> R.drawable.chromora_mark_pastel
    else -> R.drawable.chromora_mark_spectrum
}

internal fun chromoraIconBackground(icon: Int): Color = when (icon) {
    1 -> Color(0xFF26366F)
    2 -> Color(0xFF080913)
    3 -> Color(0xFF071D3A)
    7 -> Color(0xFFF2E2BF)
    8 -> Color(0xFFC5A7F4)
    10 -> Color(0xFFFFF0E5)
    else -> Color(0xFFFFF4DF)
}

internal fun chromoraIconForeground(icon: Int): Color = when (icon) {
    1, 2, 3 -> Color(0xFFF5F4FF)
    7 -> Color(0xFF392D1C)
    8 -> Color(0xFF261B38)
    else -> Color(0xFF211C18)
}

@Composable
internal fun ChromoraLoadingBar(animate: Boolean, modifier: Modifier = Modifier, iconTheme: Int = 1) {
    val baseColors = when (iconTheme) {
        2 -> listOf(Color(0xFF00E5FF), Color(0xFF11D6A4), Color(0xFFD5FF00), Color(0xFFFFB000), Color(0xFFFF27A8))
        3 -> listOf(Color(0xFF16D8D1), Color(0xFF4FE29C), Color(0xFFB4DF69), Color(0xFF8876EE), Color(0xFFD063F0))
        7 -> listOf(Color(0xFF2787BB), Color(0xFF3F9860), Color(0xFFD6B842), Color(0xFFDF8834), Color(0xFFBA3E31))
        8 -> listOf(Color(0xFF57E9FF), Color(0xFF6CF2CC), Color(0xFFF5EE73), Color(0xFFF69BDB), Color(0xFF9F83FF))
        10 -> listOf(Color(0xFF8EC8F5), Color(0xFF95DEBF), Color(0xFFF2D79A), Color(0xFFEDB8AE), Color(0xFFCEAEEF))
        else -> listOf(Color(0xFF0489D1), Color(0xFF36AD50), Color(0xFFF8C400), Color(0xFFF28A00), Color(0xFFE64128))
    }
    val phase = if (animate && ValueAnimator.areAnimatorsEnabled()) {
        val transition = rememberInfiniteTransition(label = "splash color movement")
        val movement by transition.animateFloat(initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (iconTheme == 7) 1900 else 1400, easing = LinearEasing), RepeatMode.Restart), label = "loading")
        movement
    } else 0.5f
    Canvas(modifier.width(148.dp).height(if (iconTheme == 10) 10.dp else 6.dp).semantics { contentDescription = "Loading" }) {
        val track = if (iconTheme in listOf(2, 3, 9)) Color.White.copy(alpha = 0.16f) else Color(0xFF8B7D72).copy(alpha = 0.2f)
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val length = size.width * 0.45f
        when (iconTheme) {
            7 -> {
                val segmentWidth = (size.width - size.height * 4) / 5f
                baseColors.forEachIndexed { index, color ->
                    val wave = (0.25f + 0.75f * ((kotlin.math.sin((phase * 2f * Math.PI + index * 0.9f)).toFloat() + 1f) / 2f))
                    drawRoundRect(color.copy(alpha = wave), topLeft = Offset(index * (segmentWidth + size.height), 0f),
                        size = androidx.compose.ui.geometry.Size(segmentWidth, size.height), cornerRadius = CornerRadius(size.height / 2))
                }
            }
            10 -> {
                val spacing = size.width / 6f
                baseColors.forEachIndexed { index, color ->
                    val wave = (kotlin.math.sin((phase * 2f * Math.PI - index * 0.85f)).toFloat() + 1f) / 2f
                    val radius = size.height * (0.2f + 0.3f * wave)
                    drawCircle(color, radius = radius, center = Offset(spacing * (index + 1), size.height / 2f))
                }
            }
            else -> {
                val start = (size.width + length) * phase - length
                val colors = if (iconTheme == 2) listOf(baseColors[0], baseColors[4], baseColors[2]) else baseColors
                drawRoundRect(brush = Brush.linearGradient(colors, start = Offset(start, 0f), end = Offset(start + length, 0f)),
                    topLeft = Offset(start.coerceAtLeast(0f), 0f), size = androidx.compose.ui.geometry.Size((start + length).coerceAtMost(size.width) - start.coerceAtLeast(0f), size.height),
                    cornerRadius = CornerRadius(size.height / 2))
                if (iconTheme == 3 || iconTheme == 8) {
                    val glowX = size.width * (0.15f + 0.7f * phase)
                    drawCircle(baseColors[1].copy(alpha = 0.35f), size.height * 1.6f, Offset(glowX, size.height / 2f))
                }
            }
        }
    }
}
