package com.chromora.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.chromora.app.settings.colorContrast
import com.chromora.app.settings.navigationSelectionColors

internal data class DockGlassStyle(
    val stops: List<Color>,
    val foreground: Color,
    val border: Color,
    val selection: Color,
    val selectionForeground: Color,
    val iconOutline: Color? = null
)

/** Theme-tinted translucent glass; opacity increases when arbitrary imagery would reduce contrast. */
internal fun dockGlassStyle(scheme: ColorScheme, hasBackdrop: Boolean = false, frosted: Boolean = false, solid: Boolean = false, tint: Int? = null): DockGlassStyle {
    if (solid) {
        val surface = scheme.surfaceContainerHigh.copy(alpha = 1f)
        val foreground = if (colorContrast(scheme.onSurface, surface) >= 4.5f) scheme.onSurface
            else if (surface.luminance() > 0.179f) Color.Black else Color.White
        val selected = themedDockSelection(scheme, listOf(surface)) ?: navigationSelectionColors(scheme)
        return DockGlassStyle(List(3) { surface }, foreground, scheme.outlineVariant, selected.first, selected.second)
    }
    val base = lerp(scheme.surfaceContainerHigh, scheme.primary, 0.035f)
    val opaqueStops = listOf(lerp(base, Color.White, 0.06f), base, lerp(base, Color.Black, 0.04f))
    if (tint != null) {
        // The middle of the control preserves the previous theme-specific default.
        val value = tint.coerceIn(0, 100)
        val defaultAlpha = dockGlassStyle(scheme, hasBackdrop, frosted, solid = false, tint = null).stops.first().alpha
        val alpha = if (value <= 60) defaultAlpha * value / 60f else defaultAlpha + (1f - defaultAlpha) * (value - 60) / 40f
        val stops = opaqueStops.map { it.copy(alpha = alpha) }
        val candidates = listOf(scheme.onSurface, Color.Black, Color.White).distinct()
        val readable = candidates.firstOrNull { minimumDockContrast(it, stops) >= 4.5f }
        val foreground = readable ?: if (base.luminance() < 0.179f) Color.White else Color.Black
        val outline = if (readable != null) null else if (foreground == Color.White) Color.Black else Color.White
        val selected = themedDockSelection(scheme, stops) ?: themedDockSelection(scheme, emptyList()) ?: navigationSelectionColors(scheme)
        return DockGlassStyle(stops, foreground, scheme.onSurface.copy(alpha = 0.24f), selected.first, selected.second, outline)
    }
    val candidates = listOf(scheme.onSurface, Color.Black, Color.White).distinct()
    val opacitySteps = if (hasBackdrop) listOf(0.60f, 0.64f, 0.68f, 0.72f, 0.78f, 0.82f, 0.86f, 0.90f, 0.94f, 0.97f, 1f)
        else listOf(0.90f, 0.94f, 0.97f, 1f)
    for (alpha in opacitySteps) {
        val stops = opaqueStops.map { it.copy(alpha = alpha) }
        val foreground = candidates.firstOrNull { minimumDockContrast(it, stops) >= 4.5f } ?: continue
        val selected = themedDockSelection(scheme, stops) ?: continue
        return DockGlassStyle(stops, foreground, scheme.onSurface.copy(alpha = 0.24f), selected.first, selected.second)
    }
    val dark = base.luminance() < 0.179f
    val surface = if (dark) Color.Black else Color.White
    val foreground = if (dark) Color.White else Color.Black
    return DockGlassStyle(List(3) { surface }, foreground, foreground.copy(alpha = 0.24f), foreground, surface)
}

/** Preserve the theme's accent hue while finding a readable icon and a distinct dock fill. */
private fun themedDockSelection(scheme: ColorScheme, dockStops: List<Color>): Pair<Color, Color>? {
    val accent = scheme.primary.copy(alpha = 1f)
    val candidates = listOf(accent) + (1..10).flatMap { step ->
        val amount = step / 10f
        listOf(lerp(accent, Color.Black, amount), lerp(accent, Color.White, amount))
    }
    for (fill in candidates) {
        if (dockStops.isNotEmpty() && minimumDockContrast(fill, dockStops) < 3f) continue
        val foreground = listOf(scheme.onPrimary, Color.White, Color.Black)
            .firstOrNull { colorContrast(it, fill) >= 4.5f }
        if (foreground != null) return fill to foreground
    }
    return null
}

/** Worst contrast against any tone between black and white behind the translucent stops. */
internal fun minimumDockContrast(foreground: Color, stops: List<Color>): Float {
    val backgrounds = stops.flatMap { listOf(it.compositeOver(Color.Black), it.compositeOver(Color.White)) }
    val low = backgrounds.minOf { it.luminance() }
    val high = backgrounds.maxOf { it.luminance() }
    val light = foreground.luminance()
    if (light in low..high) return 1f
    return backgrounds.minOf { colorContrast(foreground, it) }
}
