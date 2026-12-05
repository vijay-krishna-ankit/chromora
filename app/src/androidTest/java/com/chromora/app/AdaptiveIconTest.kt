package com.chromora.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveIconTest {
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
