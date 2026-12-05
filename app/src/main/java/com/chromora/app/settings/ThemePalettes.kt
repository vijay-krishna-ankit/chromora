package com.chromora.app.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

internal fun colorContrast(a: Color, b: Color): Float {
    val first = a.luminance(); val second = b.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}

/** Strengthens tonal buttons while preserving readable foregrounds in light and dark themes. */
internal fun improveTonalButtons(scheme: ColorScheme): ColorScheme {
    if (colorContrast(scheme.secondaryContainer, scheme.surface) >= 1.6f &&
        colorContrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f) return scheme
    for (step in 2..9) {
        val candidate = lerp(scheme.surface, scheme.secondary, step / 10f)
        val content = if (candidate.luminance() > 0.179f) Color(0xFF111111) else Color.White
        if (colorContrast(candidate, scheme.surface) >= 1.6f && colorContrast(content, candidate) >= 4.5f)
            return scheme.copy(secondaryContainer = candidate, onSecondaryContainer = content)
    }
    return scheme.copy(secondaryContainer = scheme.primary, onSecondaryContainer = scheme.onPrimary)
}

internal fun navigationSelectionColors(scheme: ColorScheme): Pair<Color, Color> {
    if (colorContrast(scheme.secondaryContainer, scheme.surfaceContainerHigh) >= 3f &&
        colorContrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
        return scheme.secondaryContainer to scheme.onSecondaryContainer
    if (colorContrast(scheme.primary, scheme.surfaceContainerHigh) >= 3f && colorContrast(scheme.onPrimary, scheme.primary) >= 4.5f)
        return scheme.primary to scheme.onPrimary
    return if (scheme.surfaceContainerHigh.luminance() > 0.179f) Color(0xFF202124) to Color.White else Color(0xFFF1F1F1) to Color(0xFF151515)
}

private data class Palette(val light: Color, val dark: Color, val secondaryLight: Color, val secondaryDark: Color,
    val lightSurface: Color, val darkSurface: Color, val tertiaryLight: Color = secondaryLight, val tertiaryDark: Color = secondaryDark)

private val presets = mapOf(
    "Aurora" to Palette(Color(0xFF5740A3), Color(0xFFD0C0FF), Color(0xFF006D72), Color(0xFF82D5D0), Color(0xFFFBF8FF), Color(0xFF16121E), Color(0xFF9A3967), Color(0xFFFFADD0)),
    "Forest" to Palette(Color(0xFF176B48), Color(0xFF8ED9AB), Color(0xFF53633B), Color(0xFFB8CD96), Color(0xFFF5FBF3), Color(0xFF101B14), Color(0xFF7E5635), Color(0xFFEABF96)),
    "Ocean" to Palette(Color(0xFF00658B), Color(0xFF8BD1F5), Color(0xFF006B68), Color(0xFF80D5CB), Color(0xFFF3FAFD), Color(0xFF0B1921), Color(0xFF4D5C9A), Color(0xFFBBC6FF)),
    "Sunset" to Palette(Color(0xFF9E3F26), Color(0xFFFFB59E), Color(0xFF8B4C63), Color(0xFFFFB0C6), Color(0xFFFFF8F3), Color(0xFF21130F), Color(0xFF795A00), Color(0xFFE9C36C)),
    "Midnight" to Palette(Color(0xFF364B9D), Color(0xFFBAC3FF), Color(0xFF4F5980), Color(0xFFC1C7F2), Color(0xFFF7F8FF), Color(0xFF101428), Color(0xFF74539B), Color(0xFFDDB9FF)),
    "Minimal" to Palette(Color(0xFF4F6267), Color(0xFFB1CBD0), Color(0xFF58655F), Color(0xFFBECFC2), Color(0xFFF8FAF8), Color(0xFF151B1A), Color(0xFF6C5E53), Color(0xFFD9C3B1)),
    "Monochrome" to Palette(Color(0xFF505050), Color(0xFFC8C8C8), Color(0xFF5C5C5C), Color(0xFFC7C7C7), Color(0xFFFAFAFA), Color(0xFF151515), Color(0xFF626262), Color(0xFFCBCBCB)),
    "Cyberpunk" to Palette(Color(0xFF252900), Color(0xFFFCEE0A), Color(0xFF005F70), Color(0xFF63DDE7), Color(0xFFFFFBEE), Color(0xFF090D13), Color(0xFF9E165C), Color(0xFFFF75A8))
)

/** The swatches preview the preset rather than inheriting the currently selected theme. */
internal fun paletteSwatches(name: String, customHue: Int): Pair<Color, Color> = when (name) {
    "System" -> Color(0xFF7A83B5) to Color(0xFF9AB6A7)
    "Custom" -> Color.hsv(customHue.toFloat(), 0.78f, 0.7f) to Color.hsv(customHue.toFloat(), 0.36f, 0.9f)
    "Cyberpunk" -> Color(0xFFFCEE0A) to Color(0xFF00D5E6)
    else -> presets[name]?.let { it.light to it.secondaryLight } ?: (Color(0xFF5740A3) to Color(0xFF006D72))
}

internal fun presetColorScheme(name: String, dark: Boolean, customHue: Int): ColorScheme {
    val p = if (name == "Custom") {
        Palette(Color.hsv(customHue.toFloat(), 0.78f, 0.42f), Color.hsv(customHue.toFloat(), 0.32f, 0.95f),
            Color.hsv(((customHue + 35) % 360).toFloat(), 0.6f, 0.4f), Color.hsv(((customHue + 35) % 360).toFloat(), 0.3f, 0.9f),
            Color(0xFFFBF8FF), Color(0xFF18151B))
    } else presets[name] ?: presets.getValue("Aurora")
    val surface = if (dark) p.darkSurface else p.lightSurface
    val onSurface = if (dark) Color(0xFFF0EDEF) else Color(0xFF1A1B1B)
    val primary = if (dark) p.dark else p.light
    val secondary = if (dark) p.secondaryDark else p.secondaryLight
    val tertiary = if (dark) p.tertiaryDark else p.tertiaryLight
    fun onAccent(c: Color) = if (c.luminance() > 0.179f) Color(0xFF111111) else Color.White
    fun container(c: Color) = lerp(surface, c, if (dark) 0.23f else 0.13f)
    val cyberpunk = name == "Cyberpunk"
    val secondaryContainer = if (cyberpunk) Color(0xFFFCEE0A) else container(secondary)
    val onSecondaryContainer = if (cyberpunk) Color(0xFF181A00) else onSurface
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary, onPrimary = onAccent(primary), primaryContainer = container(primary), onPrimaryContainer = onSurface,
        secondary = secondary, onSecondary = onAccent(secondary), secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary, onTertiary = onAccent(tertiary), tertiaryContainer = container(tertiary), onTertiaryContainer = onSurface,
        background = surface, onBackground = onSurface, surface = surface, onSurface = onSurface, surfaceTint = if (cyberpunk && dark) Color.Transparent else primary,
        inverseSurface = onSurface, inverseOnSurface = surface, inversePrimary = if (dark) p.light else p.dark,
        surfaceVariant = if (cyberpunk && dark) Color(0xFF1A2831) else container(secondary), onSurfaceVariant = if (dark) Color(0xFFCFD1D1) else Color(0xFF414747),
        surfaceContainerLowest = lerp(surface, if (dark) Color.Black else Color.White, 0.2f),
        surfaceContainerLow = lerp(surface, if (dark) Color.White else Color.Black, if (dark) 0.025f else 0.02f),
        surfaceContainer = if (cyberpunk && dark) Color(0xFF111922) else lerp(surface, if (dark) Color.White else Color.Black, if (dark) 0.05f else 0.04f),
        surfaceContainerHigh = if (cyberpunk && dark) Color(0xFF1C2630) else lerp(surface, if (dark) Color.White else Color.Black, if (dark) 0.09f else 0.07f),
        surfaceContainerHighest = if (cyberpunk && dark) Color(0xFF293640) else lerp(surface, if (dark) Color.White else Color.Black, if (dark) 0.13f else 0.10f),
        outline = if (dark) Color(0xFF969A99) else Color(0xFF737978), outlineVariant = if (dark) Color(0xFF474D4B) else Color(0xFFC2C9C5)
    )
}
