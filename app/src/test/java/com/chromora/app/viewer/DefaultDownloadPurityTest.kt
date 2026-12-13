package com.chromora.app.viewer

import com.chromora.app.data.Purity
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultDownloadPurityTest {
    @Test fun `untrusted files never inherit a claimed rating`() {
        assertEquals(Purity.UNKNOWN, defaultDownloadPurity(null, "com.chromora.app", "Chromora|purity=sfw"))
        assertEquals(Purity.UNKNOWN, defaultDownloadPurity("other.app", "com.chromora.app", "Chromora|purity=sfw"))
        assertEquals(Purity.UNKNOWN, defaultDownloadPurity("com.chromora.app", "com.chromora.app", null))
        assertEquals(Purity.SKETCHY, defaultDownloadPurity("com.chromora.app", "com.chromora.app", "Chromora|purity=sketchy"))
    }
}
