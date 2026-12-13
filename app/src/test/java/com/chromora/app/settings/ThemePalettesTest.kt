package com.chromora.app.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemePalettesTest {
    @Test fun `custom points control background buttons and accent independently`() {
        val base = presetColorScheme("Custom", false, 260, listOf(10, 120, 240))
        val backgroundChanged = presetColorScheme("Custom", false, 260, listOf(60, 120, 240))
        val buttonChanged = presetColorScheme("Custom", false, 260, listOf(10, 180, 240))
        val accentChanged = presetColorScheme("Custom", false, 260, listOf(10, 120, 300))
        val points = listOf(ThemePoint(10, 70, 85, 0, 0), ThemePoint(120, 70, 85, 0, 0), ThemePoint(240, 70, 85, 0, 0))
        assertEquals(listOf(points.first()), customBackgroundPoints(points))
        assertEquals(base.primary, backgroundChanged.primary)
        assertEquals(base.secondary, backgroundChanged.secondary)
        assertNotEquals(base.primary, buttonChanged.primary)
        assertEquals(base.primary, accentChanged.primary)
        assertEquals(base.secondary, accentChanged.secondary)
        assertNotEquals(base.tertiary, accentChanged.tertiary)
    }
    @Test fun `custom accent tones stay readable across hues and intensities`() {
        for (dark in listOf(false, true)) for (hue in 0 until 360 step 30) for (intensity in listOf(0, 100)) {
            val point = ThemePoint(hue, intensity, intensity, 0, 0)
            val colors = listOf(point, point, point)
            val scheme = presetColorScheme("Custom", dark, hue, colors.map { it.hue }, colors)
            assertTrue(contrast(scheme.primary, scheme.surface) >= 4.5f)
            assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
            assertTrue(contrast(scheme.onSecondary, scheme.secondary) >= 4.5f)
            assertTrue(contrast(scheme.onTertiary, scheme.tertiary) >= 4.5f)
        }
    }
    @Test fun `draft preview uses the same surface and accent resolution as the app`() {
        val points = listOf(ThemePoint(25, 50, 70, 0, 0), ThemePoint(180, 70, 85, 0, 0), ThemePoint(300, 60, 80, 0, 0))
        for (appearance in listOf("Light", "Dark", "AMOLED")) {
            val dark = appearance != "Light"
            val base = presetColorScheme("Custom", dark, 260, points.map { it.hue }, points)
            val expected = improveTonalButtons(resolveThemeSurfaces(base, appearance))
            val preview = customPreviewScheme(points, 260, appearance, dark)
            assertEquals(expected.background, preview.background)
            assertEquals(expected.primary, preview.primary)
            assertEquals(expected.onPrimary, preview.onPrimary)
            assertEquals(expected.secondaryContainer, preview.secondaryContainer)
            assertEquals(expected.tertiary, preview.tertiary)
        }
        val changedButton = points.toMutableList().also { it[1] = it[1].copy(hue = 60) }
        val changedAccent = points.toMutableList().also { it[2] = it[2].copy(hue = 90) }
        val base = customPreviewScheme(points, 260, "Light", false)
        assertNotEquals(base.primary, customPreviewScheme(changedButton, 260, "Light", false).primary)
        assertNotEquals(base.tertiary, customPreviewScheme(changedAccent, 260, "Light", false).tertiary)
    }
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
