package com.chromora.app.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WallhavenTest {
    @Test fun `request uses documented safe defaults and maps nullable fields`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":[{"id":"abc123","purity":"sfw","dimension_x":1920,"dimension_y":1080,"thumbs":{"large":"https://example.com/image.jpg"}},{"id":"xyz987"}],"meta":{"current_page":2,"last_page":3}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            val result = fetchPage(api, 2)
            val request = server.takeRequest()
            assertEquals("/api/v1/search", request.requestUrl!!.encodedPath)
            assertEquals("2", request.requestUrl!!.queryParameter("page"))
            assertEquals("111", request.requestUrl!!.queryParameter("categories"))
            assertEquals("100", request.requestUrl!!.queryParameter("purity"))
            assertEquals("date_added", request.requestUrl!!.queryParameter("sorting"))
            assertEquals(3, result.lastPage)
            assertEquals(Purity.SFW, result.items[0].purity)
            assertEquals(Purity.UNKNOWN, result.items[1].purity)
            assertNull(result.items[1].thumbnail)
        } finally { server.shutdown() }
    }
    @Test fun `only explicit sfw is eligible for image loading`() {
        assertTrue(MediaPolicy.mayLoad(Purity.fromApi("sfw")))
        listOf(null, "", "unexpected", "sketchy", "nsfw").forEach {
            assertFalse(MediaPolicy.mayLoad(Purity.fromApi(it)))
        }
    }
    @Test fun `search uses original-shaped thumbnails and falls back when missing`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":[{"id":"abc123","thumbs":{"original":"orig","large":"large","small":"small"}},{"id":"def456","thumbs":{"original":"","large":"large"}},{"id":"ghi789","thumbs":{"small":"small"}}],"meta":{"current_page":1,"last_page":1}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            assertEquals(listOf("orig", "large", "small"), fetchPage(api, 1).items.map { it.thumbnail })
        } finally { server.shutdown() }
    }

    @Test fun `common wallpaper ratios retain their shape while extreme ratios are bounded`() {
        assertEquals(1080f / 1920f, wallpaperTileRatio(1080, 1920), 0.001f)
        assertEquals(16f / 9f, wallpaperTileRatio(1920, 1080), 0.001f)
        assertEquals(1920f / 864f, wallpaperTileRatio(1920, 864), 0.001f)
        assertEquals(0.5f, wallpaperTileRatio(100, 1000), 0.001f)
        assertEquals(2.4f, wallpaperTileRatio(1000, 100), 0.001f)
        assertEquals(0.8f, wallpaperTileRatio(0, 0), 0.001f)
    }

    @Test fun `old Wallhaven thumbnail URLs upgrade safely and preserve a fallback`() {
        val old = "https://th.wallhaven.cc/lg/ly/lyrr2q.jpg"
        val original = "https://th.wallhaven.cc/orig/ly/lyrr2q.jpg"
        assertEquals(original, originalThumbnailUrl(old, "lyrr2q"))
        assertEquals(old, fallbackThumbnailUrl(original, "lyrr2q"))
        assertEquals(old, originalThumbnailUrl(old, "wrong1"))
        assertEquals("https://example.com/lg/ly/lyrr2q.jpg", originalThumbnailUrl("https://example.com/lg/ly/lyrr2q.jpg", "lyrr2q"))
    }
    @Test fun `invalid pagination is rejected`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":[],"meta":{"current_page":1,"last_page":1}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            try { fetchPage(api, 2); fail("Expected invalid pagination") } catch (_: IllegalStateException) { }
        } finally { server.shutdown() }
    }
    @Test fun `retrofit encodes search query and sends filters and seed`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":[],"meta":{"current_page":1,"last_page":1,"seed":"abc123"}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            val result = fetchPage(api, 1, "+mountain -people", Filters(anime = false, sorting = "random", minimum = "1920x1080", color = "660000"), "abc123")
            val url = server.takeRequest().requestUrl!!
            assertEquals("+mountain -people", url.queryParameter("q"))
            assertTrue(url.encodedQuery!!.contains("%2Bmountain"))
            assertEquals("101", url.queryParameter("categories"))
            assertEquals("100", url.queryParameter("purity"))
            assertEquals("1920x1080", url.queryParameter("atleast"))
            assertEquals("660000", url.queryParameter("colors"))
            assertEquals("abc123", url.queryParameter("seed"))
            assertEquals("abc123", result.seed)
        } finally { server.shutdown() }
    }
    @Test fun `detail uses endpoint and treats missing purity as protected`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":{"id":"abc123","path":"https://w.wallhaven.cc/full/ab/wallhaven-abc123.jpg","file_type":"image/jpeg","thumbs":{"original":"https://example.com/preview.jpg"},"tags":[{"id":123,"name":"forest","purity":"sfw"},{"name":"unknown"}]}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/")).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            val result = fetchDetail(api, "abc123")
            assertEquals("/api/v1/w/abc123", server.takeRequest().requestUrl!!.encodedPath)
            assertEquals(Purity.UNKNOWN, result.wallpaper.purity)
            assertFalse(MediaPolicy.mayLoad(result.wallpaper.purity))
            assertEquals(123L, result.tags.first().id)
            assertEquals(Purity.SFW, result.tags.first().purity)
            assertNull(result.tags.last().id)
            assertEquals(Purity.UNKNOWN, result.tags.last().purity)
            assertEquals("image/jpeg", result.mime)
        } finally { server.shutdown() }
    }
    @Test fun `selected content ratings are encoded as Wallhaven purity bits`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":[],"meta":{"current_page":1,"last_page":1}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
            fetchPage(api, 1, filters = Filters(sfw = false, sketchy = true, nsfw = true))
            assertEquals("011", server.takeRequest().requestUrl!!.queryParameter("purity"))
        } finally { server.shutdown() }
    }
}
