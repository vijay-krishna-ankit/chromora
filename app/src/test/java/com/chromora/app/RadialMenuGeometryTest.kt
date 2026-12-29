package com.chromora.app

import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadialMenuGeometryTest {
    @Test fun twoActionsFormAVAboveTheDock() {
        val offsets = radialActionOffsets(2)
        assertTrue(offsets.all { it.y <= -72f })
        assertTrue(offsets[0].x < 0f)
        assertTrue(offsets[1].x in 0f..10f)
        assertEquals(offsets[0].y, offsets[1].y, 0.01f)
        assertTrue(offsets[1].x - offsets[0].x >= 56f)
    }
    @Test fun actionsHaveEqualRadiusAndSeparateTouchTargets() {
        for (count in 1..4) {
            val offsets = radialActionOffsets(count)
            assertEquals(count, offsets.size)
            if (count != 2) offsets.forEach { assertTrue(abs(hypot(it.x, it.y) - 80f) < 0.01f) }
            for (i in offsets.indices) for (j in i + 1 until offsets.size) {
                val dx = abs(offsets[i].x - offsets[j].x)
                val dy = abs(offsets[i].y - offsets[j].y)
                assertTrue("Overlapping touch targets for $count actions", dx >= 48f || dy >= 48f)
            }
        }
    }
}
