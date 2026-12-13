package com.chromora.app.viewer

import android.content.Context
import com.chromora.app.account.SecureKeyStore
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.Purity
import com.chromora.app.data.WallhavenRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject

internal data class VerifiedDownloadRating(val purity: Purity, val digest: String)
internal sealed interface DownloadVerification {
    data class Match(val rating: VerifiedDownloadRating) : DownloadVerification
    data object Mismatch : DownloadVerification
    data object Unavailable : DownloadVerification
}

/** A filename supplies a candidate ID; the actual bytes must match before it can supply a rating. */
class DownloadRatingVerifier @Inject constructor(@param:ApplicationContext private val context: Context,
    private val wallhaven: WallhavenRepository, private val keys: SecureKeyStore) {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).callTimeout(90, TimeUnit.SECONDS).build()

    internal suspend fun verify(image: DownloadedImage, canContinue: () -> Boolean): DownloadVerification {
        val id = image.wallpaperId ?: return DownloadVerification.Unavailable
        if (image.size > MAX_RATING_VERIFY_BYTES || !canContinue()) return DownloadVerification.Unavailable
        val detail = wallhaven.wallpaperDetail(id)
        val authorized = withContext(Dispatchers.IO) { runCatching { keys.readVerified() != null }.getOrDefault(false) }
        if (!MediaPolicy.mayDownload(detail.wallpaper.purity, true, authorized)) return DownloadVerification.Unavailable
        val url = trustedOriginalUrl(detail.originalUrl) ?: return DownloadVerification.Unavailable
        return withContext(Dispatchers.IO) {
            val local = context.contentResolver.openInputStream(image.uri)?.use { digestImage(it, canContinue) } ?: return@withContext DownloadVerification.Unavailable
            currentCoroutineContext().ensureActive()
            val request = Request.Builder().url(url).build()
            val remote = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext DownloadVerification.Unavailable
                val body = response.body ?: return@withContext DownloadVerification.Unavailable
                val length = body.contentLength()
                if (length > MAX_RATING_VERIFY_BYTES) return@withContext DownloadVerification.Unavailable
                if (length > 0 && image.size > 0 && length != image.size) return@withContext DownloadVerification.Mismatch
                body.byteStream().use { digestImage(it, canContinue) }
            }
            currentCoroutineContext().ensureActive()
            if (remote == null) return@withContext DownloadVerification.Unavailable
            if (local != remote) return@withContext DownloadVerification.Mismatch
            // Reject changes made during the network request.
            val current = context.contentResolver.openInputStream(image.uri)?.use { digestImage(it, canContinue) }
            if (current != local) return@withContext DownloadVerification.Unavailable
            if (detail.wallpaper.purity == Purity.NSFW && runCatching { keys.readVerified() == null }.getOrDefault(true)) return@withContext DownloadVerification.Unavailable
            DownloadVerification.Match(VerifiedDownloadRating(detail.wallpaper.purity, local))
        }
    }
}
