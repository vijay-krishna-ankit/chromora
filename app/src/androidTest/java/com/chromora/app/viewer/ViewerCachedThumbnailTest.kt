package com.chromora.app.viewer

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.memory.MemoryCache
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ViewerCachedThumbnailTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun cachedThumbnailIsDrawnImmediatelyForSensitiveWallpaper() {
        val url = "https://th.wallhaven.cc/orig/ab/abc123.jpg"
        val cache = requireNotNull(SingletonImageLoader.get(rule.activity).memoryCache)
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.RED) }
        val key = MemoryCache.Key(url)
        cache[key] = MemoryCache.Value(bitmap.asImage())
        try {
            rule.setContent {
                Box(Modifier.size(100.dp).testTag("preview")) {
                    ViewerCachedThumbnail(Wallpaper("abc123", Purity.SKETCHY, url, 16, 16))
                }
            }
            val pixels = rule.onNodeWithTag("preview").captureToImage().toPixelMap()
            assertEquals(Color.Red, pixels[pixels.width / 2, pixels.height / 2])
        } finally {
            cache.remove(key)
        }
    }
}
