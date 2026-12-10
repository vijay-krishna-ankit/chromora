package com.chromora.app.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.chromora.app.saved.SavedRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsRailPersistenceTest {
    @Test fun experimentalRotationDefaultsOffAndPersists() = runBlocking {
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("rotation-test-", ".preferences_pb", directory)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            assertFalse(repo.settings.first().experimentalRotation)
            assertFalse(repo.settings.first().experimentalPrivacyDisplay)
            repo.setExperimentalRotation(true)
            repo.setExperimentalPrivacyDisplay(true)
            assertTrue(repo.settings.first().experimentalRotation)
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertTrue(reopened.settings.first().experimentalRotation)
                assertTrue(reopened.settings.first().experimentalPrivacyDisplay)
            } finally { reopenedJob.cancelAndJoin() }
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun huePreviewDoesNotWriteUntilCommitted() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("hue-preview-test-", ".preferences_pb", context.cacheDir)
        file.delete()
        val dataJob = SupervisorJob()
        val viewModels = ViewModelStore()
        try {
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(dataJob + Dispatchers.IO), produceFile = { file })
            val repo = SettingsRepository(store)
            val model = SettingsViewModel(repo, ImageCacheSettings(context), SavedRepository(context), context)
            viewModels.put("settings", model)
            model.previewCustomHue(120)
            assertEquals(120, model.huePreview.value)
            assertEquals(260, repo.settings.first().customHue)
            model.customHue(120)
            withTimeout(5000) {
                model.settings.first { it.customHue == 120 }
                model.huePreview.first { it == null }
            }
            assertEquals(120, repo.settings.first().customHue)
        } finally { viewModels.clear(); dataJob.cancelAndJoin(); file.delete() }
    }

}
