package com.chromora.app

import android.animation.ValueAnimator
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.chromora.app.settings.SettingsRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class ThemedLoadingTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun themedLoadersRemainDistinctAndStillWhenMotionIsOff() {
        var theme by mutableIntStateOf(0)
        rule.setContent {
            Box(Modifier.wrapContentSize().background(Color(0xFF777777))) {
                ChromoraLoadingBar(animate = false, iconTheme = theme)
            }
        }
        fun pixels(): List<Int> {
            val image = rule.onNodeWithContentDescription("Loading").captureToImage().toPixelMap()
            return (0 until image.height).flatMap { y -> (0 until image.width).map { x -> image[x, y].hashCode() } }
        }
        val images = mutableListOf<List<Int>>()
        for (icon in SettingsRepository.appIconChoices) {
            rule.runOnIdle { theme = icon }
            val first = pixels()
            rule.mainClock.advanceTimeBy(500)
            val second = pixels()
            assertTrue("Theme $icon should remain still with motion off", first == second)
            assertTrue("Theme $icon should draw visible artwork", first.distinct().size > 2)
            assertFalse("Theme $icon should have a distinct design", images.contains(first))
            images.add(first)
        }
    }

    @Test fun alternateLoadersAnimate() {
        assumeTrue(ValueAnimator.areAnimatorsEnabled())
        var theme by mutableIntStateOf(1)
        rule.mainClock.autoAdvance = false
        rule.setContent { ChromoraLoadingBar(animate = true, iconTheme = theme) }
        fun pixels(): List<Int> {
            val image = rule.onNodeWithContentDescription("Loading").captureToImage().toPixelMap()
            return (0 until image.height).flatMap { y -> (0 until image.width).map { x -> image[x, y].hashCode() } }
        }
        for (icon in SettingsRepository.appIconChoices.filter { it != 0 }) {
            rule.runOnIdle { theme = icon }
            rule.mainClock.advanceTimeBy(100)
            val first = pixels()
            rule.mainClock.advanceTimeBy(350)
            assertFalse("Theme $icon should animate", first == pixels())
        }
    }
}
