package com.chromora.app.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ThemeMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun accentForegroundStaysReadableDuringThemeTransition() {
        var dark by mutableStateOf(false)
        val ratios = mutableListOf<Float>()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val colors = animatedThemeAccents(if (dark) darkColorScheme() else lightColorScheme(), enabled = true)
            SideEffect { ratios += colorContrast(colors.primary, colors.onPrimary) }
        }
        rule.runOnIdle { dark = true }
        repeat(16) { rule.mainClock.advanceTimeBy(16) }
        rule.runOnIdle { assertTrue(ratios.isNotEmpty() && ratios.all { it >= 4.5f }) }
        rule.mainClock.autoAdvance = true
    }
}
