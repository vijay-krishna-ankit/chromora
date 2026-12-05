package com.chromora.app.settings

import com.chromora.app.data.Filters
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSerializationTest {
    @Test fun `filter presets round trip and malformed data falls back safely`() {
        val values = listOf(FilterPreset("Portrait", Filters(ratios = "9x16")))
        assertEquals(values, decodeFilterPresets(Gson().toJson(values)))
        assertTrue(decodeFilterPresets("not json").isEmpty())
        assertTrue(decodeFilterPresets("[{}]").isEmpty())
    }
    @Test fun `home default filters survive serialization`() {
        val original = Filters(anime = false, sorting = "toplist", topRange = "1w", minimum = "1920x1080", ratios = "16x9", color = "660000")
        val restored = Gson().fromJson(Gson().toJson(original), Filters::class.java)
        assertEquals(original, restored)
        assertNull(restored.validate())
    }
}
