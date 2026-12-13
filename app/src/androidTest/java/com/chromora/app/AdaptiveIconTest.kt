package com.chromora.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveIconTest {
    @Test fun themedLauncherBackgroundsFitArtworkIntoVisibleArea() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for ((background, artwork) in listOf(
            R.drawable.ic_chromora_cyberpunk_launcher_background to R.drawable.ic_chromora_cyberpunk_circuit,
            R.drawable.ic_chromora_aurora_launcher_background to R.drawable.ic_chromora_aurora_sky
        )) {
            fun render(resource: Int, size: Int): Bitmap {
                val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                requireNotNull(context.getDrawable(resource)).apply { setBounds(0, 0, size, size); draw(Canvas(bitmap)) }
                return bitmap
            }
            val inset = (18 * context.resources.displayMetrics.density + 0.5f).toInt()
            val innerSize = 4 * inset
            val icon = render(background, innerSize + 2 * inset)
            val expected = render(artwork, innerSize)
            for (y in listOf(innerSize / 8, innerSize / 2, innerSize * 7 / 8)) for (x in listOf(innerSize / 8, innerSize / 2, innerSize * 7 / 8)) {
                assertEquals("Artwork at $x,$y", expected.getPixel(x, y), icon.getPixel(x + inset, y + inset))
            }
        }
    }

    @Test fun foregroundAndMonochromeFitCircularSafeArea() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (resource in listOf(R.drawable.ic_launcher_adaptive_foreground, R.drawable.ic_launcher_monochrome)) {
            val bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888)
            val drawable = requireNotNull(context.getDrawable(resource))
            drawable.setBounds(0, 0, 108, 108)
            drawable.draw(Canvas(bitmap))
            var opaquePixels = 0
            for (y in 0 until 108) for (x in 0 until 108) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 32) {
                    opaquePixels++
                    val dx = x + 0.5f - 54f
                    val dy = y + 0.5f - 54f
                    assertTrue("Icon extends outside safe circle at $x,$y", dx * dx + dy * dy <= 33f * 33f)
                }
            }
            assertTrue("Icon should render visible content", opaquePixels > 300)
        }
    }
}
