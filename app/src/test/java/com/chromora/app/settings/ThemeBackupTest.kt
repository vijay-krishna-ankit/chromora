package com.chromora.app.settings

import org.junit.Assert.*
import org.junit.Test

class ThemeBackupTest {
    @Test fun `export round trips theme without credentials or filters`() {
        val theme = ThemeBackup.fromSettings(AppSettings(appearance = "AMOLED", palette = "Custom", customHue = 120, surfaceTone = "Cool", elevation = 4))
        val json = ThemeBackupCodec.encode(theme)
        assertEquals(theme, ThemeBackupCodec.decode(json))
        assertFalse(json.contains("key", ignoreCase = true))
        assertFalse(json.contains("filters", ignoreCase = true))
    }
    @Test fun `rejects malformed and out of range imports`() {
        val valid = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings()))
        listOf(valid.replace("\"columns\":2", "\"columns\":99"), valid.replace("\"version\":1", "\"version\":2"), "{}", "x".repeat(65537)).forEach {
            try { ThemeBackupCodec.decode(it); fail("Expected rejection") } catch (_: Exception) { }
        }
    }
}
