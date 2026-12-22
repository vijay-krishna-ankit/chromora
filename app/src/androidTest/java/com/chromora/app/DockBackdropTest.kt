package com.chromora.app

import androidx.activity.ComponentActivity
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.test.filters.SdkSuppress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.data.Purity
import com.chromora.app.privacy.ProtectedImageGate
import com.chromora.app.settings.resolveThemeSurfaces
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class DockBackdropTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test @SdkSuppress(minSdkVersion = 33) fun refractionShaderCompiles() {
        val shader = RuntimeShader(LIQUID_SHADER)
        shader.setFloatUniform("resolution", 200f, 100f)
        shader.setFloatUniform("strength", 9f)
        assertNotNull(RenderEffect.createRuntimeShaderEffect(shader, "content"))
        assertNotNull(RuntimeShader(ADAPTIVE_ICON_SHADER))
    }

    @Test fun liquidBackdropBlursRenderedContent() {
        var rightColor by mutableStateOf(Color.Blue)
        var frost by mutableStateOf(0)
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.size(200.dp)) {
                Row(Modifier.fillMaxSize().dockBackdropSource(backdrop)) {
                    Box(Modifier.weight(1f).fillMaxSize().background(Color.Red))
                    Box(Modifier.weight(1f).fillMaxSize().background(rightColor))
                }
                Box(Modifier.align(Alignment.Center).size(100.dp).testTag("liquid_backdrop")) {
                    LiquidDockBackdrop(backdrop, Color.Black, Modifier.matchParentSize(), frost = frost, refraction = 0)
                }
            }
        }
        rule.waitForIdle()
        val clear = rule.onNodeWithTag("liquid_backdrop").captureToImage().toPixelMap()
        val clearSample = clear[clear.width / 2 + with(rule.density) { 3.dp.roundToPx() }, clear.height / 2]
        assertTrue("Zero frost should keep the boundary sharp, got $clearSample", clearSample.red < 0.03f && clearSample.blue > 0.95f)
        rule.runOnIdle { frost = 50 }
        val image = rule.onNodeWithTag("liquid_backdrop").captureToImage().toPixelMap()
        val sampleX = image.width / 2 + with(rule.density) { 3.dp.roundToPx() }
        val center = image[sampleX, image.height / 2]
        assertTrue("Expected blurred red and blue at the boundary, got $center", center.red > 0.03f && center.blue > 0.03f)
        rule.runOnIdle { rightColor = Color.Green }
        val updated = rule.onNodeWithTag("liquid_backdrop").captureToImage().toPixelMap()
        val changed = updated[sampleX, updated.height / 2]
        assertTrue("Backdrop should follow changes to the rendered content, got $changed", changed.green > 0.03f && changed.blue < 0.03f)
    }

    @Test fun clearGlassKeepsTheBackdropSharp() {
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.size(200.dp)) {
                Row(Modifier.fillMaxSize().dockBackdropSource(backdrop)) {
                    Box(Modifier.weight(1f).fillMaxSize().background(Color.Red))
                    Box(Modifier.weight(1f).fillMaxSize().background(Color.Blue))
                }
                Box(Modifier.align(Alignment.Center).size(100.dp).testTag("clear_backdrop")) {
                    LiquidDockBackdrop(backdrop, Color.Black, Modifier.matchParentSize())
                }
            }
        }
        val image = rule.onNodeWithTag("clear_backdrop").captureToImage().toPixelMap()
        val sampleX = image.width / 2 + with(rule.density) { 3.dp.roundToPx() }
        val pixel = image[sampleX, image.height / 2]
        assertTrue("Clear glass should keep the boundary sharp, got $pixel", pixel.blue > 0.95f && pixel.red < 0.03f)
    }

    @Test @SdkSuppress(minSdkVersion = 33) fun clearGlassRefractsAtItsEdge() {
        var strength by mutableStateOf(0)
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.size(200.dp)) {
                Column(Modifier.fillMaxSize().dockBackdropSource(backdrop)) {
                    Box(Modifier.fillMaxWidth().height(55.dp).background(Color.Red))
                    Box(Modifier.fillMaxSize().background(Color.Blue))
                }
                Box(Modifier.align(Alignment.Center).size(100.dp).testTag("refracted_backdrop")) {
                    LiquidDockBackdrop(backdrop, Color.Black, Modifier.matchParentSize(), refraction = strength)
                }
            }
        }
        val image = rule.onNodeWithTag("refracted_backdrop").captureToImage().toPixelMap()
        val nearTop = with(rule.density) { 3.dp.roundToPx() }
        val initial = image[image.width / 2, nearTop]
        assertTrue("Zero refraction should preserve the red area, got $initial", initial.red > 0.8f && initial.blue < 0.1f)
        rule.runOnIdle { strength = 50 }
        val changed = rule.onNodeWithTag("refracted_backdrop").captureToImage().toPixelMap()
        val pixel = changed[changed.width / 2, nearTop]
        assertTrue("The edge should refract the blue area into the red area, got $pixel", pixel.blue > 0.8f && pixel.red < 0.1f)
    }

    @Test fun liquidBackdropDoesNotExposeUnknownImage() {
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.size(200.dp)) {
                Box(Modifier.fillMaxSize().dockBackdropSource(backdrop)) {
                    ProtectedImageGate(Purity.UNKNOWN, allowed = true, options = PrivacyOptions(), viewer = true) {
                        Box(Modifier.fillMaxSize().background(Color.Red))
                    }
                }
                Box(Modifier.align(Alignment.Center).size(100.dp).testTag("protected_backdrop")) {
                    LiquidDockBackdrop(backdrop, Color.Black, Modifier.matchParentSize())
                }
            }
        }
        val image = rule.onNodeWithTag("protected_backdrop").captureToImage().toPixelMap()
        val center = image[image.width / 2, image.height / 2]
        assertTrue("Unknown image leaked through the dock: $center", center.red - center.green < 0.2f)
    }

    @Test fun radialGlassSamplesTheProtectedBackdropAcrossPopupWindows() {
        var background by mutableStateOf(Color.Red)
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().dockBackdropSource(backdrop).background(background))
                Box(Modifier.align(Alignment.Center)) {
                    RadialOrbMenu(listOf(DockOrbAction("Sample action") {}), orbOnLeft = false,
                        expanded = true, motionEnabled = false, backdrop = backdrop, frost = 0, refraction = 0, onDismiss = {})
                }
            }
        }
        fun sample(): Color {
            val pixels = rule.onNodeWithContentDescription("Sample action").captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 5]
        }
        val red = sample()
        assertTrue("Glass action should show its red backdrop, got $red", red.red > red.green + 0.2f)
        rule.runOnIdle { background = Color.Green }
        val green = sample()
        assertTrue("Glass action should follow its green backdrop, got $green", green.green > green.red + 0.2f)
    }

    @Test @SdkSuppress(minSdkVersion = 33) fun adaptiveIconChangesWithTheBackdrop() {
        var background by mutableStateOf(Color.White)
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            Box(Modifier.size(120.dp)) {
                Box(Modifier.fillMaxSize().dockBackdropSource(backdrop).background(background))
                Box(Modifier.align(Alignment.Center).testTag("adaptive_icon")) {
                    AdaptiveDockIcon(R.drawable.ic_library, null, Color.Red, backdrop)
                }
            }
        }
        fun extremes(): Pair<Float, Float> {
            val image = rule.onNodeWithTag("adaptive_icon").captureToImage().toPixelMap()
            val luminances = (0 until image.width).flatMap { x -> (0 until image.height).map { y ->
                val color = image[x, y]; (color.red + color.green + color.blue) / 3f
            } }
            return luminances.min() to luminances.max()
        }
        val light = extremes()
        assertTrue("Expected a dark icon on a light background: $light", light.first < 0.35f)
        rule.runOnIdle { background = Color.Black }
        val dark = extremes()
        assertTrue("Expected a light icon on a dark background: $dark", dark.second > 0.85f)
    }

    @Test @SdkSuppress(minSdkVersion = 33) fun navigationIconsFollowContentAndTheUnderlyingPageBackground() {
        var showImageContent by mutableStateOf(true)
        var appearance by mutableStateOf("Light")
        rule.setContent {
            val layer = rememberGraphicsLayer()
            val backdrop = remember(layer) { DockBackdrop(layer) }
            val context = LocalContext.current
            val base = if (appearance == "Light") dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
            val scheme = resolveThemeSurfaces(base, appearance)
            MaterialTheme(colorScheme = scheme) {
                Box(Modifier.size(300.dp, 160.dp)) {
                    Box(Modifier.fillMaxSize().dockBackdropSource(backdrop).background(scheme.background)) {
                        Box(Modifier.fillMaxSize().background(if (!showImageContent) Color.Transparent else if (appearance == "Light") Color.Black else Color.White))
                    }
                    BottomPill(selected = "Home", onHome = {}, onLibrary = {}, onSettings = {},
                        modifier = Modifier.align(Alignment.BottomCenter), motionEnabled = false,
                        orb = DockOrb("Search", R.drawable.ic_search, {}, emptyList()), orbSelected = true,
                        backdrop = backdrop, frost = 30, refraction = 50)
                }
            }
        }
        fun iconBrightness(): Pair<Float, Float> {
            val image = rule.onNodeWithContentDescription("Home").captureToImage().toPixelMap()
            val values = (0 until image.width).flatMap { x -> (0 until image.height).map { y ->
                val c = image[x, y]; (c.red + c.green + c.blue) / 3f
            } }
            return values.min() to values.max()
        }
        for (mode in listOf("Light", "Dark", "AMOLED")) {
            rule.runOnIdle { appearance = mode; showImageContent = true }
            val content = iconBrightness()
            if (mode == "Light") assertTrue("$mode: expected a light icon over dark content: $content", content.second > 0.8f)
            else assertTrue("$mode: expected a dark icon over light content: $content", content.first < 0.4f)
            rule.runOnIdle { showImageContent = false }
            val page = iconBrightness()
            if (mode == "Light") assertTrue("$mode: expected a dark icon over the page: $page", page.first < 0.4f)
            else assertTrue("$mode: expected a light icon over the page: $page", page.second > 0.8f)
        }
    }
}
