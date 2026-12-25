package com.chromora.app.privacy

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.data.Purity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProtectedImageGateTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun blurredThumbnailOpensDirectlyAndExcludedContentIsRemoved() {
        var allowed by mutableStateOf(true)
        var opened = false
        rule.setContent {
            Box(Modifier.size(200.dp)) {
                ProtectedImageGate(Purity.NSFW, allowed, PrivacyOptions(), viewer = false, onOpen = { opened = true }) {
                    Text("Synthetic fixture")
                }
            }
        }
        rule.onNode(hasClickAction()).performClick()
        rule.runOnIdle { assertTrue(opened); allowed = false }
        rule.onNodeWithText("Synthetic fixture").assertDoesNotExist()
    }

    @Test fun viewerShowsPermittedSensitiveContentAndUnknownStaysHidden() {
        var purity by mutableStateOf(Purity.SKETCHY)
        rule.setContent {
            Box(Modifier.size(200.dp)) {
                ProtectedImageGate(purity, true, PrivacyOptions(), viewer = true) { Text("Synthetic fixture") }
            }
        }
        rule.onNodeWithText("Synthetic fixture").assertIsDisplayed()
        rule.runOnIdle { purity = Purity.UNKNOWN }
        rule.onNodeWithText("Synthetic fixture").assertDoesNotExist()
    }

    @Test fun unknownLocalFileIsVisibleOnlyInViewer() {
        var viewer by mutableStateOf(false)
        var visible = true
        rule.setContent {
            Box(Modifier.size(200.dp)) {
                ProtectedImageGate(Purity.UNKNOWN, true, PrivacyOptions(), viewer = viewer, localFile = true,
                    onVisibilityChanged = { visible = it }) { Text("Local fixture") }
            }
        }
        rule.runOnIdle { assertTrue(!visible); viewer = true }
        rule.onNodeWithText("Local fixture").assertIsDisplayed()
        rule.runOnIdle { assertTrue(visible) }
    }
    @Test fun animatedPressDoesNotRevealUnknownContent() {
        var visible = true
        rule.setContent {
            Box(Modifier.size(200.dp)) {
                ProtectedImageGate(Purity.UNKNOWN, true, PrivacyOptions(), viewer = false, onOpen = {},
                    onVisibilityChanged = { visible = it }, motionEnabled = true) {
                    Text("Private fixture")
                }
            }
        }
        rule.onNode(hasClickAction()).performTouchInput { down(center); advanceEventTime(100) }
        rule.runOnIdle { assertTrue(!visible) }
        rule.onNode(hasClickAction()).performTouchInput { up() }
    }
}
