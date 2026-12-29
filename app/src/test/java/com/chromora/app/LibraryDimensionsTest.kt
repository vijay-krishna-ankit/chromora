package com.chromora.app

import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryDimensionsTest {
    @Test fun downloadedDimensionsTakePriorityOverPlaceholderAndFavorite() {
        val placeholder = Wallpaper("abc123", Purity.SFW, null, 0, 0)
        val favorite = placeholder.copy(width = 1920, height = 1080)
        assertEquals(1080 to 1920, libraryDimensions(placeholder, 1080, 1920))
        assertEquals(1080 to 1920, libraryDimensions(favorite, 1080, 1920))
        assertEquals(1920 to 1080, libraryDimensions(favorite, 0, 0))
        assertEquals(0 to 0, libraryDimensions(null, 0, 0))
    }
}
