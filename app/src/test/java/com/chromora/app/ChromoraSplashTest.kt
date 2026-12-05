package com.chromora.app

import org.junit.Assert.*
import org.junit.Test

class ChromoraSplashTest {
    @Test fun splashEndsWhenFeedLoadsFailsOrTimesOut() {
        assertTrue(showStartupSplash(page = 0, error = null, timedOut = false))
        assertFalse(showStartupSplash(page = 1, error = null, timedOut = false))
        assertFalse(showStartupSplash(page = 0, error = "Offline", timedOut = false))
        assertFalse(showStartupSplash(page = 0, error = null, timedOut = true))
    }
}
