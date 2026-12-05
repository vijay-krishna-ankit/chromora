package com.chromora.app.viewer

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.os.Environment
import android.provider.MediaStore
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.WallpaperDetail
import com.chromora.app.account.SecureKeyStore
import com.chromora.app.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageDownloadRepository @Inject constructor(@param:ApplicationContext private val context: Context) {
    suspend fun save(detail: WallpaperDetail, onProgress: (Int?) -> Unit): Uri = withContext(Dispatchers.IO) {
        val authenticated = if (detail.wallpaper.purity == com.chromora.app.data.Purity.NSFW) runCatching { SecureKeyStore(context).readVerified() != null }.getOrDefault(false) else false
        require(MediaPolicy.mayDownload(detail.wallpaper.purity, allowed = true, authenticated = authenticated)) { "This image is protected or requires a verified account." }
        val url = URL(detail.originalUrl ?: throw IOException("Original image unavailable"))
        require(url.protocol == "https" && url.host.equals("w.wallhaven.cc", true) && url.port == -1 && url.userInfo == null) { "Unsupported image source" }
        val mime = detail.mime
        require(mime == "image/jpeg" || mime == "image/png") { "Only JPEG and PNG images are supported." }
        require(Regex("[a-zA-Z0-9]{6}").matches(detail.wallpaper.id))
        val extension = if (mime == "image/png") "png" else "jpg"
        val name = "chromora-${detail.wallpaper.id}.$extension"
        val resolver = context.contentResolver
        val customTree = SettingsRepository(context).settings.first().downloadFolderUri?.let(Uri::parse)
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val relativePath = "${Environment.DIRECTORY_PICTURES}/Chromora/"
        val existing = if (customTree != null) findTreeFile(customTree, name) else resolver.query(collection, arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.DISPLAY_NAME}=? AND ${MediaStore.Images.Media.RELATIVE_PATH}=? AND ${MediaStore.Images.Media.IS_PENDING}=0",
            arrayOf(name, relativePath), null)?.use { cursor ->
                if (cursor.moveToFirst()) android.content.ContentUris.withAppendedId(collection, cursor.getLong(0)) else null
            }
        if (existing != null) return@withContext existing
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = false
        }
        var outputUri: Uri? = null
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Image download failed (${connection.responseCode})")
            val length = connection.contentLengthLong
            val uri = if (customTree != null) {
                val treeId = DocumentsContract.getTreeDocumentId(customTree)
                val parent = DocumentsContract.buildDocumentUriUsingTree(customTree, treeId)
                DocumentsContract.createDocument(resolver, parent, mime, name) ?: throw IOException("Could not create image in the selected folder")
            } else {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.DESCRIPTION, "Chromora|purity=${detail.wallpaper.purity.name.lowercase()}")
                    put(MediaStore.Images.Media.RELATIVE_PATH, relativePath); put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                resolver.insert(collection, values) ?: throw IOException("Could not create image file")
            }
            outputUri = uri
            connection.inputStream.use { input ->
                val target = resolver.openOutputStream(uri) ?: throw IOException("Could not write image")
                target.use { output ->
                    val buffer = ByteArray(64 * 1024); var written = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer); if (count < 0) break
                        output.write(buffer, 0, count); written += count
                        onProgress(if (length > 0) ((written * 100 / length).coerceIn(0, 100)).toInt() else null)
                    }
                    if (written == 0L || (length > 0 && written != length)) throw IOException("Incomplete image download")
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val savedInput = resolver.openInputStream(uri) ?: throw IOException("Could not read image")
            savedInput.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outMimeType != mime) throw IOException("Downloaded image is invalid")
            currentCoroutineContext().ensureActive()
            if (detail.wallpaper.purity == com.chromora.app.data.Purity.NSFW && runCatching { SecureKeyStore(context).readVerified() == null }.getOrDefault(true))
                throw IOException("A verified account is required to finish this download")
            if (customTree != null) {
                context.getSharedPreferences("chromora_download_metadata", Context.MODE_PRIVATE).edit()
                    .putString(uri.toString(), detail.wallpaper.purity.name).apply()
            } else if (resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) != 1) {
                throw IOException("Could not finish saving image")
            }
            outputUri = null
            uri
        } finally {
            connection.disconnect()
            outputUri?.let { resolver.delete(it, null, null) }
        }
    }

    private fun findTreeFile(tree: Uri, name: String): Uri? {
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId)
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return context.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) if (cursor.getString(nameColumn) == name)
                return@use DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(idColumn))
            null
        }
    }
}



