package com.chromora.app.account

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AccountApiTest {
    @Test fun `verification sends key only in header and requires settings data`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setBody("""{"data":{"purity":["sfw"]}}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/")).addConverterFactory(GsonConverterFactory.create()).build().create(AccountApi::class.java)
            verifyKey(api, "example-test-key")
            val request = server.takeRequest()
            assertEquals("/api/v1/settings", request.requestUrl!!.encodedPath)
            assertEquals("example-test-key", request.getHeader("X-API-Key"))
            assertNull(request.requestUrl!!.query)
        } finally { server.shutdown() }
    }
    @Test fun `invalid key and malformed success are not accepted`() = runBlocking {
        val server = MockWebServer()
        try {
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(AccountApi::class.java)
            server.enqueue(MockResponse().setResponseCode(401))
            try { verifyKey(api, "invalid"); fail("Expected 401") } catch (e: HttpException) { assertEquals(401, e.code()) }
            server.enqueue(MockResponse().setBody("{}"))
            try { verifyKey(api, "key"); fail("Expected invalid response") } catch (_: IllegalStateException) { }
            try { verifyKey(api, "bad key"); fail("Expected invalid input") } catch (_: IllegalArgumentException) { }
            assertEquals(2, server.requestCount)
        } finally { server.shutdown() }
    }
}
