package com.chromora.app.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CustomThemeEditorTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun cancelDiscardsDraftAndApplyCommitsPointSelection() {
        val visible = mutableStateOf(true)
        var applied: List<ThemePoint>? = null
        rule.setContent { MaterialTheme {
            if (visible.value) CustomThemeDialog(emptyList(), emptyList(), 260, CustomThemeStyle(),
                onApply = { points, _, _, done -> applied = points; done(true) }, onDismiss = { visible.value = false })
        } }
        rule.onNodeWithText("Double").performScrollTo().performClick()
        rule.onNodeWithText("Cancel").performClick()
        rule.runOnIdle { assertNull(applied); visible.value = true }
        rule.onNodeWithText("3-point").performScrollTo().performClick()
        rule.onNodeWithText("Apply theme").performClick()
        rule.runOnIdle { assertEquals(3, applied?.size); assertFalse(visible.value) }
    }
    @Test fun movingWheelUpdatesPopupBeforeApply() {
        var applied = false
        rule.setContent { MaterialTheme {
            CustomThemeDialog(emptyList(), emptyList(), 260, CustomThemeStyle(),
                onApply = { _, _, _, done -> applied = true; done(true) }, onDismiss = {})
        } }
        val popup = rule.onNodeWithTag("custom-theme-popup")
        val before = popup.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        rule.onNodeWithTag("custom-color-wheel").performScrollTo().performTouchInput {
            click(Offset(width * 0.8f, height * 0.5f))
        }
        val after = popup.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertNotEquals(before, after)
        assertFalse(applied)
    }
    @Test fun modeSwitchChangesDraftAndIsAppliedOnlyOnCommit() {
        var appliedMode: String? = null
        rule.setContent { MaterialTheme {
            CustomThemeDialog(emptyList(), emptyList(), 260, CustomThemeStyle(), appearance = "Light",
                onApply = { _, _, mode, done -> appliedMode = mode; done(true) }, onDismiss = {})
        } }
        rule.onNodeWithContentDescription("Dark mode").performClick()
        assertNull(appliedMode)
        assertTrue(rule.onNodeWithTag("custom-theme-popup").fetchSemanticsNode().config[SemanticsProperties.StateDescription].endsWith(", Dark"))
        rule.onNodeWithText("Apply theme").performClick()
        rule.runOnIdle { assertEquals("Dark", appliedMode) }
    }
    @Test fun amoledModeRestrictsPaletteToOnePoint() {
        var appliedMode: String? = null
        var appliedCount = 0
        rule.setContent { MaterialTheme {
            CustomThemeDialog(emptyList(), emptyList(), 260, CustomThemeStyle(), appearance = "Dark",
                onApply = { points, _, mode, done -> appliedMode = mode; appliedCount = points.size; done(true) }, onDismiss = {})
        } }
        rule.onNodeWithText("3-point").performScrollTo().performClick()
        rule.onNodeWithContentDescription("AMOLED background").performClick()
        rule.onNodeWithText("Double").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("3-point").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Dark mode").performClick()
        rule.onNodeWithText("3-point").performScrollTo().assertIsEnabled().performClick()
        rule.onNodeWithContentDescription("AMOLED background").performClick()
        rule.onNodeWithText("Apply theme").performClick()
        rule.runOnIdle { assertEquals("AMOLED", appliedMode); assertEquals(1, appliedCount) }
    }
}
