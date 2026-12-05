package com.chromora.app.viewer

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import coil3.SingletonImageLoader
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.WallpaperDetail
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/** Stages a private, temporary copy for WallpaperManager and the system crop tool. */
@Singleton
class WallpaperApplyCache @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()

    suspend fun prepare(detail: WallpaperDetail, allowed: Boolean, authenticated: Boolean): Uri = withContext(Dispatchers.IO) {
        require(MediaPolicy.mayDownload(detail.wallpaper.purity, allowed, authenticated))
        val url = trustedOriginalUrl(detail.originalUrl) ?: error("Original unavailable")
        val extension = when (detail.mime) { "image/jpeg" -> ".jpg"; "image/png" -> ".png"; else -> error("Unsupported image format") }
        val directory = File(context.cacheDir, "wallpaper_apply").apply { check(isDirectory || mkdirs()) }
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        directory.listFiles()?.filter { it.isFile && it.name.startsWith("apply-") && it.lastModified() < cutoff }?.forEach { it.delete() }
        val temporary = File.createTempFile("apply-", extension, directory)
        try {
            suspend fun copy(input: InputStream) {
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                }
            }
            val snapshot = SingletonImageLoader.get(context).diskCache?.openSnapshot(url)
            if (snapshot != null) {
                snapshot.use { it.data.toFile().inputStream().use { input -> copy(input) } }
            } else {
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful)
                    (response.body ?: error("Empty image response")).byteStream().use { copy(it) }
                }
            }
            coroutineContext.ensureActive()
            FileProvider.getUriForFile(context, "${context.packageName}.wallpaper_apply", temporary)
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    suspend fun release(uri: Uri) = withContext(Dispatchers.IO) {
        if (uri.authority != "${context.packageName}.wallpaper_apply") return@withContext
        val name = uri.lastPathSegment ?: return@withContext
        if (!name.matches(Regex("apply-[a-zA-Z0-9_-]+\\.(jpg|png)"))) return@withContext
        File(context.cacheDir.resolve("wallpaper_apply"), name).delete()
    }
}
