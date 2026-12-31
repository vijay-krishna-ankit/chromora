package com.chromora.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTimeoutTest {
    @Test fun locksAtEachSelectedDeadline() {
        assertTrue(appLockTimeoutExpired(1000, 1000, 0))
        for (minutes in listOf(1, 2, 5)) {
            val deadline = 1000L + minutes * 60_000L
            assertFalse(appLockTimeoutExpired(1000, deadline - 1, minutes))
            assertTrue(appLockTimeoutExpired(1000, deadline, minutes))
        }
    }

    @Test fun clockResetFailsClosed() {
        assertTrue(appLockTimeoutExpired(1000, 999, 5))
    }
}
