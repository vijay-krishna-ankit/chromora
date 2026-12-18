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
        val selected = navigationSelectionColors(scheme)
        return DockGlassStyle(List(3) { surface }, foreground, scheme.outlineVariant, selected.first, selected.second)
    }
    val base = lerp(scheme.surfaceContainerHigh, scheme.primary, 0.035f)
    val opaqueStops = listOf(lerp(base, Color.White, 0.06f), base, lerp(base, Color.Black, 0.04f))
    if (hasBackdrop && !frosted) {
        val dark = base.luminance() < 0.179f
        val foreground = if (dark) Color.White else Color(0xFF30323A)
        val outline = if (dark) Color.Black else null
        val selected = if (colorContrast(scheme.primary, scheme.onPrimary) >= 4.5f) scheme.primary to scheme.onPrimary
            else navigationSelectionColors(scheme)
        return DockGlassStyle(
            listOf(opaqueStops[0].copy(alpha = 0.20f), base.copy(alpha = 0.14f), opaqueStops[2].copy(alpha = 0.20f)),
            foreground, scheme.onSurface.copy(alpha = 0.30f), selected.first, selected.second, outline
        )
    }
    val candidates = listOf(scheme.onSurface, Color.Black, Color.White).distinct()
    val selectionOptions = listOf(navigationSelectionColors(scheme.copy(surfaceContainerHigh = base)),
        Color(0xFF171717) to Color.White, Color(0xFFF7F7F7) to Color(0xFF111111))
    val opacitySteps = if (hasBackdrop) listOf(0.72f, 0.78f, 0.82f, 0.86f, 0.90f, 0.94f, 0.97f, 1f)
        else listOf(0.90f, 0.94f, 0.97f, 1f)
    for (alpha in opacitySteps) {
        val stops = opaqueStops.map { it.copy(alpha = alpha) }
        val foreground = candidates.firstOrNull { minimumDockContrast(it, stops) >= 4.5f } ?: continue
        val selected = selectionOptions.firstOrNull { (background, content) ->
            colorContrast(background, content) >= 4.5f && minimumDockContrast(background, stops) >= 3f
        } ?: continue
        return DockGlassStyle(stops, foreground, scheme.onSurface.copy(alpha = 0.24f), selected.first, selected.second)
    }
    val dark = base.luminance() < 0.179f
    val surface = if (dark) Color.Black else Color.White
    val foreground = if (dark) Color.White else Color.Black
    return DockGlassStyle(List(3) { surface }, foreground, foreground.copy(alpha = 0.24f), foreground, surface)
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
