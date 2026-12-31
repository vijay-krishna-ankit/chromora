package com.chromora.app.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerGeometryTest {
    @Test fun `viewer drag scale shrinks gradually and stays bounded`() {
        assertEquals(1f, viewerDragScale(0f, 1000), 0.001f)
        assertEquals(0.91f, viewerDragScale(175f, 1000), 0.001f)
        assertEquals(0.82f, viewerDragScale(900f, 1000), 0.001f)
        assertEquals(1f, viewerDragScale(100f, 0), 0.001f)
    }
    @Test fun `viewer backdrop fades with drag and exit progress`() {
        assertEquals(1f, viewerBackdropAlpha(0f, 1000, 1f, 0f), 0.001f)
        assertEquals(0.575f, viewerBackdropAlpha(300f, 1000, 1f, 0f), 0.001f)
        assertEquals(0.15f, viewerBackdropAlpha(900f, 1000, 1f, 0f), 0.001f)
        assertEquals(0f, viewerBackdropAlpha(300f, 1000, 0f, 0f), 0.001f)
        assertEquals(0f, viewerBackdropAlpha(300f, 1000, 1f, 1f), 0.001f)
    }
    @Test fun `double tap centers the chosen image point within the available bounds`() {
        assertEquals(400f, centeredTapPan(0f, 50f, 150f, 4f, 450f), 0.001f)
        assertEquals(450f, centeredTapPan(0f, 0f, 150f, 4f, 450f), 0.001f)
        assertEquals(-450f, centeredTapPan(0f, 300f, 150f, 4f, 450f), 0.001f)
        assertEquals(50f, centeredTapPan(25f, 150f, 150f, 2f, 450f), 0.001f)
        assertEquals(0f, centeredTapPan(0f, 30f, 300f, 4f, 0f), 0.001f)
    }
    @Test fun `double tap uses the current zoom and pan to focus the selected point`() {
        val targetScale = 4f
        val currentScale = 3f
        assertEquals(120f, centeredTapPan(40f, 100f, 150f, targetScale / currentScale, 450f), 0.001f)
        assertEquals(-240f, centeredTapPan(-80f, 250f, 150f, targetScale / currentScale, 450f), 0.001f)
    }
    @Test fun `off center pinch preserves the image point under the fingers`() {
        assertEquals(200f, anchoredPan(0f, 100f, 300f, 0f, 2f, 500f), 0.001f)
        assertEquals(35f, anchoredPan(200f, 110f, 300f, 30f, 0.5f, 500f), 0.001f)
        assertEquals(20f, anchoredPan(0f, 100f, 300f, 0f, 2f, 20f), 0.001f)
    }
    @Test fun `height fit ratio permits conversion to regular fit zoom`() {
        assertEquals(4f, heightFitRatio(300, 600, 2000, 1000), 0.001f)
        assertEquals(1f, heightFitRatio(300, 600, 1000, 2000), 0.001f)
        assertEquals(1f, heightFitRatio(0, 600, 1000, 2000), 0.001f)
    }
    @Test fun `both fit modes reach the same maximum image scale`() {
        for ((width, height) in listOf(2000 to 1000, 1000 to 2000, 500 to 2000)) {
            val regular = viewerMaxZoom(300, 600, width, height, false)
            val fitHeight = viewerMaxZoom(300, 600, width, height, true)
            assertEquals(panLimits(300, 600, width, height, true, fitHeight).x, panLimits(300, 600, width, height, false, regular).x, 0.001f)
            assertEquals(panLimits(300, 600, width, height, true, fitHeight).y, panLimits(300, 600, width, height, false, regular).y, 0.001f)
        }
        assertEquals(16f, viewerMaxZoom(300, 600, 2000, 1000, true), 0f)
        assertEquals(64f, viewerMaxZoom(300, 600, 2000, 1000, false), 0f)
        assertEquals(16f, viewerMaxZoom(0, 600, 2000, 1000, false), 0f)
    }
    @Test fun `share link uses only a valid wallpaper id`() {
        assertEquals("https://wallhaven.cc/w/abc123", wallpaperShareLink("abc123"))
        assertNull(wallpaperShareLink("../foo"))
        assertNull(wallpaperShareLink("abc123?key=secret"))
    }
    @Test fun `recognized swipes navigate in either direction within the list`() {
        assertEquals(2, swipeTarget(-0.1f, 400, 1, 3))
        assertEquals(0, swipeTarget(0.1f, 400, 1, 3))
        assertNull(swipeTarget(0f, 400, 1, 3))
        assertNull(swipeTarget(250f, 400, 0, 3))
        assertNull(swipeTarget(-250f, 400, 2, 3))
        assertNull(swipeTarget(-250f, 0, 1, 3))
        assertNull(swipeTarget(-1f, 400, -1, 3))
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
