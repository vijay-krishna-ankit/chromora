package com.chromora.app.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

/** Animate accent surfaces while choosing a readable foreground at every frame. */
@Composable
internal fun animatedThemeAccents(target: ColorScheme, enabled: Boolean): ColorScheme {
    val duration = if (enabled) 200 else 0
    val primary by animateColorAsState(target.primary, tween(duration), label = "theme primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, tween(duration), label = "theme primary container")
    val secondary by animateColorAsState(target.secondary, tween(duration), label = "theme secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, tween(duration), label = "theme secondary container")
    val tertiary by animateColorAsState(target.tertiary, tween(duration), label = "theme tertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, tween(duration), label = "theme tertiary container")
    if (!enabled) return target
    fun foreground(preferred: Color, background: Color): Color =
        if (colorContrast(preferred, background) >= 4.5f) preferred
        else if (colorContrast(Color.Black, background) >= colorContrast(Color.White, background)) Color.Black else Color.White
    return target.copy(
        primary = primary, onPrimary = foreground(target.onPrimary, primary),
        primaryContainer = primaryContainer, onPrimaryContainer = foreground(target.onPrimaryContainer, primaryContainer),
        secondary = secondary, onSecondary = foreground(target.onSecondary, secondary),
        secondaryContainer = secondaryContainer, onSecondaryContainer = foreground(target.onSecondaryContainer, secondaryContainer),
        tertiary = tertiary, onTertiary = foreground(target.onTertiary, tertiary),
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = foreground(target.onTertiaryContainer, tertiaryContainer)
    )
}
