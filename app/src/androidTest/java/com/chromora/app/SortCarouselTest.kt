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
import com.chromora.app.settings.AppearanceModeChoices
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

    @Test fun librarySelectorShowsSelectedOptionAndClosesAfterSelection() {
        val views = listOf("All items", "Liked", "Downloaded")
        var selected by mutableStateOf(0)
        rule.setContent { MaterialTheme {
            OptionDial(views, selected, { selected = it }, animate = false,
                description = "Library view", tag = "library_view", forceSheet = true)
        } }
        rule.onNodeWithContentDescription("Library view: All items").performClick()
        rule.onNode(hasText("All items") and isSelected()).assertExists()
        rule.onNodeWithText("Downloaded").performClick()
        rule.onNodeWithContentDescription("Library view: Downloaded").assertExists()
        rule.onNodeWithContentDescription("Library view: Downloaded").performClick()
        rule.onNode(hasText("Downloaded") and isSelected()).assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.onNodeWithContentDescription("Library view: Downloaded").assertExists()
    }

    @Test fun glassSliderPreviewsBeforeRelease() {
        var preview: Int? = null
        var saved: Int? = null
        rule.setContent { MaterialTheme { DockEffectSlider("Frost", 0, { preview = it }, { saved = it }) } }
        rule.onNodeWithContentDescription("Frost").performTouchInput { down(Offset(width * 0.3f, center.y)); moveTo(Offset(width * 0.7f, center.y)) }
        rule.runOnIdle { org.junit.Assert.assertTrue((preview ?: 0) > 0); org.junit.Assert.assertNull(saved) }
        rule.onNodeWithContentDescription("Frost").performTouchInput { up() }
        rule.runOnIdle { org.junit.Assert.assertEquals(preview, saved) }
    }

    @Test fun tintSliderCanPreviewAndSaveZero() {
        var preview: Int? = null
        var saved: Int? = null
        rule.setContent { MaterialTheme { DockEffectSlider("Tint", 60, { preview = it }, { saved = it }) } }
        rule.onNodeWithContentDescription("Tint").performTouchInput { down(Offset(width * 0.6f, center.y)); moveTo(Offset(1f, center.y)) }
        rule.runOnIdle { org.junit.Assert.assertEquals(0, preview); org.junit.Assert.assertNull(saved) }
        rule.onNodeWithContentDescription("Tint").performTouchInput { up() }
        rule.runOnIdle { org.junit.Assert.assertEquals(0, saved) }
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
        rule.onNodeWithContentDescription("Cache limit: 512 MB").performClick().assertIsSelected()
        rule.onNodeWithContentDescription("Preload nearby wallpapers: Any network").performClick().assertIsSelected()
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
        listOf("Phone columns: 3", "Thumbnail corners: 24 dp", "Spacing: Roomy", "Thumbnail fit: Fit", "App animations: Off").forEach { choice ->
            rule.onNodeWithContentDescription(choice).performScrollTo().performClick().assertIsSelected()
        }
        rule.onNodeWithContentDescription("Grid preview: 3 columns, fit").assertExists()
        rule.onNodeWithContentDescription("App animations: Reduced").performScrollTo().performClick().assertIsSelected()
        rule.runOnIdle {
            org.junit.Assert.assertEquals(3, settings.columns)
            org.junit.Assert.assertEquals(24, settings.corners)
            org.junit.Assert.assertEquals(16, settings.spacing)
            org.junit.Assert.assertFalse(settings.crop)
            org.junit.Assert.assertEquals("Reduced", settings.motion)
        }
    }

    @Test fun textSizeSliderSelectsFivePercentSteps() {
        var size by mutableStateOf(100)
        rule.setContent { MaterialTheme { Column { TextSizeSlider(size) { size = it } } } }
        rule.onNodeWithContentDescription("Text size").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(105f) }
        rule.runOnIdle { org.junit.Assert.assertEquals(105, size) }
        rule.onNodeWithText("105%").assertIsDisplayed()
    }

    @Test fun appearanceCardsChangeModeAndOfferCustomEditor() {
        var mode by mutableStateOf("System")
        var requestedPalette by mutableStateOf("")
        rule.setContent { MaterialTheme { Column {
            AppearanceModeChoices(mode) { mode = it }
            PaletteChoices("System", 260, emptyList(), animate = false) { requestedPalette = it }
        } } }
        rule.onNodeWithContentDescription("Mode: Light").performClick().assertIsSelected()
        rule.runOnIdle { org.junit.Assert.assertEquals("Light", mode) }
        rule.onNodeWithContentDescription("Colors: Custom").performScrollTo().performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("Custom", requestedPalette) }
    }

    @Test fun colorFamilySelectionDoesNotChangeSelectedShade() {
        var color by mutableStateOf("660000")
        rule.setContent { MaterialTheme { Column { ColorPalette(color, animate = false) { color = it } } } }
        rule.onNodeWithContentDescription("Color family: Reds").performClick()
        rule.onNodeWithText("Neutrals").performScrollTo().performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("660000", color) }
        rule.onNodeWithContentDescription("Black").performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("000000", color) }
    }

    @Test fun sortDialogSelectsToplistAndPeriod() {
        var filters by mutableStateOf(Filters())
        rule.setContent { MaterialTheme { Column { SortFilterControls(filters, { filters = it }, animate = false) } } }
        rule.onNodeWithText("Newest first").performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("asc", filters.order) }
        rule.onNodeWithText("Oldest first").performClick()
        rule.onNodeWithContentDescription("Sort by: Date added").performClick()
        rule.onNodeWithText("Toplist").performScrollTo().performClick()
        rule.onNodeWithText("Toplist period").assertIsDisplayed()
        rule.onNodeWithText("1y").performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals("toplist", filters.sorting); org.junit.Assert.assertEquals("1y", filters.topRange) }
        rule.onNodeWithContentDescription("Sort by: Toplist").performClick()
        rule.onNodeWithText("Favorites").performScrollTo().performClick()
        rule.onNodeWithText("Toplist period").assertDoesNotExist()
        rule.onNodeWithText("Most first").assertIsDisplayed()
        rule.onNodeWithContentDescription("Sort by: Favorites").performClick()
        rule.onNodeWithText("Random").performScrollTo().performClick()
        rule.onNodeWithText("Descending").assertDoesNotExist()
    }
}
