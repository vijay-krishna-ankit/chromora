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
internal fun dockGlassStyle(scheme: ColorScheme, hasBackdrop: Boolean = false, frosted: Boolean = false, solid: Boolean = false): DockGlassStyle {
    if (solid) {
        val surface = scheme.surfaceContainerHigh.copy(alpha = 1f)
        val foreground = if (colorContrast(scheme.onSurface, surface) >= 4.5f) scheme.onSurface
            else if (surface.luminance() > 0.179f) Color.Black else Color.White
        val selected = themedDockSelection(scheme, listOf(surface)) ?: navigationSelectionColors(scheme)
        return DockGlassStyle(List(3) { surface }, foreground, scheme.outlineVariant, selected.first, selected.second)
    }
    val base = lerp(scheme.surfaceContainerHigh, scheme.primary, 0.035f)
    val opaqueStops = listOf(lerp(base, Color.White, 0.06f), base, lerp(base, Color.Black, 0.04f))
    if (hasBackdrop && !frosted) {
        val dark = base.luminance() < 0.179f
        val foreground = if (dark) Color.White else Color(0xFF30323A)
        val outline = if (dark) Color.Black else null
        val selected = themedDockSelection(scheme, emptyList()) ?: navigationSelectionColors(scheme)
        return DockGlassStyle(
            listOf(opaqueStops[0].copy(alpha = 0.20f), base.copy(alpha = 0.14f), opaqueStops[2].copy(alpha = 0.20f)),
            foreground, scheme.onSurface.copy(alpha = 0.30f), selected.first, selected.second, outline
        )
    }
    val candidates = listOf(scheme.onSurface, Color.Black, Color.White).distinct()
    val opacitySteps = if (hasBackdrop) listOf(0.72f, 0.78f, 0.82f, 0.86f, 0.90f, 0.94f, 0.97f, 1f)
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
