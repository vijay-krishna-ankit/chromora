package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.geometry.Offset
import com.chromora.app.data.Filters
import com.chromora.app.settings.PaletteChoices
import com.chromora.app.settings.SettingsRepository
import com.chromora.app.settings.TextSizeSlider
import com.chromora.app.settings.AppSettings
import com.chromora.app.settings.FeedLayoutControls
import com.chromora.app.settings.SettingsDial
import com.chromora.app.settings.ThemeActionButtons
import com.chromora.app.settings.DockEffectSlider
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class SortCarouselTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun glassSliderPreviewsBeforeRelease() {
        var preview: Int? = null
        var saved: Int? = null
        rule.setContent { MaterialTheme { DockEffectSlider("Frost", 0, { preview = it }, { saved = it }) } }
        rule.onNodeWithContentDescription("Frost").performTouchInput { down(Offset(width * 0.3f, center.y)); moveTo(Offset(width * 0.7f, center.y)) }
        rule.runOnIdle { org.junit.Assert.assertTrue((preview ?: 0) > 0); org.junit.Assert.assertNull(saved) }
        rule.onNodeWithContentDescription("Frost").performTouchInput { up() }
        rule.runOnIdle { org.junit.Assert.assertEquals(preview, saved) }
    }

    @Test fun feedChoicesWrapForNarrowLargeText() {
        var settings by mutableStateOf(AppSettings())
        val density = rule.density.density
        rule.setContent { CompositionLocalProvider(LocalDensity provides Density(density, 1.5f)) {
            MaterialTheme { Column(Modifier.width(240.dp).verticalScroll(rememberScrollState())) {
                FeedLayoutControls(settings, { settings = settings.copy(columns = it) }, { settings = settings.copy(corners = it) },
                    { settings = settings.copy(spacing = it) }, { settings = settings.copy(crop = it) }, { settings = settings.copy(motion = it) })
            } }
        } }
        rule.onNodeWithContentDescription("Spacing: Comfortable").performScrollTo().assertIsDisplayed().assertIsSelected()
        rule.onNodeWithContentDescription("Spacing: Roomy").performScrollTo().performClick().assertIsSelected()
    }

    @Test fun storageDialsAndThemeActionsWork() {
        var cache by mutableStateOf("256 MB")
        var preload by mutableStateOf("Wi-Fi only")
        var action by mutableStateOf("")
        rule.setContent { MaterialTheme { Column {
            SettingsDial("Cache limit", listOf("128 MB", "256 MB", "512 MB"), cache, false, "cache_limit_dial") { cache = it }
            SettingsDial("Preload nearby wallpapers", SettingsRepository.preloadModes, preload, false, "preload_dial") { preload = it }
            ThemeActionButtons({ action = "export" }, { action = "import" }, { action = "reset" })
        } } }
        listOf("cache_limit_dial", "preload_dial").forEach { tag ->
            rule.onNodeWithTag(tag).performTouchInput { swipeLeft(startX = width * 0.7f, endX = width * 0.3f, durationMillis = 500) }
        }
        rule.runOnIdle { org.junit.Assert.assertEquals("512 MB", cache); org.junit.Assert.assertEquals("Any network", preload) }
        listOf("Export theme" to "export", "Import theme" to "import", "Reset" to "reset").forEach { (label, expected) ->
            rule.onNodeWithText(label).performClick()
            rule.runOnIdle { org.junit.Assert.assertEquals(expected, action) }
        }
    }

    @Test fun feedLayoutChoicesUpdateEachSetting() {
        var settings by mutableStateOf(AppSettings())
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            FeedLayoutControls(settings, { settings = settings.copy(columns = it) }, { settings = settings.copy(corners = it) },
                { settings = settings.copy(spacing = it) }, { settings = settings.copy(crop = it) }, { settings = settings.copy(motion = it) })
        } } }
        listOf("Phone columns: 3", "Thumbnail corners: 24 dp", "Spacing: Roomy", "Thumbnail fit: Fit", "Go-to-top animation: Off").forEach { choice ->
            rule.onNodeWithContentDescription(choice).performScrollTo().performClick().assertIsSelected()
        }
        rule.onNodeWithContentDescription("Grid preview: 3 columns, fit").assertExists()
        rule.runOnIdle {
            org.junit.Assert.assertEquals(3, settings.columns)
            org.junit.Assert.assertEquals(24, settings.corners)
            org.junit.Assert.assertEquals(16, settings.spacing)
            org.junit.Assert.assertFalse(settings.crop)
            org.junit.Assert.assertEquals("Off", settings.motion)
        }
    }

    @Test fun textSizeSliderSelectsFivePercentSteps() {
        var size by mutableStateOf(100)
        rule.setContent { MaterialTheme { Column { TextSizeSlider(size) { size = it } } } }
        rule.onNodeWithContentDescription("Text size").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(105f) }
        rule.runOnIdle { org.junit.Assert.assertEquals(105, size) }
        rule.onNodeWithText("105%").assertIsDisplayed()
    }

    @Test fun appearanceDialsChangeModeAndOfferCustomEditor() {
        var mode by mutableStateOf("System")
        var requestedPalette by mutableStateOf("")
        rule.setContent { MaterialTheme { Column {
            OptionDial(SettingsRepository.appearances, SettingsRepository.appearances.indexOf(mode), { mode = SettingsRepository.appearances[it] },
                animate = false, description = "Mode", tag = "appearance_mode_dial")
            PaletteChoices("System", 260, emptyList(), animate = false) { requestedPalette = it }
        } } }
        rule.onNodeWithContentDescription("Mode System, option 1 of 4. Swipe or tap an adjacent option to change.").performTouchInput { swipeLeft() }
        rule.runOnIdle { org.junit.Assert.assertEquals("Light", mode) }
        rule.onNodeWithContentDescription("Colors System, option 1 of 10. Swipe or tap an adjacent option to change.").performTouchInput { swipeRight() }
        rule.runOnIdle { org.junit.Assert.assertEquals("Custom", requestedPalette) }
    }

    @Test fun colorDialChangesFamilyWithoutChangingSelectedShade() {
        var color by mutableStateOf("660000")
        rule.setContent { MaterialTheme { Column { ColorPalette(color, animate = false) { color = it } } } }
        rule.onNodeWithContentDescription("Color family Reds, option 1 of 6. Swipe or tap an adjacent option to change.").performTouchInput { swipeRight() }
        rule.onNodeWithContentDescription("Color family Neutrals, option 6 of 6. Swipe or tap an adjacent option to change.").assertExists()
        rule.runOnIdle { org.junit.Assert.assertEquals("660000", color) }
        rule.onNodeWithContentDescription("Black").performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("000000", color) }
    }

    @Test fun optionsMoveBeforeFingerIsReleased() {
        var filters by mutableStateOf(Filters())
        rule.setContent { MaterialTheme { Column { SortFilterControls(filters, { filters = it }, animate = false) } } }
        val initialLeft = rule.onNodeWithText("Latest").fetchSemanticsNode().boundsInRoot.left
        rule.onNodeWithTag("sort_dial").performTouchInput { down(center); moveBy(Offset(-80f, 0f)) }
        val draggedLeft = rule.onNodeWithText("Latest").fetchSemanticsNode().boundsInRoot.left
        org.junit.Assert.assertTrue("The option should move while the finger is down", draggedLeft < initialLeft)
        rule.onNodeWithTag("sort_dial").performTouchInput { up() }
    }

    @Test fun carouselSupportsSwipeAdjacentOptionsAndToplistPeriod() {
        var filters by mutableStateOf(Filters())
        rule.setContent { MaterialTheme { Column { SortFilterControls(filters, { filters = it }, animate = false) } } }
        rule.onNodeWithText("Toplist").assertIsDisplayed()
        rule.onNodeWithContentDescription("Sort by Latest, option 1 of 6. Swipe or tap an adjacent option to change.").performTouchInput { swipeRight() }
        rule.onNodeWithContentDescription("Sort by Toplist, option 6 of 6. Swipe or tap an adjacent option to change.").performTouchInput { swipeLeft() }
        rule.onNodeWithContentDescription("Sort by Latest, option 1 of 6. Swipe or tap an adjacent option to change.").assertExists()
        rule.onNodeWithText("Relevance").performClick()
        rule.onNodeWithContentDescription("Sort by Relevance, option 2 of 6. Swipe or tap an adjacent option to change.")
            .performTouchInput { swipeLeft() }
        rule.onNodeWithContentDescription("Sort by Random, option 3 of 6. Swipe or tap an adjacent option to change.").assertExists()
        listOf("Views", "Favorites", "Toplist").forEach { rule.onNodeWithText(it).performClick() }
        rule.onNodeWithText("Toplist period").assertIsDisplayed()
        rule.onNodeWithText("Latest").performClick()
        rule.onNodeWithContentDescription("Sort by Latest, option 1 of 6. Swipe or tap an adjacent option to change.").assertExists()
        rule.onNodeWithText("Toplist").performClick()
        rule.onNodeWithText("Favorites").performClick()
        rule.onNodeWithText("Toplist period").assertDoesNotExist()
    }
}
