package com.chromora.app.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsCategoryOverviewTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun categoryHeaderKeepsTitleAndBackNavigation() {
        var section by mutableStateOf(SettingsSection.ACCOUNT)
        rule.setContent { MaterialTheme { SettingsPageHeader(section) { section = SettingsSection.OVERVIEW } } }
        rule.onNodeWithText("Account").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back to Settings").performClick()
        rule.onNodeWithText("Settings").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back to Settings").assertDoesNotExist()
        rule.runOnIdle { section = SettingsSection.MOTION }
        rule.onNodeWithText("Feed layout").assertIsDisplayed()
    }
    @Test fun opensSelectedSettingsCategory() {
        val selectedSection = mutableStateOf<SettingsSection?>(null)
        rule.setContent {
            MaterialTheme { SettingsCategoryOverview(Modifier, 0.dp, onSelect = { selectedSection.value = it }) }
        }
        rule.onNodeWithText("Appearance").performClick()
        rule.runOnIdle { assertEquals(SettingsSection.APPEARANCE, selectedSection.value) }
        rule.onNodeWithText("Motion").assertDoesNotExist()
    }
    @Test fun overviewShowsCurrentAppearanceAndLayout() {
        rule.setContent {
            MaterialTheme { SettingsCategoryOverview(Modifier, 0.dp, AppSettings(appearance = "Dark", palette = "Ocean", columns = 3, crop = false)) {} }
        }
        rule.onNodeWithText("Dark · Ocean").assertExists()
        rule.onNodeWithText("3 columns · Fit").assertExists()
    }
}
