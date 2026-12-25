package com.chromora.app.viewer

import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ViewerLocalFailureTest {
    private val wallpaper = Wallpaper("abc123", Purity.SKETCHY, null, 1920, 1080)
    private val missing = HttpException(Response.error<Any>(404, "missing".toResponseBody()))

    @Test fun `deleted remote image keeps local details and rating without a connection error`() {
        val state = viewerDetailFailure(wallpaper.id, wallpaper, true, missing)
        assertEquals(wallpaper, state.detail?.wallpaper)
        assertNull(state.error)
        assertFalse(state.offline)
        assertFalse(state.loading)
    }

    @Test fun `offline local file remains usable and remote failures stay protected`() {
        val local = viewerDetailFailure(wallpaper.id, wallpaper, true, IOException())
        assertEquals(wallpaper, local.detail?.wallpaper)
        assertFalse(local.offline)
        val remote = viewerDetailFailure(wallpaper.id, wallpaper, false, missing)
        assertNull(remote.detail)
        assertNotNull(remote.error)
        val wrongFile = viewerDetailFailure("other1", wallpaper, true, missing)
        assertNull(wrongFile.detail)
    }
    @Test fun `saved dimensions keep fit height and pan available when remote details are missing`() {
        val unratedDimensions = wallpaper.copy(width = 0, height = 0)
        val local = withLocalDimensions(unratedDimensions, 2000, 1000)
        val fallback = viewerDetailFailure(local.id, local, true, missing).detail!!.wallpaper
        assertEquals(4f, heightFitRatio(300, 600, fallback.width, fallback.height), 0.001f)
        assertEquals(450f, panLimits(300, 600, fallback.width, fallback.height, true, 1f).x, 0.001f)
        assertEquals(wallpaper, withLocalDimensions(wallpaper, 0, 0))
    }}
