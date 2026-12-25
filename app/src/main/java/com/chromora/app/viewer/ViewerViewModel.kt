package com.chromora.app.viewer

import android.net.Uri
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.WallhavenRepository
import com.chromora.app.data.WallpaperDetail
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.friendlyError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.channels.awaitClose
import androidx.work.WorkInfo
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.CachePolicy
import coil3.request.SuccessResult
import coil3.decode.BlackholeDecoder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal fun neighborWallpapers(items: List<Wallpaper>, id: String): List<Wallpaper> {
    val index = items.indexOfFirst { it.id == id }
    if (index < 0) return emptyList()
    return listOf(index + 1, index - 1, index + 2, index - 2).mapNotNull { items.getOrNull(it) }
}

internal fun trustedOriginalUrl(url: String?): String? = url?.let(Uri::parse)?.takeIf {
    it.scheme.equals("https", true) && it.host.equals("w.wallhaven.cc", true) && it.port == -1 && it.userInfo == null
}?.toString()

internal fun shouldPreload(mode: String, hasInternet: Boolean, isWifi: Boolean): Boolean =
    hasInternet && (mode == "Any network" || (mode == "Wi-Fi only" && isWifi))

internal fun mayPreload(wallpaper: Wallpaper, authenticated: Boolean): Boolean =
    MediaPolicy.mayDownload(wallpaper.purity, true, authenticated)

internal fun viewerDetailFailure(id: String, fallback: Wallpaper?, localAvailable: Boolean, error: Exception): ViewerState =
    if (localAvailable && fallback?.id == id) ViewerState(id = id, detail = localViewerDetail(fallback))
    else if (error is java.io.IOException && fallback?.id == id)
        ViewerState(id = id, offline = true, detail = localViewerDetail(fallback), message = "Offline · cached details. Connect to load the original image.")
    else ViewerState(id = id, error = friendlyError(error))
private data class PreparedViewerImage(val id: String, val url: String, val image: coil3.Image)

internal fun localViewerDetail(wallpaper: Wallpaper): WallpaperDetail =
    WallpaperDetail(wallpaper, null, null, null, null, null, emptyList())

data class ViewerState(val id: String? = null, val detail: WallpaperDetail? = null, val loading: Boolean = false,
    val error: String? = null, val offline: Boolean = false, val downloading: Boolean = false, val progress: Int? = null, val savedUri: Uri? = null, val message: String? = null)

@HiltViewModel
class ViewerViewModel @Inject constructor(private val repository: WallhavenRepository, private val downloads: DownloadWork, private val applyCache: WallpaperApplyCache,
    @param:ApplicationContext private val context: Context) : ViewModel() {
    private val mutable = MutableStateFlow(ViewerState())
    val state = mutable.asStateFlow()
    private var loadJob: Job? = null
    private val cachedDetails = object : LinkedHashMap<String, WallpaperDetail>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, WallpaperDetail>?) = size > 12
    }
    private val cacheRevisions = mutableStateMapOf<String, Int>()
    private val preparedImage = mutableStateOf<PreparedViewerImage?>(null)
    fun preparedImage(id: String, url: Any): coil3.Image? = preparedImage.value?.takeIf { it.id == id && it.url == url }?.image
    fun preloadRevision(id: String): Int = cacheRevisions[id] ?: 0
    private fun notifyPreloadChanged(id: String) { cacheRevisions[id] = preloadRevision(id) + 1 }
    fun cachedDetail(id: String): WallpaperDetail? {
        preloadRevision(id) // Subscribe Compose callers to preloaded metadata changes.
        return cachedDetails[id]
    }
    suspend fun prepareApply(detail: WallpaperDetail, allowed: Boolean, authenticated: Boolean): Uri = applyCache.prepare(detail, allowed, authenticated)
    fun releaseApply(uri: Uri) { viewModelScope.launch { applyCache.release(uri) } }

    suspend fun watchPreloads(items: List<Wallpaper>, id: String, authenticated: Boolean, mode: String) {
        if (mode == "Off") return
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        fun canPreload(): Boolean {
            val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
            return shouldPreload(mode, capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
        }
        callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { trySend(canPreload()) }
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { trySend(canPreload()) }
                override fun onLost(network: Network) { trySend(canPreload()) }
            }
            connectivity.registerDefaultNetworkCallback(callback)
            trySend(canPreload())
            awaitClose { connectivity.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged().collectLatest { allowed ->
            if (allowed) prefetchNeighbors(items, id, authenticated)
        }
    }

    @OptIn(coil3.annotation.ExperimentalCoilApi::class)
    suspend fun prefetchNeighbors(items: List<Wallpaper>, id: String, authenticated: Boolean) {
        val currentIndex = items.indexOfFirst { it.id == id }
        val nextId = if (currentIndex >= 0) items.getOrNull(currentIndex + 1)?.id else null
        for (wallpaper in neighborWallpapers(items, id)) {
            if (!mayPreload(wallpaper, authenticated)) continue
            try {
                val detail = cachedDetails[wallpaper.id] ?: repository.wallpaperDetail(wallpaper.id).also { cachedDetails[wallpaper.id] = it; notifyPreloadChanged(wallpaper.id) }
                if (!mayPreload(detail.wallpaper, authenticated)) continue
                val url = trustedOriginalUrl(detail.originalUrl) ?: continue
                val request = ImageRequest.Builder(context).data(url)
                if (wallpaper.id == nextId) {
                    // Decode one screen-sized preview; the viewer still loads the original for zooming.
                    val metrics = context.resources.displayMetrics
                    request.size(metrics.widthPixels.coerceAtLeast(1), metrics.heightPixels.coerceAtLeast(1)).scale(coil3.size.Scale.FIT)
                } else {
                    // More distant neighbors only warm the disk cache.
                    request.memoryCachePolicy(CachePolicy.DISABLED).decoderFactory(BlackholeDecoder.Factory())
                }
                val result = SingletonImageLoader.get(context).execute(request.build())
                if (wallpaper.id == nextId && result is SuccessResult) preparedImage.value = PreparedViewerImage(wallpaper.id, url, result.image)
                notifyPreloadChanged(wallpaper.id)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { /* The viewer will retry when opened. */ }
        }
    }
    fun open(id: String, fallback: Wallpaper? = null, force: Boolean = false, localAvailable: Boolean = false) {
        if (mutable.value.downloading || (!force && mutable.value.id == id && (mutable.value.detail != null || mutable.value.loading))) return
        loadJob?.cancel()
        val cached = if (force) null else cachedDetails[id]
        if (cached != null) { mutable.value = ViewerState(id = id, detail = cached); return }
        mutable.value = ViewerState(id = id, loading = true, detail = if (localAvailable && fallback != null) localViewerDetail(fallback) else null)
        loadJob = viewModelScope.launch {
            try { val detail = repository.wallpaperDetail(id); cachedDetails[id] = detail; mutable.update { it.copy(detail = detail, loading = false) } }
            catch (e: CancellationException) { throw e }
              catch (e: Exception) { mutable.value = viewerDetailFailure(id, fallback, localAvailable, e) }
        }
    }
    fun retry() { mutable.value.id?.let { open(it, mutable.value.detail?.wallpaper, force = true) } }
    fun download(allowed: Boolean, authenticated: Boolean) {
        val detail = mutable.value.detail ?: return
        if (mutable.value.downloading || !MediaPolicy.mayDownload(detail.wallpaper.purity, allowed, authenticated)) return
        mutable.update { it.copy(downloading = true, progress = null, message = null) }
        viewModelScope.launch {
            try {
                val id = downloads.enqueue(detail)
                val finished = downloads.observe(id).first { info ->
                    if (info != null) {
                        val p = info.progress.getInt(DOWNLOAD_PROGRESS, -1).takeIf { it >= 0 }
                        mutable.update { it.copy(progress = p) }
                    }
                    info?.state?.isFinished == true
                }
                val uri = finished?.outputData?.getString(DOWNLOAD_URI)?.let(Uri::parse)
                if (finished?.state == WorkInfo.State.SUCCEEDED && uri != null)
                    mutable.update { it.copy(downloading = false, savedUri = uri, message = "Saved to your download folder.") }
                else mutable.update { it.copy(downloading = false, message = if (finished?.state == WorkInfo.State.CANCELLED) "Download cancelled." else finished?.outputData?.getString(DOWNLOAD_ERROR) ?: "Download couldn't finish. Check your connection and storage, then try again.") }
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) { mutable.update { it.copy(downloading = false, message = "Could not start the download. Try again.") } }
        }
    }
    fun message(text: String) { mutable.update { it.copy(message = text) } }
}
