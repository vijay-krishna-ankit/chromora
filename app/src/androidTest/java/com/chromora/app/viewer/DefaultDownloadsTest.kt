package com.chromora.app.viewer

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import com.chromora.app.data.Purity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.util.UUID

class DefaultDownloadsTest {
    @Test fun filenameRatingsAreLabeledAndDoNotOverwriteManualRatings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uri = android.net.Uri.parse("content://com.chromora.test/${UUID.randomUUID()}")
        val store = LocalDownloadRatings(context)
        try {
            assertTrue(store.setFilenameIfUnrated(uri, "abc123", Purity.SFW))
            assertEquals(Purity.SFW, store.get(uri, "chromora-abc123.jpg"))
            assertTrue(store.isFilenameMatch(uri, "chromora-abc123.jpg"))
            assertEquals(Purity.UNKNOWN, store.get(uri, "chromora-xyz987.jpg"))
            assertTrue(store.markFilenameMismatch(uri, "abc123"))
            assertEquals(Purity.UNKNOWN, store.get(uri, "chromora-abc123.jpg"))
            assertFalse(store.setFilenameIfUnrated(uri, "abc123", Purity.SFW))
            store.set(uri, Purity.SKETCHY, userAssigned = true)
            assertFalse(store.setFilenameIfUnrated(uri, "abc123", Purity.SFW))
            assertEquals(Purity.SKETCHY, store.get(uri, "chromora-abc123.jpg"))
        } finally { context.getSharedPreferences("chromora_download_metadata", 0).edit().remove(uri.toString()).commit() }
    }
    @Test fun verifiedRatingIsBoundToFileAndDoesNotOverwriteUserRating() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = requireNotNull(resolver.insert(collection, ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "rating-${UUID.randomUUID()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Chromora/")
        }))
        val store = LocalDownloadRatings(context)
        try {
            resolver.openOutputStream(uri, "wt")!!.use { it.write("first image".toByteArray()) }
            val digest = requireNotNull(resolver.openInputStream(uri)?.use { digestImage(it) })
            assertTrue(store.setVerifiedIfUnrated(uri, digest, Purity.SFW))
            assertEquals(Purity.SFW, store.get(uri))
            resolver.openOutputStream(uri, "wt")!!.use { it.write("different image".toByteArray()) }
            assertEquals(Purity.UNKNOWN, store.get(uri))
            store.set(uri, Purity.SKETCHY, userAssigned = true)
            assertFalse(store.setVerifiedIfUnrated(uri, digest, Purity.SFW))
            assertEquals(Purity.SKETCHY, store.get(uri))
        } finally {
            context.getSharedPreferences("chromora_download_metadata", 0).edit().remove(uri.toString()).commit()
            resolver.delete(uri, null, null)
        }
    }
    @Test fun localRatingSurvivesStoreRecreationAndTracksUserChoice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uri = android.net.Uri.parse("content://com.chromora.test/${UUID.randomUUID()}")
        LocalDownloadRatings(context).set(uri, Purity.SKETCHY)
        assertEquals(Purity.SKETCHY, LocalDownloadRatings(context).get(uri))
        assertFalse(LocalDownloadRatings(context).isUserAssigned(uri))
        LocalDownloadRatings(context).set(uri, Purity.NSFW, userAssigned = true)
        assertEquals(Purity.NSFW, LocalDownloadRatings(context).get(uri))
        assertTrue(LocalDownloadRatings(context).isUserAssigned(uri))
        context.getSharedPreferences("chromora_download_metadata", 0).edit().remove(uri.toString()).commit()
    }
    @Test fun existingDefaultFolderImagesAreListedWithSafeRatings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val name = "chromora-test-${UUID.randomUUID()}.jpg"
        val uri = requireNotNull(resolver.insert(collection, ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Chromora/")
        }))
        try {
            val image = readDefaultFolderImages(context).single { it.uri == uri }
            assertEquals(name, image.name)
            assertEquals(Purity.UNKNOWN, image.purity)
            assertTrue(image.mime.startsWith("image/"))
        } finally { resolver.delete(uri, null, null) }
    }
}
