package com.chromora.app.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerGeometryTest {
    @Test fun `share link uses only a valid wallpaper id`() {
        assertEquals("https://wallhaven.cc/w/abc123", wallpaperShareLink("abc123"))
        assertNull(wallpaperShareLink("../foo"))
        assertNull(wallpaperShareLink("abc123?key=secret"))
    }
    @Test fun `swipes must cross threshold and remain within the list`() {
        assertNull(swipeTarget(-99f, 400, 1, 3))
        assertEquals(2, swipeTarget(-100f, 400, 1, 3))
        assertEquals(0, swipeTarget(100f, 400, 1, 3))
        assertNull(swipeTarget(250f, 400, 0, 3))
        assertNull(swipeTarget(-250f, 400, 2, 3))
        assertNull(swipeTarget(-250f, 0, 1, 3))
    }
    @Test fun `height fitted wide image can pan only across its cropped width`() {
        assertEquals(450f, horizontalPanLimit(300, 600, 2000, 1000), 0.001f)
    }
    @Test fun `portrait image or invalid dimensions do not pan`() {
        assertEquals(0f, horizontalPanLimit(300, 600, 1000, 2000), 0.001f)
        assertEquals(0f, horizontalPanLimit(300, 600, 1000, 0), 0.001f)
    }
    @Test fun `zoom expands pan bounds while fit mode remains centered`() {
        assertEquals(PanLimits(150f, 0f), panLimits(300, 600, 2000, 1000, fitHeight = false, zoom = 2f))
        assertEquals(PanLimits(1050f, 300f), panLimits(300, 600, 2000, 1000, fitHeight = true, zoom = 2f))
    }
}
