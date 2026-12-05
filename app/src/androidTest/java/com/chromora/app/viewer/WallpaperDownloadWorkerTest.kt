package com.chromora.app.viewer

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperDownloadWorkerTest {
    @Test fun unknownPurityIsRejectedBeforeDownload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val worker = TestListenableWorkerBuilder<WallpaperDownloadWorker>(context).setInputData(workDataOf(
            DOWNLOAD_ID to "abc123", "original_url" to "https://w.wallhaven.cc/full/ab/example.jpg", "mime" to "image/jpeg", "purity" to "unknown"
        )).build()
        assertEquals(ListenableWorker.Result.failure(), worker.doWork())
    }
}
