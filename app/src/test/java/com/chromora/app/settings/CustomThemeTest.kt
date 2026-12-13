package com.chromora.app.settings

import org.junit.Assert.*
import org.junit.Test

class CustomThemeTest {
    @Test fun `palette inputs ignore wheel position but retain color changes`() {
        val point = ThemePoint(30, 70, 80, 10, 20, 30, 100)
        val moved = point.copy(x = 90, y = 80, wheelAngle = 35, wheelRadius = 75)
        assertEquals(themeColorPoints(listOf(point)), themeColorPoints(listOf(moved)))
        assertNotEquals(themeColorPoints(listOf(point)), themeColorPoints(listOf(moved.copy(hue = 40))))
    }
    @Test fun `amoled retains only the first point while other modes retain all`() {
        val points = listOf(ThemePoint(10, 70, 80, 0, 0), ThemePoint(120, 70, 80, 0, 0), ThemePoint(240, 70, 80, 0, 0))
        assertEquals(points.take(1), customPointsForMode(points, "AMOLED"))
        assertEquals(points, customPointsForMode(points, "Dark"))
        assertEquals(points, customPointsForMode(points, "Light"))
    }
    @Test fun `segmented ring selects the displayed muted color and persists its position`() {
        val point = ringPoint(ThemePoint(0, 70, 85, 0, 0), 60)
        assertEquals(60, point.wheelAngle)
        assertEquals(2, ringSegment(60))
        val selected = point.color()
        assertEquals(0xD6 / 255f, selected.red, 0.02f)
        assertEquals(0x9F / 255f, selected.green, 0.02f)
        assertEquals(0x44 / 255f, selected.blue, 0.02f)
        assertEquals(listOf(point), ThemePointsCodec.decode(ThemePointsCodec.encode(listOf(point))))
        val floating = ringPoint(point, 60, 25)
        assertEquals(25, floating.wheelRadius)
        assertTrue(floating.color().red > selected.red)
        assertEquals(listOf(floating), ThemePointsCodec.decode(ThemePointsCodec.encode(listOf(floating))))
        val linked = ringHarmonyPoints(point, 3, "Triadic")
        assertEquals(listOf(60, 180, 300), linked.map { it.wheelAngle })
    }
    @Test fun `harmony modes and wheel lightness follow their selected relationships`() {
        val primary = ThemePoint(300, 65, 80, 10, 20)
        assertEquals(listOf(300, 250), harmonyPoints(primary, 2, "Single analogous").map { it.hue })
        assertEquals(listOf(300, 350, 250), harmonyPoints(primary, 3, "Analogous").map { it.hue })
        assertEquals(listOf(300, 60, 180), harmonyPoints(primary, 3, "Triadic").map { it.hue })
        val style = CustomThemeStyle("Triadic", 70, "Tweed", 50)
        assertEquals(style, ThemeStyleCodec.decodeStored(ThemeStyleCodec.encode(style).toString()))
        assertEquals(CustomThemeStyle(), ThemeStyleCodec.decodeStored("{}"))
    }
    @Test fun `color count creates linked harmonies that wrap around hue`() {
        val primary = ThemePoint(300, 65, 80, 10, 20)
        assertEquals(listOf(300), harmonizedPoints(primary, 1).map { it.hue })
        assertEquals(listOf(300, 120), harmonizedPoints(primary, 2).map { it.hue })
        val three = harmonizedPoints(primary, 3)
        assertEquals(listOf(300, 90, 150), three.map { it.hue })
        assertTrue(three.all { it.saturation == 65 && it.value == 80 })
        assertEquals(3, fixedThemePoints(three).map { it.x to it.y }.distinct().size)
    }
    @Test fun `stored points round trip and invalid data falls back`() {
        val points = listOf(ThemePoint(359, 100, 0, 0, 100), ThemePoint(5, 12, 90, 50, 25))
        assertEquals(points, ThemePointsCodec.decodeStored(ThemePointsCodec.encode(points).toString()))
        assertTrue(ThemePointsCodec.decodeStored("[{}]").isEmpty())
        assertTrue(ThemePointsCodec.decodeStored("[{\"hue\":1,\"saturation\":2,\"value\":3,\"x\":-1,\"y\":0}]").isEmpty())
    }
    @Test fun `legacy hues get stable positions`() {
        val points = legacyThemePoints(listOf(10, 20, 30), 99)
        assertEquals(listOf(10, 20, 30), points.map { it.hue })
        assertEquals(3, points.map { it.x to it.y }.distinct().size)
        assertEquals(99, legacyThemePoints(emptyList(), 99).single().hue)
    }
}
