package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.data.Filters
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ResolutionFiltersTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun selectsPortraitSizesAndSwitchesModes() {
        var current = Filters()
        rule.setContent {
            var filters by remember { mutableStateOf(Filters()) }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ResolutionFilters(filters) { filters = it; current = it }
                AspectRatioFilters(filters) { filters = it; current = it }
            }
        }
        rule.onNodeWithText("Exactly").performClick()
        rule.onNodeWithText("720×1280").performClick()
        rule.onNodeWithText("900×1600").performClick()
        rule.runOnIdle { assertEquals(setOf("720x1280", "900x1600"), current.resolutions.split(',').toSet()) }
        rule.onNodeWithText("At least").performClick()
        rule.onNodeWithText("1080×1920").performClick()
        rule.runOnIdle { assertEquals("1080x1920", current.minimum); assertEquals("", current.resolutions) }
        rule.onNodeWithText("Any").performClick()
        rule.runOnIdle { assertEquals("", current.minimum); assertEquals("", current.resolutions) }
        rule.onNodeWithText("9:16").performScrollTo().performClick()
        rule.runOnIdle { assertEquals("9x16", current.ratios) }
        rule.onNodeWithText("16:9").performScrollTo().performClick()
        rule.onNodeWithText("Clear ratios").performScrollTo().performClick()
        rule.runOnIdle { assertEquals("", current.ratios) }
        rule.onNodeWithText("Clear ratios").assertIsNotEnabled()
    }
}
