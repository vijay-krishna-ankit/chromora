package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chromora.app.data.Purity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LibraryRatingFiltersTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun togglesEachRatingIndependentlyIncludingUnknown() {
        var mask by mutableIntStateOf(15)
        rule.setContent { MaterialTheme { LibraryRatingFilters(mask) { mask = it } } }
        for ((label, purity) in listOf("SFW" to Purity.SFW, "Sketchy" to Purity.SKETCHY,
            "NSFW" to Purity.NSFW, "Unknown" to Purity.UNKNOWN)) {
            rule.onNodeWithText(label).assertIsSelected().performClick().assertIsNotSelected()
            rule.runOnIdle { assertFalse(libraryRatingEnabled(mask, purity)) }
        }
        rule.onNodeWithText("NSFW").performClick().assertIsSelected()
        rule.runOnIdle {
            assertTrue(libraryRatingEnabled(mask, Purity.NSFW))
            assertFalse(libraryRatingEnabled(mask, Purity.UNKNOWN))
        }
    }
}
