package com.chromora.app.viewer

import android.content.Context
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class WallpaperApplyDialogTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun guidesContrastWithLightAndDarkAreas() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("guide-contrast-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(200, 400, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.BLACK)
            android.graphics.Canvas(bitmap).drawRect(100f, 0f, 200f, 400f, android.graphics.Paint().apply { color = android.graphics.Color.WHITE })
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, sensitive = false, onClose = {}, onApplied = {}) } }
            rule.waitUntil(5000) {
                val pixels = rule.onNodeWithTag("wallpaper-apply-viewport").captureToImage().toPixelMap()
                pixels[pixels.width * 3 / 4, pixels.height / 4].red > 0.9f
            }
            val pixels = rule.onNodeWithTag("wallpaper-apply-viewport").captureToImage().toPixelMap()
            val y = pixels.height / 3
            val leftHasLight = (pixels.width / 8 until pixels.width * 3 / 8).any { x ->
                (-2..2).any { dy -> pixels[x, y + dy].red > 0.7f }
            }
            val rightHasDark = (pixels.width * 5 / 8 until pixels.width * 7 / 8).any { x ->
                (-2..2).any { dy -> pixels[x, y + dy].red < 0.3f }
            }
            assertTrue("Guide should be light on black", leftHasLight)
            assertTrue("Guide should be dark on white", rightHasDark)
        } finally { file.delete() }
    }

    @Test fun previewMatchesScreenAndTargetsCanBeSelectedIndependently() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("apply-test-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, sensitive = false, onClose = {}, onApplied = {}) } }
            rule.waitUntil(5000) { runCatching { rule.onNodeWithText("Set wallpaper").assertIsEnabled() }.isSuccess }
            val frame = rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot
            val screen = context.getSystemService(Context.WINDOW_SERVICE).let { it as WindowManager }.maximumWindowMetrics.bounds
            assertEquals(screen.width().toFloat() / screen.height(), frame.width / frame.height, 0.01f)
            rule.onNodeWithText("Rule of thirds ▾").performClick()
            listOf("Rule of thirds", "Square grid", "Diagonal + square", "Golden ratio", "Center cross", "4 × 4 grid", "5 × 5 grid", "Diagonal cross", "Center circles", "Golden spiral", "10% margins", "Off").forEach {
                rule.onNodeWithText(it, useUnmergedTree = true).assertExists()
            }
            rule.onNodeWithText("Golden ratio").performClick()
            rule.onNodeWithText("Golden ratio ▾").assertIsDisplayed().performClick()
            rule.onNodeWithText("Center circles").performScrollTo().performClick()
            rule.onNodeWithText("Center circles ▾").assertIsDisplayed().performClick()
            rule.onNodeWithText("Golden spiral").performScrollTo().performClick()
            rule.onNodeWithText("Golden spiral ▾").assertIsDisplayed().performClick()
            rule.onNodeWithText("10% margins").performScrollTo().performClick()
            rule.onNodeWithText("10% margins ▾").assertIsDisplayed().performClick()
            rule.onNodeWithText("Off").performScrollTo().performClick()
            rule.onNodeWithText("Off ▾").assertIsDisplayed()
            rule.onNodeWithText("Both").assertDoesNotExist()
            rule.onNodeWithText("System crop").assertDoesNotExist()
            rule.onNodeWithText("Home").performClick()
            rule.onNodeWithText("Set wallpaper").assertIsNotEnabled()
            rule.onNodeWithText("Lock").performClick()
            rule.onNodeWithText("Set wallpaper").assertIsEnabled()
            rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
            rule.onNodeWithText("200%").assertIsDisplayed()
        } finally { file.delete() }
    }

    @Test fun rotationIsOptInAndRespondsToTwoFingerTwist() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("apply-test-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.RED)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            var enabled by mutableStateOf(false)
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, sensitive = false, onClose = {}, onApplied = {}, enableRotation = enabled) } }
            rule.onNodeWithText("Rotation:", substring = true).assertDoesNotExist()
            rule.runOnIdle { enabled = true }
            rule.onNodeWithText("Rotation: 0° · two-finger twist").assertIsDisplayed()
            rule.waitUntil(5000) {
                val pixels = rule.onNodeWithTag("wallpaper-apply-viewport").captureToImage().toPixelMap()
                pixels[pixels.width / 2, pixels.height / 2].red > 0.7f
            }
            rule.onNodeWithTag("wallpaper-apply-viewport").performTouchInput {
                val radius = width * 0.25f
                val middle = center
                down(0, Offset(middle.x - radius, middle.y))
                down(1, Offset(middle.x + radius, middle.y))
                for (degrees in 10..60 step 10) {
                    val radians = Math.toRadians(degrees.toDouble())
                    val dx = (radius * cos(radians)).toFloat()
                    val dy = (radius * sin(radians)).toFloat()
                    updatePointerTo(0, Offset(middle.x - dx, middle.y - dy))
                    updatePointerTo(1, Offset(middle.x + dx, middle.y + dy))
                    move()
                }
                up(1); up(0)
            }
            rule.onNodeWithText("Rotation: 0° · two-finger twist").assertDoesNotExist()
            rule.onNodeWithText("Rotation:", substring = true).assertIsDisplayed()
        } finally { file.delete() }
    }
}
