package com.chromora.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.core.content.ContextCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherMarkTest {
    @Test fun alternateMarksFitTheLauncherAndMatchTheirForegrounds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun render(resource: Int): Bitmap {
            val drawable = requireNotNull(ContextCompat.getDrawable(context, resource)).mutate()
            return Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888).also {
                drawable.setBounds(0, 0, 108, 108); drawable.draw(Canvas(it))
            }
        }
        fun visualCenter(bitmap: Bitmap): Pair<Double, Double> {
            var weight = 0.0; var sx = 0.0; var sy = 0.0
            for (y in 0 until 108) for (x in 0 until 108) {
                val alpha = Color.alpha(bitmap.getPixel(x, y))
                if (alpha > 8) { weight += alpha; sx += (x + 0.5) * alpha; sy += (y + 0.5) * alpha }
            }
            return sx / weight to sy / weight
        }
        val defaultCenter = visualCenter(render(R.drawable.ic_launcher_adaptive_foreground))
        assertTrue("Default launcher icon should be adaptive", ContextCompat.getDrawable(context, R.mipmap.ic_launcher) is AdaptiveIconDrawable)
        val icons = listOf(1 to R.mipmap.ic_chromora_1, 2 to R.mipmap.ic_chromora_2,
            3 to R.mipmap.ic_chromora_3, 7 to R.mipmap.ic_chromora_7,
            8 to R.mipmap.ic_chromora_8, 10 to R.mipmap.ic_chromora_10)
        val silhouettes = mutableSetOf<Set<Int>>()
        icons.forEach { (theme, launcher) ->
            val mark = render(chromoraIconMark(theme))
            val center = visualCenter(mark)
            assertTrue("Theme $theme is horizontally off center: $center versus $defaultCenter", kotlin.math.abs(center.first - defaultCenter.first) < 1.0)
            assertTrue("Theme $theme is vertically off center: $center versus $defaultCenter", kotlin.math.abs(center.second - defaultCenter.second) < 1.0)
            val foregroundId = when (theme) { 1 -> R.drawable.ic_chromora_icon_foreground_1; 2 -> R.drawable.ic_chromora_icon_foreground_2; 3 -> R.drawable.ic_chromora_icon_foreground_3; 7 -> R.drawable.ic_chromora_icon_foreground_7; 8 -> R.drawable.ic_chromora_icon_foreground_8; else -> R.drawable.ic_chromora_icon_foreground_10 }
            val foreground = render(foregroundId)
            val silhouette = mutableSetOf<Int>()
            for (y in 0 until 108) for (x in 0 until 108) {
                val pixel = mark.getPixel(x, y)
                assertEquals("Theme $theme foreground differs from its preview", pixel, foreground.getPixel(x, y))
                if (Color.alpha(pixel) > 8) {
                    silhouette.add(y * 108 + x)
                    val dx = x + 0.5f - 54f; val dy = y + 0.5f - 54f
                    assertTrue("Theme $theme extends outside the launcher safe area at $x,$y", dx * dx + dy * dy <= 38f * 38f)
                }
            }
            assertTrue("Theme $theme mark is empty", silhouette.size > 300)
            assertTrue("Theme $theme must have a distinct silhouette", silhouettes.add(silhouette))
            val adaptive = ContextCompat.getDrawable(context, launcher)
            assertTrue("Theme $theme should use an adaptive launcher icon", adaptive is AdaptiveIconDrawable)
        }
    }
}
