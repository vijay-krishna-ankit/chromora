package com.chromora.app.data

import org.junit.Assert.*
import org.junit.Test

class SearchTest {
    @Test fun `search modes generate separate documented queries`() {
        assertEquals("mountain + sunset", QueryEncoder.build(SearchMode.TEXT, "  mountain + sunset  "))
        assertEquals("@my-user", QueryEncoder.build(SearchMode.UPLOADER, "my-user"))
        assertEquals("like:abc123", QueryEncoder.build(SearchMode.SIMILAR, "abc123"))
        assertEquals("abc123", QueryEncoder.build(SearchMode.ID, "abc123"))
    }
    @Test fun `invalid operators and ids are rejected`() {
        for ((mode, value) in listOf(SearchMode.UPLOADER to "name +evil", SearchMode.ID to "../bad", SearchMode.SIMILAR to "bad", SearchMode.TAGS to "sky")) {
            try { QueryEncoder.build(mode, value); fail("Expected rejection for $mode") } catch (_: IllegalArgumentException) { }
        }
    }
    @Test fun `filter bits and inputs validate`() {
        assertEquals("101", Filters(anime = false).categories())
        assertNotNull(Filters(general = false, anime = false, people = false).validate())
        assertNotNull(Filters(minimum = "1920:1080").validate())
        assertNotNull(Filters(color = "abcdef").validate())
        assertNull(Filters(minimum = "1920x1080", ratios = "16x9,4x3", color = "660000").validate())
    }
    @Test fun `wheel colors snap to supported palette`() {
        assertEquals("cc0000", nearestPaletteColor(204, 0, 0))
        assertEquals("ffffff", nearestPaletteColor(255, 255, 255))
        assertEquals("000000", nearestPaletteColor(0, 0, 0))
        assertTrue(nearestPaletteColor(54, 140, 190) in Filters.palette)
    }
}
