package com.chromora.app.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePalettesTest {
    private fun contrast(a: Color, b: Color): Float {
        val l1 = a.luminance(); val l2 = b.luminance()
        return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
    }

    @Test fun presetTextAndContainersRemainReadable() {
        for (name in SettingsRepository.palettes.filter { it != "System" }) for (dark in listOf(false, true)) {
            val scheme = presetColorScheme(name, dark, 260)
            val pairs = listOf(scheme.onSurface to scheme.surface, scheme.primary to scheme.surface, scheme.secondary to scheme.surface,
                scheme.onSurfaceVariant to scheme.surfaceVariant, scheme.onSurface to scheme.surfaceContainerHigh, scheme.onPrimary to scheme.primary,
                scheme.onSecondary to scheme.secondary, scheme.onTertiary to scheme.tertiary,
                scheme.onPrimaryContainer to scheme.primaryContainer, scheme.onSecondaryContainer to scheme.secondaryContainer,
                scheme.onTertiaryContainer to scheme.tertiaryContainer)
            pairs.forEach { (foreground, background) -> assertTrue("$name dark=$dark contrast=${contrast(foreground, background)}", contrast(foreground, background) >= 4.5f) }
        }
    }

    @Test fun presetsUseDistinctLightContainerColors() {
        val colors = SettingsRepository.palettes.filter { it !in listOf("System", "Custom") }
            .map { presetColorScheme(it, false, 260).secondaryContainer }.toSet()
        assertTrue("Each named preset has its own light container", colors.size >= 8)
    }

    @Test fun cyberpunkDarkUsesBrightYellowControlsOnDarkSurfaces() {
        val scheme = presetColorScheme("Cyberpunk", true, 260)
        assertTrue(scheme.surface.luminance() < 0.02f)
        assertTrue(scheme.secondaryContainer.luminance() > 0.7f)
        assertTrue(contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
        assertTrue(contrast(scheme.onSurface, scheme.surfaceContainerHigh) >= 4.5f)
    }

    @Test fun navigationSelectionStandsOutInEveryPreset() {
        for (name in SettingsRepository.palettes.filter { it != "System" }) for (dark in listOf(false, true)) {
            val base = presetColorScheme(name, dark, 260)
            val scheme = if (name == "Cyberpunk") base else improveTonalButtons(base)
            val (background, foreground) = navigationSelectionColors(scheme)
            assertTrue("$name dark=$dark selected indicator", contrast(background, scheme.surfaceContainerHigh) >= 3f)
            assertTrue("$name dark=$dark selected label", contrast(background, foreground) >= 4.5f)
            if (name != "Cyberpunk") {
                assertTrue("$name dark=$dark tonal button", contrast(scheme.secondaryContainer, scheme.surface) >= 1.6f)
                assertTrue("$name dark=$dark tonal label", contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
            }
        }
    }

    @Test fun systemAndAmoledButtonsRemainDistinct() {
        val schemes = listOf(lightColorScheme(), darkColorScheme(), darkColorScheme().copy(surface = Color.Black, surfaceContainerHigh = Color(0xFF101010)))
        schemes.forEach { base ->
            val scheme = improveTonalButtons(base)
            val (selected, label) = navigationSelectionColors(scheme)
            assertTrue(contrast(selected, scheme.surfaceContainerHigh) >= 3f)
            assertTrue(contrast(selected, label) >= 4.5f)
            assertTrue(contrast(scheme.secondaryContainer, scheme.surface) >= 1.6f)
        }
    }
}
