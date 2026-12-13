package com.chromora.app.viewer

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.os.Environment
import android.provider.MediaStore
import android.provider.DocumentsContract
import com.chromora.app.data.Purity
import com.chromora.app.data.WallhavenRepository
import com.chromora.app.settings.SettingsRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class DownloadedImage(val uri: Uri, val name: String, val mime: String, val size: Long, val purity: Purity = Purity.UNKNOWN,
    val width: Int = 0, val height: Int = 0, val userRated: Boolean = false, val filenameRated: Boolean = false) {
    val wallpaperId: String? get() = filenameWallpaperId(name)
}
internal fun filenameWallpaperId(name: String?): String? = name?.let { Regex("(?i)^(?:chromora|wallhaven)-([a-z0-9]{6})\\.[a-z0-9]+$").matchEntire(it)?.groupValues?.get(1)?.lowercase() }

@HiltViewModel
class DownloadsViewModel @Inject constructor(@ApplicationContext private val context: Context, private val work: DownloadWork, private val settings: SettingsRepository, private val wallhaven: WallhavenRepository, private val verifier: DownloadRatingVerifier) : ViewModel() {
    val jobs = work.jobs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val mutableImages = MutableStateFlow<List<DownloadedImage>>(emptyList())
    val images = mutableImages.asStateFlow()
    private val mutableError = MutableStateFlow<String?>(null)
    val error = mutableError.asStateFlow()
    private val mutableCheckingRatings = MutableStateFlow(false)
    val checkingRatings = mutableCheckingRatings.asStateFlow()
    private var refreshJob: Job? = null
    private var verifyJob: Job? = null
    private val lastVerification = mutableMapOf<Uri, Long>()
    init {
        viewModelScope.launch { work.jobs.map { jobs -> jobs.map { it.id to it.state } }.distinctUntilChanged().collect { refresh() } }
        viewModelScope.launch { settings.settings.map { it.downloadFolderUri to it.downloadFolderSetupComplete }.distinctUntilChanged().collect { refresh() } }
        viewModelScope.launch { while (isActive) { delay(60_000); startRatingChecks() } }
    }
    fun refresh() { refreshJob?.cancel(); refreshJob = viewModelScope.launch {
        try {
            val customTree = settings.settings.first().downloadFolderUri?.let(Uri::parse)
            val found = withContext(Dispatchers.IO) {
                val mediaStoreImages = readDefaultFolderImages(context)
                val selectedFolderImages = customTree?.let(::readSelectedFolderImages).orEmpty()
                (mediaStoreImages + selectedFolderImages).distinctBy { it.uri }
            }
            mutableImages.value = found; mutableError.value = null
            startRatingChecks()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { mutableError.value = "Could not load downloads. Try again." }
    } }

    private fun startRatingChecks() {
        if (verifyJob?.isActive == true) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        val network = connectivity.activeNetwork ?: return
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return
        val now = SystemClock.elapsedRealtime()
        val localRatings = LocalDownloadRatings(context)
        val candidates = mutableImages.value.filter { it.purity == Purity.UNKNOWN && it.wallpaperId != null &&
            !localRatings.hasFilenameMismatch(it.uri, it.name) &&
            (lastVerification[it.uri]?.let { last -> now - last >= 6 * 60 * 60_000L } ?: true) }
        if (candidates.isEmpty()) return
        verifyJob = viewModelScope.launch {
            mutableCheckingRatings.value = true
            try {
                for (image in candidates) {
                    val active = connectivity.activeNetwork ?: break
                    val current = connectivity.getNetworkCapabilities(active) ?: break
                    if (!current.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) break
                    lastVerification[image.uri] = SystemClock.elapsedRealtime()
                    try {
                        val id = image.wallpaperId ?: continue
                        val purity = wallhaven.wallpaperDetail(id).wallpaper.purity.takeIf { it != Purity.UNKNOWN } ?: continue
                        val stored = withContext(Dispatchers.IO) { LocalDownloadRatings(context).setFilenameIfUnrated(image.uri, id, purity) }
                        if (stored) mutableImages.update { items -> items.map { item ->
                            if (item.uri == image.uri && item.name == image.name && item.purity == Purity.UNKNOWN) item.copy(purity = purity, filenameRated = true) else item
                        } }
                    } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                      catch (_: Exception) { /* Leave unverified files protected and retry later. */ }
                }
            } finally { mutableCheckingRatings.value = false }
        }
    }

    private fun readSelectedFolderImages(tree: Uri): List<DownloadedImage> {
        val resolver = context.contentResolver
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId)
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE)
        val metadata = LocalDownloadRatings(context)
        return resolver.query(children, columns, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            buildList {
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex) ?: continue
                    val mime = cursor.getString(mimeIndex) ?: continue
                    if (!mime.startsWith("image/", ignoreCase = true)) continue
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(idIndex))
                    val purity = metadata.get(documentUri, name)
                    val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else 0L
                    val bounds = BitmapFactory.Options().also { options -> options.inJustDecodeBounds = true
                        runCatching { resolver.openInputStream(documentUri)?.use { BitmapFactory.decodeStream(it, null, options) } }
                    }
                    add(DownloadedImage(documentUri, name, mime, size, purity, bounds.outWidth.coerceAtLeast(0), bounds.outHeight.coerceAtLeast(0), metadata.isUserAssigned(documentUri), metadata.isFilenameMatch(documentUri, name)))
                }
            }
        } ?: emptyList()
    }
    fun markRating(image: DownloadedImage, purity: Purity, onResult: (Boolean) -> Unit = {}) { viewModelScope.launch {
        try { withContext(Dispatchers.IO) { LocalDownloadRatings(context).set(image.uri, purity, userAssigned = true) }; refresh(); onResult(true) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutableError.value = "Could not save the image rating. Try again."; onResult(false) }
    } }
    fun verifyOriginal(image: DownloadedImage, onResult: (String) -> Unit) { viewModelScope.launch {
        try {
            val id = image.wallpaperId
            val result = if (id == null) DownloadVerification.Unavailable else verifier.verify(image) { true }
            val message = when (result) {
                is DownloadVerification.Match -> {
                    val saved = withContext(Dispatchers.IO) { LocalDownloadRatings(context).setVerifiedIfUnrated(image.uri, result.rating.digest, result.rating.purity, id) }
                    if (saved) { refresh(); "The file matches the Wallhaven original." } else "The rating changed while checking; no changes were made."
                }
                DownloadVerification.Mismatch -> {
                    val cleared = id != null && withContext(Dispatchers.IO) { LocalDownloadRatings(context).markFilenameMismatch(image.uri, id) }
                    if (cleared) { refresh(); "The file differs from the Wallhaven original. Its rating is now unknown." }
                    else "The rating changed while checking; no changes were made."
                }
                DownloadVerification.Unavailable -> "Could not verify this file. Its rating remains based on the filename."
            }
            onResult(message)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { onResult("Could not verify this file. Its rating remains based on the filename.") }
    } }
    fun lookupRating(id: String, onResult: (Purity?) -> Unit) { viewModelScope.launch {
        try { onResult(wallhaven.wallpaperDetail(id).wallpaper.purity.takeIf { it != Purity.UNKNOWN }) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { onResult(null) }
    } }
    fun setWallhavenRating(image: DownloadedImage, onResult: (Boolean) -> Unit) { viewModelScope.launch {
        try {
            val id = image.wallpaperId ?: error("Missing wallpaper ID")
            val purity = wallhaven.wallpaperDetail(id).wallpaper.purity
            require(purity != Purity.UNKNOWN)
            withContext(Dispatchers.IO) { LocalDownloadRatings(context).setWallhavenRating(image.uri, id, purity) }
            refresh()
            onResult(true)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { onResult(false) }
    } }
    fun cancel(id: UUID) = work.cancel(id)
    fun retry(id: UUID) { viewModelScope.launch {
        try { work.retry(id); mutableError.value = null }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutableError.value = "Could not restart this download. Open the wallpaper and try again." }
    } }
    fun delete(image: DownloadedImage) { viewModelScope.launch {
        try {
            val count = withContext(Dispatchers.IO) { context.contentResolver.delete(image.uri, null, null) }
            if (count != 1) error("Could not delete")
            refresh()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { mutableError.value = "Could not delete this image. It may have been moved or removed." }
    } }
}

internal fun defaultDownloadPurity(owner: String?, packageName: String, description: String?): Purity =
    if (owner != packageName) Purity.UNKNOWN else
        Regex("(?i)^Chromora\\|purity=(sfw|sketchy|nsfw)$").matchEntire(description.orEmpty())?.groupValues?.get(1)?.let(Purity::fromApi) ?: Purity.UNKNOWN

internal fun readDefaultFolderImages(context: Context): List<DownloadedImage> {
    val uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val columns = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.MIME_TYPE,
        MediaStore.Images.Media.SIZE, MediaStore.Images.Media.DESCRIPTION, MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.HEIGHT,
        MediaStore.Images.Media.OWNER_PACKAGE_NAME)
    val metadata = LocalDownloadRatings(context)
    return context.contentResolver.query(uri, columns,
        "${MediaStore.Images.Media.RELATIVE_PATH}=? AND ${MediaStore.Images.Media.IS_PENDING}=0",
        arrayOf("${Environment.DIRECTORY_PICTURES}/Chromora/"), "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
        buildList { while (c.moveToNext()) {
            val imageUri = ContentUris.withAppendedId(uri, c.getLong(0))
            val name = c.getString(1) ?: "Wallpaper"
            val stored = metadata.get(imageUri, name)
            val purity = if (stored != Purity.UNKNOWN || metadata.hasFilenameMismatch(imageUri, name)) stored else defaultDownloadPurity(c.getString(7), context.packageName, c.getString(4))
            add(DownloadedImage(imageUri, name, c.getString(2) ?: "image/*",
                c.getLong(3), purity, c.getInt(5), c.getInt(6), metadata.isUserAssigned(imageUri), metadata.isFilenameMatch(imageUri, name)))
        } }
    } ?: emptyList()
}

internal fun downloadJobId(info: WorkInfo): String? = info.tags.firstOrNull { it.startsWith("wallpaper-") }?.removePrefix("wallpaper-")
