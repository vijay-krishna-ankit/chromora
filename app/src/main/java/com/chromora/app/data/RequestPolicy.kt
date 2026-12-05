package com.chromora.app.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Conservative per-process budget; waiting is cancellable and shared across feed and detail calls. */
internal class RequestGate(private val limit: Int = 40, private val intervalNanos: Long = 60_000_000_000L) {
    private val mutex = Mutex()
    private val calls = ArrayDeque<Long>()
    suspend fun acquire() {
        while (true) {
            val waitMillis = mutex.withLock {
                val now = System.nanoTime()
                while (calls.isNotEmpty() && now - calls.first() >= intervalNanos) calls.removeFirst()
                if (calls.size < limit) { calls.addLast(now); 0L }
                else ((intervalNanos - (now - calls.first())) / 1_000_000L).coerceAtLeast(1L)
            }
            if (waitMillis == 0L) return
            delay(waitMillis)
        }
    }
}

internal fun retryDelayMillis(header: String?, attempt: Int, nowMillis: Long = System.currentTimeMillis()): Long {
    val requested = header?.trim()?.let { value ->
        value.toLongOrNull()?.coerceAtLeast(0)?.coerceAtMost(86_400)?.times(1000)
            ?: runCatching { (ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() - nowMillis).coerceAtLeast(0) }.getOrNull()
    }
    return if (requested != null) requested.coerceAtLeast(1000) else (1000L shl attempt.coerceIn(0, 5)).coerceAtMost(60_000)
}

internal suspend fun <T> retryRateLimited(wait: suspend (Long) -> Unit = { delay(it) }, request: suspend () -> T): T {
    var attempt = 0
    while (true) {
        try { return request() }
        catch (e: HttpException) {
            if (e.code() != 429 || attempt >= 2) throw e
            val delayMillis = retryDelayMillis(e.response()?.headers()?.get("Retry-After"), attempt++)
            if (delayMillis > 60_000) throw e
            wait(delayMillis)
        }
    }
}
