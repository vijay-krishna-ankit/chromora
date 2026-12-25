package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class LiquidDockSelectionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun drawnFallbackRendersWithoutRuntimeShader() {
        rule.setContent {
            Box(Modifier.size(48.dp).testTag("fallback")) {
                DockDropletSurface(Color.Blue, Color.White, 0.5f, 0.5f, Modifier.fillMaxSize(), useRuntimeShader = false)
            }
        }
        val image = rule.onNodeWithTag("fallback").captureToImage().toPixelMap()
        val center = image[image.width / 2, image.height / 2]
        assertTrue(center.alpha > 0.99f && center.blue > center.red)
    }

    @Test fun selectionUsesSolidThemeColor() {
        val scale = rule.density.density
        rule.setContent {
            Box(Modifier.size(48.dp).background(Color.Red).testTag("lens_background")) {
                LiquidDockSelection(Rect(0f, 0f, 48f * scale, 48f * scale), Color.Blue, Color.White, 0.5f, 0.5f, false)
            }
        }
        val pixels = rule.onNodeWithTag("lens_background").captureToImage().toPixelMap()
        val center = pixels[pixels.width / 2, pixels.height / 2]
        assertTrue("The selection should cover the underlying surface: $center", center.blue > 0.95f && center.red < 0.05f)
        assertTrue("The lens should add a visible tint", center.blue > 0.02f)
    }
    @Test fun stretchesSqueezesAndRetargetsAcrossDifferentWidths() {
        val scale = rule.density.density
        fun rect(left: Float, right: Float) = Rect(left * scale, 0f, right * scale, 48f * scale)
        var target by mutableStateOf(rect(0f, 48f))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.size(width = 260.dp, height = 48.dp).testTag("container")) {
                LiquidDockSelection(target, Color.Blue, Color.White, 0.5f, 0.5f, true)
            }
        }
        fun highlight() = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        val initial = highlight()
        rule.runOnIdle { target = rect(160f, 232f) }
        rule.mainClock.advanceTimeBy(120)
        val moving = highlight()
        assertTrue(moving.width > initial.width + 5f * scale)
        assertTrue(moving.height < initial.height - scale)
        rule.runOnIdle { target = rect(55f, 115f) }
        rule.mainClock.advanceTimeByFrame()
        val redirected = highlight()
        assertTrue(abs(redirected.left - moving.left) < 30f * scale)
        rule.mainClock.advanceTimeBy(2500)
        val end = highlight()
        val parent = rule.onNodeWithTag("container").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(end.left - parent.left - 55f * scale) < 2f)
        assertTrue(abs(end.width - 60f * scale) < 2f)
        assertTrue(abs(end.height - 48f * scale) < 2f)
        rule.mainClock.autoAdvance = true
    }

    @Test fun reducedMotionPlacesBothEdgesImmediately() {
        val scale = rule.density.density
        var target by mutableStateOf(Rect(0f, 0f, 48f * scale, 48f * scale))
        rule.setContent {
            Box(Modifier.size(width = 260.dp, height = 48.dp).testTag("container")) {
                LiquidDockSelection(target, Color.Blue, Color.White, 0.5f, 0.5f, false)
            }
        }
        rule.runOnIdle { target = Rect(120f * scale, 0f, 192f * scale, 48f * scale) }
        val result = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        val parent = rule.onNodeWithTag("container").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(result.left - parent.left - 120f * scale) < 2f)
        assertTrue(abs(result.width - 72f * scale) < 2f)
        assertTrue(abs(result.height - 48f * scale) < 2f)
    }

    @Test fun arrivingBlobCompressesBeforeItSettles() {
        val scale = rule.density.density
        var target by mutableStateOf(Rect(0f, 0f, 48f * scale, 48f * scale))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.size(width = 260.dp, height = 48.dp)) {
                LiquidDockSelection(target, Color.Blue, Color.White, 0.5f, 0.5f, true)
            }
        }
        rule.runOnIdle { target = Rect(140f * scale, 0f, 188f * scale, 48f * scale) }
        val frames = (1..18).map {
            rule.mainClock.advanceTimeBy(40)
            rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        }
        assertTrue("Expected a short compression on arrival", frames.any { it.width < 47.5f * scale })
        assertTrue("The lens should remain bounded during travel", frames.all { it.width <= 48f * 1.22f * scale + 2f })
        rule.mainClock.advanceTimeBy(2000)
        val end = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(end.width - 48f * scale) < 2f)
        rule.mainClock.autoAdvance = true
    }
}
