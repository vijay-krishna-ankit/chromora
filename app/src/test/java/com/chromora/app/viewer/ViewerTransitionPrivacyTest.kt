package com.chromora.app.viewer

import com.chromora.app.data.Purity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerTransitionPrivacyTest {
    @Test fun sensitiveBrowseBehindSfwViewerRetainsScreenProtection() {
        assertTrue(viewerNeedsWindowProtection(detailKnown = true, purity = Purity.SFW,
            sensitiveNeighbor = false, sensitiveBrowseVisible = true))
        assertFalse(viewerNeedsWindowProtection(detailKnown = true, purity = Purity.SFW,
            sensitiveNeighbor = false, sensitiveBrowseVisible = false))
        assertTrue(viewerNeedsWindowProtection(detailKnown = false, purity = Purity.UNKNOWN,
            sensitiveNeighbor = false, sensitiveBrowseVisible = false))
    }
}
