package com.chromora.app.viewer

import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerNeighborsTest {
    private val items = (0..5).map { Wallpaper("item$it", Purity.SFW, null, 100, 200) }

    @Test fun `neighbors are bounded and prioritize closest items`() {
        assertEquals(listOf("item3", "item1", "item4", "item0"), neighborWallpapers(items, "item2").map { it.id })
        assertEquals(listOf("item1", "item2"), neighborWallpapers(items, "item0").map { it.id })
        assertEquals(listOf("item4", "item3"), neighborWallpapers(items, "item5").map { it.id })
        assertEquals(emptyList<Wallpaper>(), neighborWallpapers(items, "missing"))
    }

    @Test fun `preload network policy respects mode and connectivity`() {
        assertTrue(shouldPreload("Wi-Fi only", hasInternet = true, isWifi = true))
        assertFalse(shouldPreload("Wi-Fi only", hasInternet = true, isWifi = false))
        assertTrue(shouldPreload("Any network", hasInternet = true, isWifi = false))
        assertFalse(shouldPreload("Any network", hasInternet = false, isWifi = true))
        assertFalse(shouldPreload("Off", hasInternet = true, isWifi = true))
        assertFalse(shouldPreload("unknown", hasInternet = true, isWifi = true))
    }

    @Test fun `preloading permits known ratings and requires authentication for nsfw`() {
        fun item(purity: Purity) = Wallpaper("test01", purity, null, 100, 200)
        assertTrue(mayPreload(item(Purity.SFW), false))
        assertTrue(mayPreload(item(Purity.SKETCHY), false))
        assertFalse(mayPreload(item(Purity.NSFW), false))
        assertTrue(mayPreload(item(Purity.NSFW), true))
        assertFalse(mayPreload(item(Purity.UNKNOWN), true))
    }
}
