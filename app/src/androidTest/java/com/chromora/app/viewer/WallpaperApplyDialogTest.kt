package com.chromora.app.viewer

import android.content.Context
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.toPixelMap
import com.chromora.app.settings.AppSettings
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

    @Test fun guidePickerShowsOnlySelectedGuidesAndAlwaysAllowsOff() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("selected-guides-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            var settings by mutableStateOf(AppSettings(wallpaperGuides = setOf("SQUARE"), wallpaperGestureHint = false))
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, false, {}, {}, dockSettings = settings) } }
            rule.onNodeWithText("Drag to position · pinch to zoom").assertDoesNotExist()
            rule.onNodeWithText("Guide").performClick()
            rule.onNodeWithText("Square grid ▾").performClick()
            rule.onNodeWithText("Square grid").assertExists()
            rule.onNodeWithText("Off").assertExists()
            rule.onNodeWithText("Rule of thirds").assertDoesNotExist()
            rule.onNodeWithText("Done").performClick()
            rule.runOnIdle { settings = settings.copy(wallpaperGuides = emptySet()) }
            rule.onNodeWithText("Off ▾").assertExists()
        } finally { file.delete() }
    }

    @Test fun rotationTargetsUseTheCorrectDestinationFlags() {
        val system = android.app.WallpaperManager.FLAG_SYSTEM
        val lock = android.app.WallpaperManager.FLAG_LOCK
        assertEquals(listOf(WallpaperRotationTarget(system, 30f), WallpaperRotationTarget(lock, -20f)), wallpaperRotationTargets(true, true, 30f, -20f))
        assertEquals(listOf(WallpaperRotationTarget(system or lock, 30f)), wallpaperRotationTargets(true, true, 30f, 30f))
        assertEquals(listOf(WallpaperRotationTarget(lock, -20f)), wallpaperRotationTargets(false, true, 30f, -20f))
        assertTrue(wallpaperRotationTargets(false, false, 30f, -20f).isEmpty())
    }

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
            bitmap.eraseColor(android.graphics.Color.BLUE)
            android.graphics.Canvas(bitmap).drawRect(0f, 0f, 50f, 200f, android.graphics.Paint().apply { color = android.graphics.Color.RED })
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, sensitive = false, onClose = {}, onApplied = {}) } }
            rule.waitUntil(5000) { runCatching { rule.onNodeWithText("Next").assertIsEnabled() }.isSuccess }
            val frame = rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot
            val screen = context.getSystemService(Context.WINDOW_SERVICE).let { it as WindowManager }.maximumWindowMetrics.bounds
            assertEquals(screen.width().toFloat() / screen.height(), frame.width / frame.height, 0.01f)
            assertTrue("Preview should use most of the screen height", frame.height > screen.height() * 0.90f)
            rule.onNodeWithText("Guide").performClick()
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
            val originalFrame = rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot
            rule.onNodeWithText("Guide").performClick()
            rule.onNodeWithText("Zoom").performClick()
            rule.onNodeWithContentDescription("Wallpaper zoom").performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
            rule.onNodeWithText("200%").assertIsDisplayed()
            fun sampleImage(): List<Int> {
                val image = rule.onNodeWithTag("wallpaper-apply-viewport").captureToImage().toPixelMap()
                return (1..3).flatMap { y -> (1..3).map { x -> image[image.width * x / 4, image.height * y / 4].hashCode() } }
            }
            val framedPixels = sampleImage()
            rule.onNodeWithText("Full preview").performClick()
            rule.onNodeWithText("Back to editing").assertIsDisplayed()
            rule.onNodeWithText("Close").assertDoesNotExist()
            assertEquals("Hiding controls should not change the crop", framedPixels, sampleImage())
            assertEquals(originalFrame, rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot)
            rule.onNodeWithText("Back to editing").performClick()
            rule.onNodeWithText("Next").performClick()
            rule.onNodeWithText("Choose where to apply").assertIsDisplayed()
            androidx.test.espresso.Espresso.pressBack()
            rule.onNodeWithText("Next").assertIsDisplayed().performClick()
            rule.onNodeWithText("Choose where to apply").assertIsDisplayed()
            assertEquals("The visible crop should stay fixed during destination selection", framedPixels.take(6), sampleImage().take(6))
            assertEquals(originalFrame, rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot)
            rule.onNodeWithText("Both").assertDoesNotExist()
            rule.onNodeWithText("System crop").assertDoesNotExist()
            rule.onNodeWithText("Home").assertIsSelected()
            rule.onNodeWithText("Lock").assertIsNotSelected().performClick().assertIsSelected()
            rule.onNodeWithText("Home").performClick().assertIsNotSelected()
            rule.onNodeWithText("Lock").performClick().assertIsNotSelected()
            rule.onNodeWithText("Set wallpaper").assertIsNotEnabled()
            rule.onNodeWithText("Lock").performClick().assertIsSelected()
            rule.onNodeWithText("Set wallpaper").assertIsEnabled()
            rule.onNodeWithText("Back").performClick()
            rule.onNodeWithText("Zoom").performClick()
            rule.onNodeWithText("200%").assertIsDisplayed()
            rule.onNodeWithText("Full preview").performClick()
            assertEquals("Returning from destination selection should preserve the full crop", framedPixels, sampleImage())
            assertEquals(originalFrame, rule.onNodeWithTag("wallpaper-apply-viewport").fetchSemanticsNode().boundsInRoot)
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
            rule.onNodeWithText("Zoom").performClick()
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
    @Test fun independentRotationIsOfferedOnlyForBothScreensAndKeepsAnglesSeparate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("independent-rotation-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.RED)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            var enabled by mutableStateOf(false)
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, false, {}, {}, enableRotation = enabled) } }
            rule.waitUntil(5000) { runCatching { rule.onNodeWithText("Next").assertIsEnabled() }.isSuccess }
            rule.onNodeWithText("Next").performClick()
            rule.onNodeWithText("Lock").performClick()
            rule.onNodeWithText("Rotate each screen independently").assertDoesNotExist()
            rule.runOnIdle { enabled = true }
            rule.onNodeWithText("Rotate each screen independently").assertIsDisplayed()
            rule.onNodeWithText("Lock").performClick()
            rule.onNodeWithText("Rotate each screen independently").assertDoesNotExist()
            rule.onNodeWithText("Lock").performClick()
            rule.onNodeWithText("Home: 0°").performClick()
            rule.onNodeWithText("Editing Home rotation:", substring = true).assertIsDisplayed()
            rule.onNodeWithTag("wallpaper-apply-viewport").performTouchInput {
                val radius = width * 0.25f; val middle = center
                down(0, Offset(middle.x - radius, middle.y)); down(1, Offset(middle.x + radius, middle.y))
                for (degrees in 10..60 step 10) {
                    val radians = Math.toRadians(degrees.toDouble())
                    val dx = (radius * cos(radians)).toFloat(); val dy = (radius * sin(radians)).toFloat()
                    updatePointerTo(0, Offset(middle.x - dx, middle.y - dy))
                    updatePointerTo(1, Offset(middle.x + dx, middle.y + dy)); move()
                }
                up(1); up(0)
            }
            rule.onNodeWithText("Next").performClick()
            rule.onNodeWithText("Home: 0°").assertDoesNotExist()
            rule.onNodeWithText("Lock: 0°").performClick()
            rule.onNodeWithText("Editing Lock rotation: 0°", substring = true).assertIsDisplayed()
            rule.onNodeWithText("Next").performClick()
            rule.onNodeWithText("Home: 0°").assertDoesNotExist()
            rule.onNodeWithText("Lock: 0°").assertIsDisplayed()
        } finally { file.delete() }
    }

    @Test fun floatingControlsFollowGlassAndSolidDockSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("dock-settings-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.RED)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            var settings by mutableStateOf(AppSettings(dockGlassStyle = "Glass", dockTint = 0, dockFrost = 0, dockRefraction = 0))
            rule.setContent { MaterialTheme { WallpaperApplyDialog(uri, false, {}, {}, dockSettings = settings) } }
            rule.waitUntil(5000) { runCatching { rule.onNodeWithText("Next").assertIsEnabled() }.isSuccess }
            fun pixels(): List<Int> {
                val image = rule.onNodeWithTag("wallpaper-controls").captureToImage().toPixelMap()
                return (0 until image.height step 3).flatMap { y -> (0 until image.width step 3).map { x -> image[x, y].hashCode() } }
            }
            val clear = pixels()
            rule.runOnIdle { settings = settings.copy(dockTint = 100, dockFrost = 60, dockRefraction = 75) }
            val tinted = pixels()
            org.junit.Assert.assertNotEquals("Glass settings should update control styling", clear, tinted)
            rule.runOnIdle { settings = settings.copy(dockGlassStyle = "Solid") }
            val solid = pixels()
            org.junit.Assert.assertNotEquals("Control styling should follow dock settings", clear, solid)
        } finally { file.delete() }
    }
    @Test fun controlsRemainAccessibleWithLargerText() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "wallpaper_apply").apply { mkdirs() }
        val file = File.createTempFile("large-text-", ".png", directory)
        try {
            val bitmap = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.BLUE)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", file)
            val density = rule.density.density
            rule.setContent { CompositionLocalProvider(LocalDensity provides Density(density, 1.5f)) {
                MaterialTheme { WallpaperApplyDialog(uri, false, {}, {}) }
            } }
            rule.waitUntil(5000) { runCatching { rule.onNodeWithText("Next").assertIsEnabled() }.isSuccess }
            listOf("Guide", "Zoom", "Full preview", "Next").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
            rule.onNodeWithText("Next").performClick()
            rule.onNodeWithText("Home").assertIsDisplayed()
            rule.onNodeWithText("Lock").assertIsDisplayed()
            rule.onNodeWithText("Set wallpaper").assertIsDisplayed()
        } finally { file.delete() }
    }
}
