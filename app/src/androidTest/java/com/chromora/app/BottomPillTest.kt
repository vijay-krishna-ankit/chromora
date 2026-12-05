package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class BottomPillTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun destinationsSwitchSelection() {
        rule.setContent {
            var selected by remember { mutableStateOf("Home") }
            BottomPill(selected, onHome = { selected = "Home" }, onLibrary = { selected = "Library" }, onSettings = { selected = "Settings" })
        }
        rule.onNodeWithText("Home").assertIsSelected()
        rule.onNodeWithText("Library").performClick().assertIsSelected()
        rule.onNodeWithText("Settings").performClick().assertIsSelected()
        rule.onNodeWithText("Home").performClick().assertIsSelected()
    }
}
