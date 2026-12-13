package com.chromora.app.viewer

import android.content.Context
import android.net.Uri
import com.chromora.app.data.Purity
import java.io.InputStream
import java.security.MessageDigest

internal const val MAX_RATING_VERIFY_BYTES = 50L * 1024 * 1024
internal fun digestImage(input: InputStream, canContinue: () -> Boolean = { true }): String? {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(65536)
    var total = 0L
    while (true) {
        if (!canContinue()) return null
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        if (total > MAX_RATING_VERIFY_BYTES) return null
        digest.update(buffer, 0, count)
    }
    if (total == 0L) return null
    return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

/** Filename matches are recorded separately from byte-verified and user-assigned ratings. */
internal class LocalDownloadRatings(context: Context) {
    private val resolver = context.contentResolver
    private val preferences = context.getSharedPreferences("chromora_download_metadata", Context.MODE_PRIVATE)
    fun get(uri: Uri, filename: String? = null): Purity {
        val stored = preferences.getString(uri.toString(), null) ?: return Purity.UNKNOWN
        if (stored.startsWith("filename:")) {
            val parts = stored.split(":")
            return if (parts.size == 3 && filenameWallpaperId(filename) == parts[1]) Purity.fromApi(parts[2]) else Purity.UNKNOWN
        }
        if (stored.startsWith("verified:")) {
            val parts = stored.split(":")
            if (parts.size != 3) return Purity.UNKNOWN
            val current = runCatching { resolver.openInputStream(uri)?.use { digestImage(it) } }.getOrNull()
            return if (current != null && current == parts[1]) Purity.fromApi(parts[2]) else Purity.UNKNOWN
        }
        return Purity.fromApi(stored.removePrefix("user:"))
    }
    fun isUserAssigned(uri: Uri): Boolean = preferences.getString(uri.toString(), null)?.startsWith("user:") == true
    fun hasFilenameMismatch(uri: Uri, filename: String): Boolean =
        preferences.getString(uri.toString(), null) == "mismatch:${filenameWallpaperId(filename)}"
    fun isFilenameMatch(uri: Uri, filename: String): Boolean {
        val stored = preferences.getString(uri.toString(), null) ?: return false
        val parts = stored.split(":")
        return parts.size == 3 && parts[0] == "filename" && filenameWallpaperId(filename) == parts[1]
    }
    fun setFilenameIfUnrated(uri: Uri, id: String, purity: Purity): Boolean = synchronized(lock) {
        require(uri.scheme == "content" && id.matches(Regex("[a-z0-9]{6}")) && purity != Purity.UNKNOWN)
        val existing = preferences.getString(uri.toString(), null)
        if (existing != null && !(existing.startsWith("filename:") && !existing.startsWith("filename:$id:"))) return@synchronized false
        check(preferences.edit().putString(uri.toString(), "filename:$id:${purity.name}").commit())
        true
    }
    fun setWallhavenRating(uri: Uri, id: String, purity: Purity) = synchronized(lock) {
        require(uri.scheme == "content" && id.matches(Regex("[a-z0-9]{6}")) && purity != Purity.UNKNOWN)
        check(preferences.edit().putString(uri.toString(), "filename:$id:${purity.name}").commit())
    }
    fun markFilenameMismatch(uri: Uri, id: String): Boolean = synchronized(lock) {
        if (preferences.getString(uri.toString(), null)?.startsWith("filename:$id:") != true) return@synchronized false
        check(preferences.edit().putString(uri.toString(), "mismatch:$id").commit())
        true
    }
    fun set(uri: Uri, purity: Purity, userAssigned: Boolean = false) {
        require(uri.scheme == "content" && purity != Purity.UNKNOWN)
        synchronized(lock) { check(preferences.edit().putString(uri.toString(), (if (userAssigned) "user:" else "") + purity.name).commit()) { "Could not save image rating" } }
    }
    fun setVerifiedIfUnrated(uri: Uri, digest: String, purity: Purity, filenameId: String? = null): Boolean = synchronized(lock) {
        require(uri.scheme == "content" && purity != Purity.UNKNOWN && digest.matches(Regex("[0-9a-f]{64}")))
        // Never replace a rating assigned while the check was in progress.
        val existing = preferences.getString(uri.toString(), null)
        if (existing != null && !existing.startsWith("verified:") && !(filenameId != null && existing.startsWith("filename:$filenameId:"))) return@synchronized false
        check(preferences.edit().putString(uri.toString(), "verified:$digest:${purity.name}").commit())
        true
    }
    private companion object { val lock = Any() }
}
