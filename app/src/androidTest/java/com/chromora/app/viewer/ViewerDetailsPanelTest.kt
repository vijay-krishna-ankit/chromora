package com.chromora.app.viewer

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.WallpaperDetail
import com.chromora.app.data.WallpaperTag
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewerDetailsPanelTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun detailsExpandAndBothActionsAreAvailable() {
        val detail = WallpaperDetail(Wallpaper("abc123", Purity.SFW, null, 1920, 1080),
            "https://w.wallhaven.cc/full/ab/wallhaven-abc123.jpg", "image/jpeg", "https://example.com", 5, 2,
            listOf(WallpaperTag(1, "forest", Purity.SFW)))
        var downloaded by mutableStateOf(false)
        var expanded by mutableStateOf(false)
        var applied = false
        rule.setContent {
            MaterialTheme {
                ViewerDetailsPanel(detail = detail, state = ViewerState(savedUri = if (downloaded) Uri.parse("content://test/image") else null),
                    expanded = expanded, onExpandedChange = { expanded = it }, fitHeight = false, onFit = {},
                    safe = true, originalAvailable = true, downloaded = downloaded, favoriteError = null, animate = false, preparingApply = false,
                    onDownload = { downloaded = true }, onApply = { applied = true }, onTagSearch = {}, onRetry = {})
            }
        }
        rule.onNodeWithText("forest").assertDoesNotExist()
        rule.onNodeWithContentDescription("Expand details").performClick()
        rule.onNodeWithText("forest").assertIsDisplayed()
        rule.onNodeWithText("Set wallpaper").assertIsEnabled()
        rule.onNodeWithContentDescription("Download wallpaper").performClick()
        rule.onNodeWithText("Set wallpaper").performClick()
        rule.runOnIdle { assertTrue(applied) }
    }
}
