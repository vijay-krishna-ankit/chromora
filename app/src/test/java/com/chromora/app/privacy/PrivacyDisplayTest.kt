package com.chromora.app.privacy

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrivacyDisplayTest {
    @Test fun `enclosing region covers all sensitive images`() {
        assertEquals(Rect(5f, 10f, 90f, 80f), enclosingPrivacyRegion(listOf(
            Rect(5f, 10f, 30f, 40f), Rect(60f, 20f, 90f, 80f))))
    }

    @Test fun `no sensitive images has no region`() {
        assertNull(enclosingPrivacyRegion(emptyList()))
    }
}
