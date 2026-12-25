package com.chromora.app.data

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class PrivacyPolicyTest {
    @Test fun `downloads require selected known purity and nsfw account`() {
        assertTrue(MediaPolicy.mayDownload(Purity.SFW, true, false))
        assertTrue(MediaPolicy.mayDownload(Purity.SKETCHY, true, false))
        assertFalse(MediaPolicy.mayDownload(Purity.NSFW, true, false))
        assertTrue(MediaPolicy.mayDownload(Purity.NSFW, true, true))
        assertFalse(MediaPolicy.mayDownload(Purity.NSFW, false, true))
        assertFalse(MediaPolicy.mayDownload(Purity.UNKNOWN, true, true))
    }
    @Test fun `default blurs sensitive thumbnails and hides unknown or excluded content`() {
        val defaults = PrivacyOptions()
        assertEquals(MediaPresentation.VISIBLE, MediaPolicy.presentation(Purity.SFW, true, defaults, false))
        for (purity in listOf(Purity.SKETCHY, Purity.NSFW)) {
            assertEquals(MediaPresentation.BLURRED, MediaPolicy.presentation(purity, true, defaults, false))
            assertEquals(MediaPresentation.VISIBLE, MediaPolicy.presentation(purity, true, defaults, true))
            assertEquals(MediaPresentation.HIDDEN, MediaPolicy.presentation(purity, false, defaults, true))
        }
        assertEquals(MediaPresentation.HIDDEN, MediaPolicy.presentation(Purity.UNKNOWN, true, defaults, true))
        assertEquals(MediaPresentation.VISIBLE, MediaPolicy.presentation(Purity.UNKNOWN, true, defaults, true, localFile = true))
        assertEquals(MediaPresentation.HIDDEN, MediaPolicy.presentation(Purity.UNKNOWN, true, defaults.copy(blurUnknown = false), true))
    }
    @Test fun `thumbnail blur preferences apply independently`() {
        val prefs = PrivacyOptions(blurSketchy = false, blurNsfw = true)
        assertEquals(MediaPresentation.VISIBLE, MediaPolicy.presentation(Purity.SKETCHY, true, prefs, false))
        assertEquals(MediaPresentation.VISIBLE, MediaPolicy.presentation(Purity.SKETCHY, true, prefs, true))
        assertEquals(MediaPresentation.BLURRED, MediaPolicy.presentation(Purity.NSFW, true, prefs, false))
    }
    @Test fun `missing old purity fields preserve safe defaults and unauthenticated fallback`() {
        val old = Gson().fromJson("""{"general":true,"anime":true,"people":true}""", Filters::class.java)
        assertEquals("100", old.purityBits())
        assertEquals("100", Filters(sfw = false, nsfw = true).withoutNsfw().purityBits())
        assertEquals("110", Filters(sfw = true, sketchy = true, nsfw = true).withoutNsfw().purityBits())
    }
}
