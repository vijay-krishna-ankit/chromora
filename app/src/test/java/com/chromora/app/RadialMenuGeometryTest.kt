package com.chromora.app

import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadialMenuGeometryTest {
    @Test fun actionsHaveEqualRadiusAndSeparateTouchTargets() {
        for (count in 1..4) {
            val offsets = radialActionOffsets(count)
            assertEquals(count, offsets.size)
            offsets.forEach { assertTrue(abs(hypot(it.x, it.y) - 80f) < 0.01f) }
            for (i in offsets.indices) for (j in i + 1 until offsets.size) {
                val dx = abs(offsets[i].x - offsets[j].x)
                val dy = abs(offsets[i].y - offsets[j].y)
                assertTrue("Overlapping touch targets for $count actions", dx >= 48f || dy >= 48f)
            }
        }
    }
}
