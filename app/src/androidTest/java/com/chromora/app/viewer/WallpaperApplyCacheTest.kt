package com.chromora.app.viewer

import androidx.test.platform.app.InstrumentationRegistry
import coil3.SingletonImageLoader
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.WallpaperDetail
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WallpaperApplyCacheTest {
    @Test fun cachedOriginalIsStagedAndReleasedWithoutDownloading() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val disk = requireNotNull(SingletonImageLoader.get(context).diskCache)
        val url = "https://w.wallhaven.cc/full/test/cache-test-${System.nanoTime()}.png"
        val bytes = "synthetic image bytes".toByteArray()
        val editor = requireNotNull(disk.openEditor(url))
        editor.metadata.toFile().writeText("synthetic")
        editor.data.toFile().writeBytes(bytes)
        editor.commit()
        val cache = WallpaperApplyCache(context)
        try {
            requireNotNull(disk.openSnapshot(url)).close()
            val detail = WallpaperDetail(Wallpaper("abc123", Purity.SFW, null, 100, 100), url, "image/png", null, null, null, emptyList())
            val uri = cache.prepare(detail, allowed = true, authenticated = false)
            assertArrayEquals(bytes, requireNotNull(context.contentResolver.openInputStream(uri)).use { it.readBytes() })
            cache.release(uri)
            val afterRelease = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            afterRelease?.close()
            assertNull(afterRelease)
        } finally {
            disk.remove(url)
        }
    }
}
