package com.chromora.app.viewer

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ViewerLoadingTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun fastLoadsDoNotFlashAndSlowLoadsShowIndicator() {
        var loading by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent { DelayedViewerLoadingBar(loading = loading, animate = false) }
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithContentDescription("Loading").assertDoesNotExist()
        rule.runOnIdle { loading = false }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithContentDescription("Loading").assertDoesNotExist()
        rule.runOnIdle { loading = true }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        rule.runOnIdle { loading = false }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithContentDescription("Loading").assertDoesNotExist()
    }
}
