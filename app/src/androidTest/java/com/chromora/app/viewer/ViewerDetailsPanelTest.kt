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

    @Test fun detailsExpandWithoutDuplicateActionButtons() {
        val detail = WallpaperDetail(Wallpaper("abc123", Purity.SFW, null, 1920, 1080),
            "https://w.wallhaven.cc/full/ab/wallhaven-abc123.jpg", "image/jpeg", "https://example.com", 5, 2,
            listOf(WallpaperTag(1, "forest", Purity.SFW), WallpaperTag(2, "mountains", Purity.SFW),
                WallpaperTag(3, "landscape", Purity.SFW), WallpaperTag(4, "sunset", Purity.SFW)), fileSize = 2_000_000)
        var expanded by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                ViewerDetailsPanel(detail = detail, state = ViewerState(),
                    expanded = expanded, onExpandedChange = { expanded = it },
                    safe = true, originalAvailable = true, downloaded = false, favoriteError = null, animate = false,
                    onTagSearch = {}, onRetry = {})
            }
        }
        rule.onNodeWithText("forest").assertDoesNotExist()
        rule.onNodeWithText("1920 × 1080").assertIsDisplayed()
        rule.onNodeWithContentDescription("Expand details").performClick()
        rule.onNodeWithText("forest").assertIsDisplayed()
        rule.onNodeWithText("More tags").assertDoesNotExist()
        rule.onNodeWithText("Format: JPEG").assertIsDisplayed()
        rule.onNodeWithText("File size:", substring = true).assertIsDisplayed()
        rule.onNodeWithContentDescription("Collapse details").performClick()
        rule.onNodeWithText("forest").assertDoesNotExist()
        rule.onNodeWithText("Set wallpaper").assertDoesNotExist()
        rule.onNodeWithContentDescription("Download wallpaper").assertDoesNotExist()
    }

    @Test fun downloadProgressCompletionAndFailureRemainVisibleWithoutMotion() {
        val detail = WallpaperDetail(Wallpaper("abc123", Purity.SFW, null, 1920, 1080), null, null, null, null, null, emptyList())
        var state by mutableStateOf(ViewerState(downloading = true, progress = 42))
        rule.setContent {
            MaterialTheme {
                ViewerDetailsPanel(detail, state, expanded = false, onExpandedChange = {}, safe = true,
                    originalAvailable = true, downloaded = false, favoriteError = null, animate = false,
                    onTagSearch = {}, onRetry = {})
            }
        }
        rule.onNodeWithText("Downloading 42%").assertIsDisplayed()
        rule.runOnIdle { state = ViewerState(savedUri = Uri.parse("content://example/image/1")) }
        rule.onNodeWithText("Download complete").assertIsDisplayed()
        rule.runOnIdle { state = ViewerState(message = "Download failed") }
        rule.onNodeWithText("Download failed").assertIsDisplayed()
    }
}
