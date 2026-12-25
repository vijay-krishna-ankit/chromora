package com.chromora.app.settings

import org.junit.Assert.*
import org.junit.Test

class ThemeBackupTest {
    @Test fun `dock style round trips and older backups default to glass`() {
        for (style in SettingsRepository.dockGlassStyles) {
            val theme = ThemeBackup.fromSettings(AppSettings(dockGlassStyle = style))
            assertEquals(theme, ThemeBackupCodec.decode(ThemeBackupCodec.encode(theme)))
        }
        val old = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings())).replace(",\"dockGlassStyle\":\"Glass\"", "")
        assertEquals("Glass", ThemeBackupCodec.decode(old).dockGlassStyle)
        val custom = ThemeBackup.fromSettings(AppSettings(dockFrost = 25, dockRefraction = 80, dockTint = 0))
        assertEquals(custom, ThemeBackupCodec.decode(ThemeBackupCodec.encode(custom)))
        val beforeTint = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings())).replace(",\"dockTint\":60", "")
        assertEquals(DEFAULT_DOCK_TINT, ThemeBackupCodec.decode(beforeTint).dockTint)
        val legacy = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings())).replace("\"dockGlassStyle\":\"Glass\"", "\"dockGlassStyle\":\"Frosted\"").replace(",\"dockFrost\":30", "").replace(",\"dockRefraction\":50", "")
        assertEquals(50, ThemeBackupCodec.decode(legacy).dockFrost)
        assertEquals("Glass", ThemeBackupCodec.decode(legacy).dockGlassStyle)
    }
    @Test fun `five percent text sizes round trip through theme files`() {
        for (size in listOf(95, 105, 115)) {
            val theme = ThemeBackup.fromSettings(AppSettings(fontScale = size))
            assertEquals(theme, ThemeBackupCodec.decode(ThemeBackupCodec.encode(theme)))
        }
        try { ThemeBackup.fromSettings(AppSettings(fontScale = 97)).validate(); fail("Expected invalid text size") } catch (_: IllegalArgumentException) { }
    }
    @Test fun `export round trips theme without credentials or filters`() {
        val theme = ThemeBackup.fromSettings(AppSettings(appearance = "AMOLED", palette = "Custom", customHue = 120, customPoints = listOf(120, 220, 10), gradientPoints = listOf(ThemePoint(120, 75, 60, 0, 100), ThemePoint(220, 30, 90, 80, 10)), customThemeStyle = CustomThemeStyle("Analogous", 60, "Denim", 40)))
        val json = ThemeBackupCodec.encode(theme)
        assertEquals(theme, ThemeBackupCodec.decode(json))
        assertFalse(json.contains("key", ignoreCase = true))
        assertFalse(json.contains("filters", ignoreCase = true))
    }
    @Test fun `older surface tone is ignored and exported as default`() {
        val theme = ThemeBackup.fromSettings(AppSettings())
        val legacy = ThemeBackupCodec.encode(theme).replace("\"surfaceTone\":\"Default\"", "\"surfaceTone\":\"Cool\"")
        assertEquals(theme, ThemeBackupCodec.decode(legacy))
        assertTrue(ThemeBackupCodec.encode(theme).contains("\"surfaceTone\":\"Default\""))
    }
    @Test fun `legacy thumbnail elevation is ignored on import`() {
        val theme = ThemeBackup.fromSettings(AppSettings())
        val legacy = ThemeBackupCodec.encode(theme).replace("\"elevation\":0", "\"elevation\":8")
        assertEquals(theme, ThemeBackupCodec.decode(legacy))
        assertTrue(ThemeBackupCodec.encode(theme).contains("\"elevation\":0"))
    }
    @Test fun `older themes without points still import`() {
        val json = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings(customHue = 120))).replace("\"version\":3", "\"version\":1").replace(",\"customPoints\":[]", "").replace(",\"gradientPoints\":[]", "")
        assertEquals(emptyList<Int>(), ThemeBackupCodec.decode(json).customPoints)
        assertEquals(120, ThemeBackupCodec.decode(json).customHue)
    }
    @Test fun `version two keeps colors and defaults new controls`() {
        val point = ThemePoint(123, 55, 75, 20, 30)
        val modern = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings(gradientPoints = listOf(point))))
        val legacy = modern.replace("\"version\":3", "\"version\":2")
        val restored = ThemeBackupCodec.decode(legacy)
        assertEquals(listOf(point), restored.gradientPoints)
        assertEquals(CustomThemeStyle(), restored.customThemeStyle)
    }
    @Test fun `invalid stored points fall back safely`() {
        assertEquals(listOf(0, 359), decodeCustomPoints("0,359"))
        assertTrue(decodeCustomPoints("0,360").isEmpty())
        assertTrue(decodeCustomPoints("1,2,3,4").isEmpty())
    }
    @Test fun `rejects malformed and out of range imports`() {
        val valid = ThemeBackupCodec.encode(ThemeBackup.fromSettings(AppSettings()))
        listOf(valid.replace("\"columns\":2", "\"columns\":99"), valid.replace("\"version\":3", "\"version\":4"), valid.replace("\"opacity\":80", "\"opacity\":101"), valid.replace("\"gradientPoints\":[]", "\"gradientPoints\":[{\"hue\":0,\"saturation\":100,\"value\":100,\"x\":101,\"y\":0}]"), "{}", "x".repeat(65537)).forEach {
            try { ThemeBackupCodec.decode(it); fail("Expected rejection") } catch (_: Exception) { }
        }
    }
}
