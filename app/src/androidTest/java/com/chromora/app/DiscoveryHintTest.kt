package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class DiscoveryHintTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun dismissingHintKeepsItHiddenWhenReopened() {
        val key = "test_${java.util.UUID.randomUUID()}"
        var visible by mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                if (visible) DiscoveryHint(key, "Context actions")
            }
        }
        rule.onNodeWithText("Context actions").assertIsDisplayed()
        rule.onNodeWithContentDescription("Dismiss hint").performClick()
        rule.onNodeWithText("Context actions").assertDoesNotExist()
        rule.runOnIdle { visible = false }
        rule.runOnIdle { visible = true }
        rule.onNodeWithText("Context actions").assertDoesNotExist()
        rule.activity.getSharedPreferences("discovery_hints", android.content.Context.MODE_PRIVATE).edit().remove(key).apply()
    }
}
