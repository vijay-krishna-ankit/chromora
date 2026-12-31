package com.chromora.app.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import com.chromora.app.account.AccountState
import com.chromora.app.account.AccountStatusCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsCategoryOverviewTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun appLockTimeoutUsesSelectionSheetAndSavesChoice() {
        var minutes by mutableIntStateOf(0)
        rule.setContent { MaterialTheme { AppLockTimeoutPicker(minutes, false) { minutes = it } } }
        rule.onNodeWithContentDescription("Lock after leaving: Immediately").performClick()
        rule.onNodeWithText("2 minutes").performClick()
        rule.onNodeWithContentDescription("Lock after leaving: 2 minutes").assertExists()
        rule.runOnIdle { assertEquals(2, minutes) }
    }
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
    @Test fun accountStatusShowsConnectionAndAttentionStates() {
        var state by mutableStateOf(AccountState())
        rule.setContent { MaterialTheme { AccountStatusCard(state, "today") } }
        rule.onNodeWithText("Not connected").assertIsDisplayed()
        rule.runOnIdle { state = AccountState(connected = true) }
        rule.onNodeWithText("Connected").assertIsDisplayed()
        rule.onNodeWithText("Verified today").assertIsDisplayed()
        rule.runOnIdle { state = AccountState(stored = true, verificationError = true) }
        rule.onNodeWithText("Key needs attention").assertIsDisplayed()
    }
    @Test fun catAndVersionHaveSeparateTapActions() {
        var taps = 0
        var messages = 0
        rule.setContent { MaterialTheme { androidx.compose.foundation.layout.Column {
            AboutIdentity(0) { messages++ }
            UnlockCat(animate = false) { taps++ }
        } } }
        val version = rule.onNodeWithText("Version ${com.chromora.app.BuildConfig.VERSION_NAME} · Build ${com.chromora.app.BuildConfig.VERSION_CODE}")
        repeat(6) { version.performClick() }
        rule.runOnIdle { assertEquals(0, messages); assertEquals(0, taps) }
        version.performClick()
        rule.runOnIdle { assertEquals(1, messages); assertEquals(0, taps) }
        rule.onNodeWithContentDescription("Sleeping cat").performClick()
        rule.runOnIdle { assertEquals(1, taps) }
    }
    @Test fun wallpaperSetterSettingsControlRotationAndGuides() {
        var settings by mutableStateOf(AppSettings())
        rule.setContent { MaterialTheme { androidx.compose.foundation.layout.Column {
            WallpaperSetterSettings(settings, { settings = settings.copy(experimentalRotation = it) },
                { name, selected -> settings = settings.copy(wallpaperGuides = if (selected) settings.wallpaperGuides + name else settings.wallpaperGuides - name) },
                { settings = settings.copy(wallpaperGestureHint = it) })
        } } }
        rule.onNodeWithText("Rotate while positioning").assertIsDisplayed()
        rule.onNodeWithContentDescription("Free rotate").assertIsOff().performClick().assertIsOn()
        rule.onNodeWithText("Choose guides (11 selected)").performClick()
        rule.onNodeWithText("Rule of thirds").performClick()
        rule.onNodeWithText("Done").performClick()
        rule.runOnIdle { assertEquals(false, "THIRDS" in settings.wallpaperGuides) }
    }    @Test fun thumbnailPreviewTracksPrivacySettings() {
        var settings by mutableStateOf(AppSettings())
        rule.setContent { MaterialTheme { ThumbnailPrivacyPreview(settings) } }
        rule.onNodeWithContentDescription("Unknown preview: blurred, badge shown").assertExists()
        rule.onNodeWithContentDescription("Sketchy preview: blurred, badge shown").assertExists()
        rule.runOnIdle { settings = settings.copy(blurUnknown = false, blurSketchy = false, showPurityBadges = false) }
        rule.onNodeWithContentDescription("Unknown preview: visible, badge hidden").assertExists()
        rule.onNodeWithContentDescription("Sketchy preview: visible, badge hidden").assertExists()
        rule.onNodeWithContentDescription("NSFW preview: blurred, badge hidden").assertExists()
    }
    @Test fun cacheSummaryUsesActualUsageAndHandlesLoading() {
        var usage by mutableStateOf<Pair<Long, Long>?>(null)
        rule.setContent { MaterialTheme { CacheUsageSummary(usage) } }
        rule.onNodeWithText("Checking cache usage…").assertIsDisplayed()
        rule.onNodeWithContentDescription("Image cache usage").assertDoesNotExist()
        rule.runOnIdle { usage = (128L * 1024 * 1024) to (256L * 1024 * 1024) }
        rule.onNodeWithContentDescription("Image cache usage").assertExists()
        rule.onNodeWithText("MB of 256 MB used", substring = true).assertIsDisplayed()
    }    @Test fun dockAppearancePreviewReflectsTheLiveTint() {
        var tint by mutableIntStateOf(0)
        rule.setContent { MaterialTheme { DockAppearancePreview(AppSettings(), tint, 30, 50) } }
        fun previewPixels(label: String): List<Int> {
            val image = rule.onNodeWithContentDescription(label).captureToImage().toPixelMap()
            return (0 until image.height step 3).flatMap { y -> (0 until image.width step 3).map { x -> image[x, y].hashCode() } }
        }
        val clear = previewPixels("Dock preview: Glass, tint 0, frost 30, refraction 50")
        rule.runOnIdle { tint = 100 }
        val opaque = previewPixels("Dock preview: Glass, tint 100, frost 30, refraction 50")
        org.junit.Assert.assertNotEquals("Changing tint should change the rendered preview", clear, opaque)
    }}
