package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Rule
import org.junit.Test

class LibraryStatusBadgesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun badgesShowOnlyStatusesNotImpliedByTheFilter() {
        var liked by mutableStateOf(false)
        var downloaded by mutableStateOf(false)
        var filter by mutableStateOf("Both")
        rule.setContent { MaterialTheme { LibraryStatusBadges(liked, downloaded, filter) } }

        for (selected in listOf("Both", "Liked", "Downloaded")) {
            for (isLiked in listOf(false, true)) for (isDownloaded in listOf(false, true)) {
                rule.runOnIdle { filter = selected; liked = isLiked; downloaded = isDownloaded }
                val likeIcon = rule.onNodeWithContentDescription("Liked")
                val downloadIcon = rule.onNodeWithContentDescription("Downloaded")
                if (isLiked && selected != "Liked") likeIcon.assertExists() else likeIcon.assertDoesNotExist()
                if (isDownloaded && selected != "Downloaded") downloadIcon.assertExists() else downloadIcon.assertDoesNotExist()
            }
        }
    }
}
