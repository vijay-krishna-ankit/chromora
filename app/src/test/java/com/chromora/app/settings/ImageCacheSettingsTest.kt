package com.chromora.app.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageCacheSettingsTest {
    @Test fun `invalid limits fall back to 256 MB`() {
        assertEquals(256, cacheLimitMb(0))
        assertEquals(256, cacheLimitMb(999))
        assertEquals(128, cacheLimitMb(128))
        assertEquals(512, cacheLimitMb(512))
    }
}
