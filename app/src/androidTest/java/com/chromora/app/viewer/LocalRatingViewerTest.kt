package com.chromora.app.viewer

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.chromora.app.UnknownRatingDialog
import com.chromora.app.data.Filters
import com.chromora.app.data.Purity
import com.chromora.app.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LocalRatingViewerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun ratingDialogOffersWallhavenAndExplicitChoices() {
        var selected: Purity? = null
        rule.setContent { MaterialTheme { UnknownRatingDialog("chromora-abc123.jpg", "abc123", true, true, { it(true) }, {}, { purity, done -> selected = purity; done(true) }, null) } }
        rule.onNodeWithText("Set Wallhaven Rating").assertExists()
        rule.onNodeWithText("SFW").assertExists()
        rule.onNodeWithText("Sketchy", substring = true, ignoreCase = true).performClick()
        rule.runOnIdle { assertEquals(Purity.SKETCHY, selected) }
        rule.onNodeWithText("NSFW").assertExists()
    }

}
