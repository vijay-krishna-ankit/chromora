package com.chromora.app.data

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class RequestPolicyTest {
    @Test fun delayHonorsRetryAfterAndCapsLargeValues() {
        assertEquals(5000L, retryDelayMillis("5", 0))
        assertEquals(86_400_000L, retryDelayMillis("999999", 0))
        assertEquals(2000L, retryDelayMillis(null, 1))
    }
    @Test fun retriesRateLimitButNotOtherErrors() = runBlocking {
        var calls = 0
        val waits = mutableListOf<Long>()
        val result = retryRateLimited(wait = { waits.add(it) }) {
            calls++
            if (calls < 3) throw HttpException(Response.error<Any>(429, "rate limited".toResponseBody("text/plain".toMediaType())))
            "ok"
        }
        assertEquals("ok", result); assertEquals(3, calls); assertEquals(listOf(1000L, 2000L), waits)
        calls = 0
        try { retryRateLimited(wait = { error("Should not wait") }) { calls++; throw HttpException(Response.error<Any>(404, "missing".toResponseBody())) } }
        catch (e: HttpException) { assertEquals(404, e.code()) }
        assertEquals(1, calls)
    }
}
