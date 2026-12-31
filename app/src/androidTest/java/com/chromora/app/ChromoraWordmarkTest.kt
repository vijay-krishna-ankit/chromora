package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.settings.SettingsRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChromoraWordmarkTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun allWordmarksHaveDistinctAssetsAndRemainVisibleInBothModes() {
        var icon by mutableIntStateOf(0)
        var dark by mutableStateOf(false)
        rule.setContent {
            MaterialTheme(colorScheme = if (dark) darkColorScheme(background = Color.Black) else lightColorScheme(background = Color.White)) {
                Box(Modifier.background(MaterialTheme.colorScheme.background)) { ChromoraWordmark(icon) }
            }
        }
        assertTrue(SettingsRepository.appIconChoices.filter { it !in 12..14 }.map { chromoraWordmarkAsset(it).drawable }.distinct().size == 8)
        for (option in SettingsRepository.appIconChoices) for (darkMode in listOf(false, true)) {
            rule.runOnIdle { icon = option; dark = darkMode }
            val pixels = rule.onNodeWithContentDescription("CHROMORA").assertIsDisplayed().captureToImage().toPixelMap()
            val visible = (0 until pixels.height step 2).sumOf { y -> (0 until pixels.width step 2).count { x ->
                if (darkMode) pixels[x, y].luminance() > 0.15f else pixels[x, y].luminance() < 0.6f
            } }
            assertTrue("Icon $option should be visible in ${if (darkMode) "dark" else "light"} mode", visible > 10)
        }
    }

    @Test fun sharedHeaderKeepsSearchActionsAcrossIconAndThemeChanges() {
        var icon by mutableIntStateOf(0)
        var dark by mutableStateOf(false)
        var query by mutableStateOf<String?>(null)
        var edited = 0; var cleared = 0
        rule.setContent {
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                FeedHeader(icon, query, { edited++ }, { cleared++; query = null })
            }
        }
        for (option in SettingsRepository.appIconChoices) {
            rule.runOnIdle { icon = option; dark = !dark }
            rule.onNodeWithContentDescription("CHROMORA").assertIsDisplayed()
        }
        rule.runOnIdle { query = "mountains" }
        rule.onNodeWithContentDescription("CHROMORA").assertIsDisplayed()
        rule.onNodeWithContentDescription("Edit search: mountains").performClick()
        rule.onNodeWithContentDescription("Clear search").performClick()
        rule.runOnIdle { assertTrue(edited == 1 && cleared == 1) }
    }
}
