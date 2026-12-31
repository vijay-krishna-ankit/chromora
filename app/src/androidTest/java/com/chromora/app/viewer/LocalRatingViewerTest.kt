package com.chromora.app.viewer

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.UnknownRatingDialog
import com.chromora.app.account.SecureKeyStore
import com.chromora.app.data.Purity
import com.chromora.app.data.WallhavenRepository
import com.chromora.app.data.Wallpaper
import com.chromora.app.settings.AppSettings
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LocalRatingViewerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun downSwipeClosesOnlyAtUnzoomedScale() {
        val context = rule.activity.applicationContext
        val file = File.createTempFile("viewer-swipe", ".png", context.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = Uri.fromFile(file)
            val wallpaper = Wallpaper("local:$uri", Purity.SFW, null, 200, 100)
            val model = ViewerViewModel(WallhavenRepository(SecureKeyStore(context)), DownloadWork(context), WallpaperApplyCache(context), context)
            var closes = 0
            var browseVisible = false
            rule.setContent { MaterialTheme {
                WallpaperViewer(id = wallpaper.id, items = listOf(wallpaper), settings = AppSettings(motion = "Off", preloadMode = "Off"),
                    allowNsfw = false, isFavorite = false, onToggleFavorite = {}, favoriteError = null,
                    onSelect = {}, onClose = { closes++ }, onTagSearch = {}, savedItemUri = uri,
                    setWindowProtection = {}, onDismissDragChange = { browseVisible = it }, onNavigate = {}, model = model, fromLibrary = true)
            } }
            val image = rule.onNodeWithTag("viewer-gesture-input", useUnmergedTree = true)
            image.performTouchInput { swipeUp() }
            rule.runOnIdle { assertEquals(0, closes) }
            image.performTouchInput { doubleClick() }
            image.performTouchInput { swipeDown() }
            rule.runOnIdle { assertEquals(0, closes) }
            image.performTouchInput { doubleClick() }
            val draggedImage = rule.onNodeWithTag("viewer-dragged-image", useUnmergedTree = true)
            val initialTop = draggedImage.fetchSemanticsNode().boundsInRoot.top
            val initialWidth = draggedImage.fetchSemanticsNode().boundsInRoot.width
            val closeButton = rule.onNodeWithContentDescription("Close viewer")
            val info = rule.onNodeWithContentDescription("Expand details")
            val orb = rule.onNodeWithContentDescription("Wallpaper options")
            closeButton.assertIsDisplayed()
            info.assertIsDisplayed()
            orb.assertIsDisplayed()
            image.performTouchInput { down(center); moveBy(Offset(0f, 120f)) }
            val draggedTop = draggedImage.fetchSemanticsNode().boundsInRoot.top
            assertTrue("Viewer follows the downward drag", draggedTop > initialTop + 50f)
            assertTrue("Viewer scales down during the drag", draggedImage.fetchSemanticsNode().boundsInRoot.width < initialWidth)
            closeButton.assertDoesNotExist()
            info.assertDoesNotExist()
            orb.assertDoesNotExist()
            rule.runOnIdle { assertTrue(browseVisible) }
            image.performTouchInput { moveBy(Offset(0f, -120f)); up() }
            rule.runOnIdle { assertEquals(0, closes); assertEquals(false, browseVisible) }
            assertEquals(initialTop, draggedImage.fetchSemanticsNode().boundsInRoot.top, 1f)
            assertEquals(initialWidth, draggedImage.fetchSemanticsNode().boundsInRoot.width, 1f)
            closeButton.assertIsDisplayed()
            info.assertIsDisplayed()
            orb.assertIsDisplayed()
            image.performTouchInput { swipeDown() }
            rule.runOnIdle { assertEquals(1, closes) }
        } finally { file.delete() }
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

    @Test fun libraryCanOpenAnNsfwDownloadWithoutAnAccount() {
        val context = rule.activity.applicationContext
        val file = File.createTempFile("library-fixture", ".png", context.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(48, 64, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = Uri.fromFile(file)
            val wallpaper = Wallpaper("local:$uri", Purity.NSFW, null, 48, 64)
            val fromLibrary = mutableStateOf(true)
            val model = ViewerViewModel(WallhavenRepository(SecureKeyStore(context)), DownloadWork(context),
                WallpaperApplyCache(context), context)
            rule.setContent {
                MaterialTheme {
                    WallpaperViewer(id = wallpaper.id, items = listOf(wallpaper),
                        settings = AppSettings(motion = "Off", preloadMode = "Off"), allowNsfw = false,
                        isFavorite = false, onToggleFavorite = {}, favoriteError = null,
                        onSelect = {}, onClose = {}, onTagSearch = {}, savedItemUri = uri,
                        setWindowProtection = {}, model = model, fromLibrary = fromLibrary.value)
                }
            }
            rule.onNodeWithContentDescription("Wallpaper ${wallpaper.id}").assertIsDisplayed()
            rule.runOnIdle { fromLibrary.value = false }
            rule.onNodeWithContentDescription("Wallpaper ${wallpaper.id}").assertDoesNotExist()
        } finally {
            file.delete()
        }
    }
}
