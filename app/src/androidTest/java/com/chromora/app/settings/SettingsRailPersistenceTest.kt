package com.chromora.app.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    @Test fun chosenDownloadFolderAndSetupStateSurviveReopening() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("download-folder-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            assertFalse(repo.settings.first().downloadFolderSetupComplete)
            repo.setDownloadFolder("content://example/tree/wallpapers")
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertEquals("content://example/tree/wallpapers", reopened.settings.first().downloadFolderUri)
                assertTrue(reopened.settings.first().downloadFolderSetupComplete)
            } finally { reopenedJob.cancelAndJoin() }
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun dockStyleDefaultsToGlassAndPersists() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("dock-glass-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file }))
            assertEquals("Glass", repo.settings.first().dockGlassStyle)
            assertEquals(30, repo.settings.first().dockFrost)
            assertEquals(50, repo.settings.first().dockRefraction)
            assertEquals(60, repo.settings.first().dockTint)
            repo.setDockFrost(35)
            repo.setDockRefraction(75)
            repo.setDockTint(0)
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertEquals(35, reopened.settings.first().dockFrost)
                assertEquals(75, reopened.settings.first().dockRefraction)
                assertEquals(0, reopened.settings.first().dockTint)
                reopened.setDockGlassStyle("Solid")
                assertEquals("Solid", reopened.settings.first().dockGlassStyle)
                reopened.resetAppearance()
                assertEquals("Glass", reopened.settings.first().dockGlassStyle)
                assertEquals(30, reopened.settings.first().dockFrost)
                assertEquals(50, reopened.settings.first().dockRefraction)
                assertEquals(60, reopened.settings.first().dockTint)
            } finally { reopenedJob.cancelAndJoin() }
        } finally { job.cancelAndJoin(); file.delete() }
    }
    @Test fun olderFrostedPreferenceIsPreserved() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("dock-migration-", ".preferences_pb", context.cacheDir)
        file.delete()
        val job = SupervisorJob()
        try {
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO), produceFile = { file })
            store.edit { it[booleanPreferencesKey("dock_glass_frosted")] = true }
            val repo = SettingsRepository(store)
            assertEquals("Glass", repo.settings.first().dockGlassStyle)
            assertEquals(50, repo.settings.first().dockFrost)
            repo.setDockGlassStyle("Glass")
            assertEquals("Glass", repo.settings.first().dockGlassStyle)
            assertEquals(50, repo.settings.first().dockFrost)
        } finally { job.cancelAndJoin(); file.delete() }
    }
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
            repo.setWallpaperGuide("THIRDS", false)
            repo.setWallpaperGestureHint(false)
            assertTrue(repo.settings.first().experimentalRotation)
            job.cancelAndJoin()
            val reopenedJob = SupervisorJob()
            try {
                val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(reopenedJob + Dispatchers.IO), produceFile = { file }))
                assertTrue(reopened.settings.first().experimentalRotation)
                assertFalse("THIRDS" in reopened.settings.first().wallpaperGuides)
                assertTrue("SQUARE" in reopened.settings.first().wallpaperGuides)
                assertFalse(reopened.settings.first().wallpaperGestureHint)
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
