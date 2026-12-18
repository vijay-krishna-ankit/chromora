package com.chromora.app.viewer

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.LocalDownloadedViewer
import com.chromora.app.UnknownRatingDialog
import com.chromora.app.data.Filters
import com.chromora.app.data.Purity
import com.chromora.app.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LocalRatingViewerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun unknownFileOpensViewerHiddenAndWarningIsAccessible() {
        var reviewed = false
        val image = DownloadedImage(Uri.parse("content://com.chromora.test/image"), "unknown.jpg", "image/jpeg", 10)
        rule.setContent { MaterialTheme { LocalDownloadedViewer(image, AppSettings(), Filters(), false, {}, { reviewed = true }) } }
        rule.onNodeWithText("Rating unknown · hidden").assertExists()
        rule.onNodeWithContentDescription("Review image rating").performClick()
        rule.runOnIdle { assertTrue(reviewed) }
    }

    @Test fun ratingDialogOffersWallhavenAndExplicitChoices() {
        var selected: Purity? = null
        rule.setContent { MaterialTheme { UnknownRatingDialog("chromora-abc123.jpg", "abc123", true, true, { it(true) }, {}, { purity, done -> selected = purity; done(true) }, null) } }
        rule.onNodeWithText("Set Wallhaven Rating").assertExists()
        rule.onNodeWithText("SFW").assertExists()
        rule.onNodeWithText("Sketchy", substring = true, ignoreCase = true).performClick()
        rule.runOnIdle { assertEquals(Purity.SKETCHY, selected) }
        rule.onNodeWithText("NSFW").assertExists()
    }

    @Test fun knownRatingKeepsAnAccessibleChangeControl() {
        var reviewed = false
        val image = DownloadedImage(Uri.parse("content://com.chromora.test/image"), "known.jpg", "image/jpeg", 10, Purity.SFW)
        rule.setContent { MaterialTheme { LocalDownloadedViewer(image, AppSettings(), Filters(), false, {}, { reviewed = true }) } }
        rule.onNodeWithContentDescription("Change image rating").performClick()
        rule.onNodeWithContentDescription("Review image rating").assertDoesNotExist()
        rule.runOnIdle { assertTrue(reviewed) }
    }
    @Test fun localDockProtectsUnknownAndAllowsKnownImages() {
        val image = DownloadedImage(Uri.parse("content://com.chromora.test/image"), "unknown.jpg", "image/jpeg", 10, Purity.UNKNOWN)
        rule.setContent { MaterialTheme { LocalDownloadedViewer(image, AppSettings(), Filters(), false, {}, {}, onNavigate = {}) } }
        rule.onNodeWithContentDescription("Set wallpaper").assertDoesNotExist()
        rule.onNodeWithContentDescription("Home").assertExists()
    }
    @Test fun knownLocalImageOffersSetWallpaper() {
        val image = DownloadedImage(Uri.parse("content://com.chromora.test/image"), "known.jpg", "image/jpeg", 10, Purity.SFW, width = 1920, height = 1080)
        rule.setContent { MaterialTheme { LocalDownloadedViewer(image, AppSettings(), Filters(), false, {}, {}, onNavigate = {}) } }
        rule.onNodeWithText("1920 × 1080").assertIsDisplayed()
        rule.onNodeWithContentDescription("Expand details").performClick()
        rule.onNodeWithText("Format: JPEG").assertIsDisplayed()
        rule.onNodeWithContentDescription("Collapse details").performClick()
        rule.onNodeWithContentDescription("Wallpaper options").performClick()
        rule.onNodeWithContentDescription("Set wallpaper").assertIsDisplayed()
        rule.onNodeWithContentDescription("Share image").assertIsDisplayed()
        rule.onNodeWithContentDescription("Wallpaper downloaded").assertIsNotEnabled()
    }
}
