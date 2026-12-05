package com.chromora.app.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect

class WallpaperCropTest {
    @Test fun wideAndTallImagesCropToTargetAndRespectEdges() {
        val wideLeft = wallpaperCrop(4000, 2000, 1080, 1920, -1f, 0f)
        val wideRight = wallpaperCrop(4000, 2000, 1080, 1920, 1f, 0f)
        assertEquals(1125, wideLeft.width()); assertEquals(2000, wideLeft.height()); assertEquals(0, wideLeft.left)
        assertEquals(4000, wideRight.right)
        val tallTop = wallpaperCrop(1000, 3000, 1000, 1000, 0f, -1f)
        val tallBottom = wallpaperCrop(1000, 3000, 1000, 1000, 0f, 1f)
        assertEquals(1000, tallTop.width()); assertEquals(1000, tallTop.height()); assertEquals(0, tallTop.top)
        assertEquals(3000, tallBottom.bottom)
    }
    @Test fun zoomShrinksTheVisibleCropAndKeepsTheChosenEdge() {
        val base = wallpaperCrop(4000, 3000, 1080, 1920, 1f, 1f)
        val zoomed = wallpaperCrop(4000, 3000, 1080, 1920, 1f, 1f, 2f)
        assertTrue(kotlin.math.abs(base.width() / 2 - zoomed.width()) <= 1)
        assertTrue(kotlin.math.abs(base.height() / 2 - zoomed.height()) <= 1)
        assertEquals(4000, zoomed.right)
        assertEquals(3000, zoomed.bottom)
    }

    @Test fun exifOrientedRegionsMatchThePreviewForAllOrientations() {
        val raw = Bitmap.createBitmap(5, 4, Bitmap.Config.ARGB_8888)
        for (y in 0 until raw.height) for (x in 0 until raw.width) raw.setPixel(x, y, Color.rgb(x * 35, y * 45, (x + y) * 20))
        for (orientation in 1..8) {
            val full = orientBitmap(raw, orientation)
            val crop = Rect(1, 0, full.width, full.height - 1)
            val encodedCrop = orientedCropToRaw(crop, raw.width, raw.height, orientation)
            val encodedRegion = Bitmap.createBitmap(raw, encodedCrop.left, encodedCrop.top, encodedCrop.width(), encodedCrop.height())
            val actual = orientBitmap(encodedRegion, orientation)
            val expected = Bitmap.createBitmap(full, crop.left, crop.top, crop.width(), crop.height())
            assertEquals("orientation $orientation width", expected.width, actual.width)
            assertEquals("orientation $orientation height", expected.height, actual.height)
            for (y in 0 until expected.height) for (x in 0 until expected.width)
                assertEquals("orientation $orientation at $x,$y", expected.getPixel(x, y), actual.getPixel(x, y))
        }
    }

    @Test fun rotatedFramingKeepsEveryScreenCornerInsideTheImage() {
        val imageWidth = 3000; val imageHeight = 2000; val viewWidth = 1080; val viewHeight = 1920
        for (rotation in listOf(-179f, -90f, -35f, 0f, 45f, 90f, 177f)) for (x in listOf(-1f, 0f, 1f)) for (y in listOf(-1f, 0f, 1f)) {
            val frame = wallpaperFraming(imageWidth, imageHeight, viewWidth, viewHeight, rotation, 1.5f, x, y)
            val angle = Math.toRadians(rotation.toDouble())
            val c = kotlin.math.cos(angle); val s = kotlin.math.sin(angle)
            for (screenX in listOf(-viewWidth / 2f, viewWidth / 2f)) for (screenY in listOf(-viewHeight / 2f, viewHeight / 2f)) {
                val imageX = frame.centerX + (c * screenX + s * screenY) / frame.scale
                val imageY = frame.centerY + (-s * screenX + c * screenY) / frame.scale
                assertTrue("rotation $rotation x=$imageX", imageX >= -0.01 && imageX <= imageWidth + 0.01)
                assertTrue("rotation $rotation y=$imageY", imageY >= -0.01 && imageY <= imageHeight + 0.01)
            }
        }
    }

    @Test fun rotatedRegionRendersLikeTheFullOrientedImage() {
        val raw = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        for (y in 0 until raw.height) for (x in 0 until raw.width) raw.setPixel(x, y, Color.rgb(x * 3, y * 4, (x + y) % 255))
        for (orientation in listOf(1, 2, 5, 6, 7, 8)) for (angle in listOf(-37f, 0f, 45f, 90f)) {
            val full = orientBitmap(raw, orientation)
            val frame = wallpaperFraming(full.width, full.height, 30, 48, angle, 1.2f, 0.3f, -0.4f)
            val region = framingRegion(frame, full.width, full.height, 30, 48, angle)
            val rawRegion = orientedCropToRaw(region, raw.width, raw.height, orientation)
            val rawPart = Bitmap.createBitmap(raw, rawRegion.left, rawRegion.top, rawRegion.width(), rawRegion.height())
            val part = orientBitmap(rawPart, orientation)
            val expected = renderFramedRegion(full, Rect(0, 0, full.width, full.height), frame, 30, 48, angle)
            val actual = renderFramedRegion(part, region, frame, 30, 48, angle)
            for (y in 1 until 47 step 5) for (x in 1 until 29 step 5) {
                val a = actual.getPixel(x, y); val b = expected.getPixel(x, y)
                assertTrue("orientation $orientation angle $angle at $x,$y", kotlin.math.abs(Color.red(a) - Color.red(b)) <= 2 && kotlin.math.abs(Color.green(a) - Color.green(b)) <= 2)
            }
        }
    }
}
