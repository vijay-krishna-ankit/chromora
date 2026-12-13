package com.chromora.app.viewer

import org.junit.Assert.*
import org.junit.Test

class DownloadRatingDigestTest {
    @Test fun `digest distinguishes content and stops when access changes`() {
        val first = "wallpaper".byteInputStream()
        val equal = "wallpaper".byteInputStream()
        val different = "wallpapeR".byteInputStream()
        assertEquals(digestImage(first), digestImage(equal))
        assertNotEquals(digestImage("wallpaper".byteInputStream()), digestImage(different))
        assertNull(digestImage("wallpaper".byteInputStream()) { false })
        assertNull(digestImage(byteArrayOf().inputStream()))
    }
}
