package com.chromora.app.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.chromora.app.saved.SavedRepository
import com.chromora.app.data.Filters
import kotlinx.coroutines.CompletableDeferred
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
    @Test fun fivePercentTextSizePersists() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("text-size-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            repo.setFontScale(105)
            assertEquals(105, repo.settings.first().fontScale)
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertEquals(105, reopened.settings.first().fontScale)
            } finally { reopenedJob.cancelAndJoin() }
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun amoledCustomThemeAlwaysUsesOnePoint() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("amoled-points-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            val points = listOf(ThemePoint(10, 60, 75, 20, 25), ThemePoint(120, 70, 80, 80, 30), ThemePoint(240, 50, 90, 50, 80))
            val style = CustomThemeStyle(harmony = "Triadic")
            repo.applyCustomTheme(points, style, "AMOLED")
            assertEquals(points.take(1), repo.settings.first().gradientPoints)
            assertEquals("Auto", repo.settings.first().customThemeStyle.harmony)
            repo.applyCustomTheme(points, style, "Dark")
            repo.setAppearance("AMOLED")
            assertEquals(points.take(1), repo.settings.first().gradientPoints)
            val oldTheme = ThemeBackup.fromSettings(AppSettings(appearance = "AMOLED", palette = "Custom", gradientPoints = points, customPoints = points.map { it.hue }, customThemeStyle = style))
            repo.importTheme(oldTheme)
            assertEquals(points.take(1), repo.settings.first().gradientPoints)
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun customThemeAndModeApplyTogether() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("custom-theme-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            val points = listOf(ThemePoint(10, 60, 75, 20, 25, wheelAngle = 0))
            val style = CustomThemeStyle(texture = "Grain", textureAmount = 25)
            repo.applyCustomTheme(points, style, "Dark")
            val saved = repo.settings.first()
            assertEquals("Custom", saved.palette)
            assertEquals("Dark", saved.appearance)
            assertEquals(points, saved.gradientPoints)
            assertEquals(style, saved.customThemeStyle)
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun searchDefaultsSaveValidatedFiltersAndReportFailure() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("search-defaults-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        val viewModels = ViewModelStore()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            val model = SettingsViewModel(repo, ImageCacheSettings(context), SavedRepository(context), context)
            viewModels.put("settings", model)
            val selected = Filters(anime = false, sorting = "views", ratios = "16x9")
            val saved = CompletableDeferred<Boolean>()
            model.saveSearchDefaults(selected) { saved.complete(it) }
            assertTrue(withTimeout(5000) { saved.await() })
            assertEquals(selected, repo.settings.first().defaultFilters)
            val failed = CompletableDeferred<Boolean>()
            model.saveSearchDefaults(Filters(general = false, anime = false, people = false)) { failed.complete(it) }
            assertFalse(withTimeout(5000) { failed.await() })
            assertEquals(selected, repo.settings.first().defaultFilters)
        } finally { viewModels.clear(); job.cancelAndJoin(); file.delete() }
    }
    @Test fun experimentalRotationDefaultsOffAndPersists() = runBlocking {
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("rotation-test-", ".preferences_pb", directory)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            assertFalse(repo.settings.first().experimentalRotation)
            repo.setExperimentalRotation(true)
            assertTrue(repo.settings.first().experimentalRotation)
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertTrue(reopened.settings.first().experimentalRotation)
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
