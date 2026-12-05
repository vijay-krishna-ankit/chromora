package com.chromora.app.viewer

import android.content.Context
import androidx.work.*
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.WallpaperDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

internal const val DOWNLOAD_TAG = "chromora-wallpaper-download"
internal const val DOWNLOAD_ID = "wallpaper_id"
internal const val DOWNLOAD_URI = "saved_uri"
internal const val DOWNLOAD_PROGRESS = "download_progress"
internal const val DOWNLOAD_ERROR = "download_error"
private const val DOWNLOAD_URL = "original_url"
private const val DOWNLOAD_MIME = "mime"
private const val DOWNLOAD_PURITY = "purity"

class WallpaperDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(DOWNLOAD_ID) ?: return Result.failure()
        val url = inputData.getString(DOWNLOAD_URL) ?: return Result.failure()
        val mime = inputData.getString(DOWNLOAD_MIME) ?: return Result.failure()
        val purity = Purity.fromApi(inputData.getString(DOWNLOAD_PURITY))
        if (purity == Purity.UNKNOWN) return Result.failure()
        val detail = WallpaperDetail(Wallpaper(id, purity, null, 0, 0), url, mime, null, null, null, emptyList())
        val notifications = DownloadNotifications(applicationContext)
        notifications.progress(id, null)
        var last: Int? = null
        return try {
            val uri = ImageDownloadRepository(applicationContext).save(detail) { progress ->
                if (progress != last) {
                    last = progress
                    setProgressAsync(workDataOf(DOWNLOAD_PROGRESS to (progress ?: -1)))
                    notifications.progress(id, progress)
                }
            }
            notifications.complete(id, uri, mime)
            Result.success(workDataOf(DOWNLOAD_URI to uri.toString(), DOWNLOAD_ID to id, "mime" to mime))
        } catch (e: CancellationException) {
            notifications.cancel(id)
            throw e
        } catch (e: IOException) {
            if (runAttemptCount < 2) { notifications.cancel(id); Result.retry() }
            else {
                val message = downloadFailureMessage(e)
                notifications.failed(id, message)
                Result.failure(workDataOf(DOWNLOAD_ID to id, DOWNLOAD_ERROR to message, DOWNLOAD_URL to url, DOWNLOAD_MIME to mime, DOWNLOAD_PURITY to purity.name.lowercase()))
            }
        } catch (e: Exception) {
            val message = downloadFailureMessage(e)
            notifications.failed(id, message)
            Result.failure(workDataOf(DOWNLOAD_ID to id, DOWNLOAD_ERROR to message, DOWNLOAD_URL to url, DOWNLOAD_MIME to mime, DOWNLOAD_PURITY to purity.name.lowercase()))
        }
    }
}

internal fun downloadFailureMessage(error: Throwable): String {
    val detail = error.message.orEmpty()
    return when {
        error is SecurityException || detail.contains("permission", true) || detail.contains("denied", true) || detail.contains("EACCES", true) ->
            "Chromora can't access the selected download folder. Choose it again in Settings > Storage, then retry."
        detail.contains("ENOSPC", true) || detail.contains("no space", true) || detail.contains("not enough space", true) ->
            "Your device is out of storage. Free some space, then retry the download."
        detail.contains("verified account", true) || detail.contains("account", true) ->
            "This wallpaper requires a verified Wallhaven account. Check the Account settings, then retry."
        Regex("Image download failed \\((4\\d\\d)\\)").find(detail)?.groupValues?.get(1) == "404" ->
            "Wallhaven no longer has this original image available."
        Regex("Image download failed \\((4\\d\\d)\\)").containsMatchIn(detail) ->
            "Wallhaven rejected this download. Check the account and try again later."
        detail.contains("invalid", true) || detail.contains("unsupported", true) ->
            "The image returned by Wallhaven could not be saved. Try again later."
        else -> "Download couldn't finish. Check your connection and available storage, then retry."
    }
}

@Singleton
class DownloadWork @Inject constructor(@ApplicationContext context: Context) {
    private val work = WorkManager.getInstance(context)
    val jobs: Flow<List<WorkInfo>> = work.getWorkInfosByTagFlow(DOWNLOAD_TAG)
    fun observe(id: UUID): Flow<WorkInfo?> = work.getWorkInfoByIdFlow(id)
    suspend fun enqueue(detail: WallpaperDetail): UUID = withContext(Dispatchers.IO) {
        require(detail.wallpaper.purity != Purity.UNKNOWN)
        val name = "chromora-download-${detail.wallpaper.id}"
        work.getWorkInfosForUniqueWork(name).get().firstOrNull { !it.state.isFinished }?.let { return@withContext it.id }
        val request = OneTimeWorkRequestBuilder<WallpaperDownloadWorker>()
            .setInputData(workDataOf(DOWNLOAD_ID to detail.wallpaper.id, "original_url" to detail.originalUrl,
                "mime" to detail.mime, "purity" to detail.wallpaper.purity.name.lowercase()))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .addTag(DOWNLOAD_TAG).addTag("wallpaper-${detail.wallpaper.id}").build()
        work.enqueueUniqueWork(name, ExistingWorkPolicy.KEEP, request).result.get()
        val infos = work.getWorkInfosForUniqueWork(name).get()
        infos.firstOrNull { it.id == request.id }?.id ?: infos.firstOrNull { !it.state.isFinished }?.id ?: request.id
    }
    suspend fun retry(id: UUID): UUID = withContext(Dispatchers.IO) {
        val failed = work.getWorkInfoById(id).get() ?: error("Download task not found")
        require(failed.state == WorkInfo.State.FAILED)
        val wallpaperId = failed.tags.firstOrNull { it.startsWith("wallpaper-") }?.removePrefix("wallpaper-") ?: error("Wallpaper ID missing")
        val request = OneTimeWorkRequestBuilder<WallpaperDownloadWorker>()
            .setInputData(workDataOf(DOWNLOAD_ID to wallpaperId,
                DOWNLOAD_URL to (failed.outputData.getString(DOWNLOAD_URL) ?: error("Retry link missing")),
                DOWNLOAD_MIME to (failed.outputData.getString(DOWNLOAD_MIME) ?: error("Image type missing")),
                DOWNLOAD_PURITY to (failed.outputData.getString(DOWNLOAD_PURITY) ?: error("Rating missing"))))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .addTag(DOWNLOAD_TAG).addTag("wallpaper-$wallpaperId").build()
        work.enqueueUniqueWork("chromora-download-$wallpaperId", ExistingWorkPolicy.REPLACE, request).result.get()
        request.id
    }
    fun cancel(id: UUID) { work.cancelWorkById(id) }
}
