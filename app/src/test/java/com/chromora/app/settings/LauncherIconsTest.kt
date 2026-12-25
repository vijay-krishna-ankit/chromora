package com.chromora.app.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherIconsTest {
    @Test fun keepsAvailableSelection() {
        assertEquals(3, availableLauncherIcon(3, setOf(0, 1, 3)))
    }

    @Test fun fallsBackWhenSelectionIsRemoved() {
        assertEquals(0, availableLauncherIcon(3, setOf(0, 1)))
    }
}
