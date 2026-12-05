package com.chromora.app.viewer

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.DocumentsContract
import com.chromora.app.data.Purity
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
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class DownloadedImage(val uri: Uri, val name: String, val mime: String, val size: Long, val purity: Purity = Purity.UNKNOWN,
    val width: Int = 0, val height: Int = 0) {
    val wallpaperId: String? get() = Regex("(?i)^(?:chromora|wallhaven)-([a-z0-9]{6})\\.[a-z0-9]+$").matchEntire(name)?.groupValues?.get(1)?.lowercase()
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(@ApplicationContext private val context: Context, private val work: DownloadWork, private val settings: SettingsRepository) : ViewModel() {
    val jobs = work.jobs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val mutableImages = MutableStateFlow<List<DownloadedImage>>(emptyList())
    val images = mutableImages.asStateFlow()
    private val mutableError = MutableStateFlow<String?>(null)
    val error = mutableError.asStateFlow()
    private var refreshJob: Job? = null
    init { viewModelScope.launch { work.jobs.map { jobs -> jobs.map { it.id to it.state } }.distinctUntilChanged().collect { refresh() } } }
    fun refresh() { refreshJob?.cancel(); refreshJob = viewModelScope.launch {
        try {
            val customTree = settings.settings.first().downloadFolderUri?.let(Uri::parse)
            val found = withContext(Dispatchers.IO) {
                val uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                val columns = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.MIME_TYPE,
                    MediaStore.Images.Media.SIZE, MediaStore.Images.Media.DESCRIPTION, MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.HEIGHT)
                val mediaStoreImages = context.contentResolver.query(uri, columns,
                    "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.OWNER_PACKAGE_NAME}=? AND ${MediaStore.Images.Media.IS_PENDING}=0",
                    arrayOf("${Environment.DIRECTORY_PICTURES}/Chromora/%", context.packageName), "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
                    buildList { while (c.moveToNext()) {
                        val description = c.getString(4).orEmpty()
                        val purity = Regex("(?i)^Chromora\\|purity=(sfw|sketchy|nsfw)$").matchEntire(description)?.groupValues?.get(1)?.let(Purity::fromApi) ?: Purity.UNKNOWN
                        add(DownloadedImage(ContentUris.withAppendedId(uri, c.getLong(0)), c.getString(1) ?: "Wallpaper", c.getString(2) ?: "image/*",
                            c.getLong(3), purity, c.getInt(5), c.getInt(6)))
                    } }
                } ?: emptyList()
                val selectedFolderImages = customTree?.let(::readSelectedFolderImages).orEmpty()
                (mediaStoreImages + selectedFolderImages).distinctBy { it.uri }
            }
            mutableImages.value = found; mutableError.value = null
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { mutableError.value = "Could not load downloads. Try again." }
    } }

    private fun readSelectedFolderImages(tree: Uri): List<DownloadedImage> {
        val resolver = context.contentResolver
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId)
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE)
        val metadata = context.getSharedPreferences("chromora_download_metadata", Context.MODE_PRIVATE)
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
                    val purity = metadata.getString(documentUri.toString(), null)?.let { runCatching { Purity.valueOf(it) }.getOrNull() } ?: Purity.UNKNOWN
                    val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else 0L
                    val bounds = BitmapFactory.Options().also { options -> options.inJustDecodeBounds = true
                        runCatching { resolver.openInputStream(documentUri)?.use { BitmapFactory.decodeStream(it, null, options) } }
                    }
                    add(DownloadedImage(documentUri, name, mime, size, purity, bounds.outWidth.coerceAtLeast(0), bounds.outHeight.coerceAtLeast(0)))
                }
            }
        } ?: emptyList()
    }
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

internal fun downloadJobId(info: WorkInfo): String? = info.tags.firstOrNull { it.startsWith("wallpaper-") }?.removePrefix("wallpaper-")
