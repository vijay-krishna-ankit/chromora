package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class ChromoraToggleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun switchSupportsClickDragAndThemeChanges() {
        var checked by mutableStateOf(false)
        var dark by mutableStateOf(false)
        rule.setContent {
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color.Cyan) else lightColorScheme(primary = Color.Blue)) {
                ChromoraToggle(checked, { checked = it }, Modifier.testTag("toggle"), motionEnabled = false)
            }
        }
        val toggle = rule.onNodeWithTag("toggle")
        toggle.assertIsOff().performClick().assertIsOn()
        val light = toggle.captureToImage().toPixelMap().let { it[it.width / 4, it.height / 2] }
        rule.runOnIdle { dark = true }
        val themed = toggle.captureToImage().toPixelMap().let { it[it.width / 4, it.height / 2] }
        assertNotEquals(light, themed)
        toggle.performTouchInput { swipeLeft() }.assertIsOff()
        toggle.performTouchInput { swipeRight() }.assertIsOn()
    }

    @Test fun disabledToggleCannotChange() {
        var checked by mutableStateOf(false)
        rule.setContent { MaterialTheme { ChromoraToggle(checked, { checked = it }, Modifier.testTag("toggle"), enabled = false) } }
        rule.onNodeWithTag("toggle").assertIsNotEnabled().assertIsOff()
    }

    @Test fun pressFeedbackStaysInsideTheCapsule() {
        var checked by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                Box(Modifier.background(Color.White)) {
                    ChromoraToggle(checked, { checked = it }, Modifier.testTag("toggle"), motionEnabled = false)
                }
            }
        }
        val toggle = rule.onNodeWithTag("toggle")
        val before = toggle.captureToImage().toPixelMap().let { it[it.width / 2, 1] }
        toggle.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(400)
        val pressed = toggle.captureToImage().toPixelMap().let { it[it.width / 2, 1] }
        org.junit.Assert.assertEquals("Press feedback must not draw outside the track", before, pressed)
        toggle.performTouchInput { up() }
        toggle.assertIsOn()
    }
}
