package com.chromora.app.account

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AccountContentTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun setupHelpAndConnectedActionsRemainAvailable() {
        var state by mutableStateOf(AccountState())
        var verified = ""
        var rechecked = 0
        var removed = 0
        var opened = 0
        rule.setContent { MaterialTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                AccountContent(state, "saved-secret", "today", { verified = it }, { rechecked++ }, { removed++ }, {}, { opened++ })
            }
        } }
        rule.onNodeWithText("Not connected").assertIsDisplayed()
        rule.onNodeWithText("Verify and save").assertIsNotEnabled()
        rule.onNodeWithText("API key").performTextInput("example-key")
        rule.onNodeWithText("Verify and save").assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals("example-key", verified) }
        rule.onNodeWithText("How to get your key").performScrollTo().performClick()
        rule.onNodeWithText("Open Wallhaven settings").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(1, opened); state = AccountState(connected = true, stored = true) }
        rule.onNodeWithText("Connected").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Verified today").assertExists()
        rule.onNodeWithText("Recheck key").performScrollTo().performClick()
        rule.onNodeWithText("Remove key").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(1, rechecked); assertEquals(1, removed) }
        rule.runOnIdle { state = AccountState(stored = true, verificationError = true, message = "Could not read the saved key. Remove it or try again.") }
        rule.onNodeWithText("Key needs attention").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Remove key").performScrollTo().assertIsDisplayed()
    }
}
