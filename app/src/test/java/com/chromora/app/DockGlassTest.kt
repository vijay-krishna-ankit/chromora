package com.chromora.app

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.chromora.app.settings.SettingsRepository
import com.chromora.app.settings.colorContrast
import com.chromora.app.settings.presetColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGlassTest {
    @Test fun selectionTracksTheThemeAccentAcrossDockStyles() {
        val violet = lightColorScheme(primary = Color(0xFF673AB7), onPrimary = Color.White)
        val teal = lightColorScheme(primary = Color(0xFF006B5F), onPrimary = Color.White)
        for (solid in listOf(false, true)) for (backdrop in listOf(false, true)) {
            val first = dockGlassStyle(violet, hasBackdrop = backdrop, solid = solid)
            val second = dockGlassStyle(teal, hasBackdrop = backdrop, solid = solid)
            assertTrue(first.selection != second.selection)
            assertTrue(colorContrast(first.selection, first.selectionForeground) >= 4.5f)
            assertTrue(colorContrast(second.selection, second.selectionForeground) >= 4.5f)
        }
    }
    @Test fun glassUsesReadableSelectionAndFallbackColors() {
        val schemes = listOf(lightColorScheme(), darkColorScheme()) +
            SettingsRepository.palettes.filter { it != "System" }.flatMap { name ->
                listOf(presetColorScheme(name, false, 260), presetColorScheme(name, true, 260))
            }
        schemes.forEach { scheme -> for (hasBackdrop in listOf(false, true)) for (frosted in listOf(false, true)) {
            val glass = dockGlassStyle(scheme, hasBackdrop, frosted)
            assertTrue(glass.iconOutline == null)
            assertTrue(minimumDockContrast(glass.foreground, glass.stops) >= 4.5f)
            assertTrue(minimumDockContrast(glass.selection, glass.stops) >= 3f)
            assertTrue(colorContrast(glass.selection, glass.selectionForeground) >= 4.5f)
        } }
    }

    @Test fun clearBackdropUsesNoMoreTintThanFrosted() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            val clear = dockGlassStyle(scheme, hasBackdrop = true)
            val frosted = dockGlassStyle(scheme, hasBackdrop = true, frosted = true)
            assertTrue(clear.stops.first().alpha <= frosted.stops.first().alpha)
        }
    }

    @Test fun backdropGlassUsesLighterTintWhenContrastAllows() {
        val lighter = listOf(lightColorScheme(), darkColorScheme()).map { dockGlassStyle(it, hasBackdrop = true) }
        assertTrue("At least one standard theme should use less tint than before", lighter.any { it.stops.first().alpha < 0.72f })
        lighter.forEach { assertTrue(minimumDockContrast(it.foreground, it.stops) >= 4.5f) }
    }
    @Test fun tintSliderIncludesTransparentAndOpaqueEndpoints() {
        for (scheme in listOf(lightColorScheme(), darkColorScheme())) {
            val clear = dockGlassStyle(scheme, hasBackdrop = true, tint = 0)
            val full = dockGlassStyle(scheme, hasBackdrop = true, tint = 100)
            val default = dockGlassStyle(scheme, hasBackdrop = true)
            assertTrue(dockGlassStyle(scheme, hasBackdrop = true, tint = 60) == default)
            assertTrue(clear.stops.all { it.alpha == 0f })
            assertTrue(clear.iconOutline != null)
            assertTrue(full.stops.all { it.alpha == 1f })
            assertTrue(colorContrast(clear.selection, clear.selectionForeground) >= 4.5f)
            assertTrue(dockGlassStyle(scheme, hasBackdrop = true, solid = true, tint = 0).stops.all { it.alpha == 1f })
        }
    }
    @Test fun solidDockIsOpaqueAndReadable() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            val solid = dockGlassStyle(scheme, solid = true)
            assertTrue(solid.stops.all { it.alpha == 1f })
            assertTrue(minimumDockContrast(solid.foreground, solid.stops) >= 4.5f)
            assertTrue(minimumDockContrast(solid.selection, solid.stops) >= 3f)
        }
    }

    @Test fun lightGlassUsesSolidIconsWithoutOutlines() {
        val glass = dockGlassStyle(lightColorScheme(), hasBackdrop = true)
        assertTrue(minimumDockContrast(glass.foreground, glass.stops) >= 4.5f)
        assertTrue(glass.iconOutline == null)
    }

    @Test fun ordinaryThemesKeepSomeTransparency() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            assertTrue(dockGlassStyle(scheme).stops.all { it.alpha < 1f })
        }
    }
}
