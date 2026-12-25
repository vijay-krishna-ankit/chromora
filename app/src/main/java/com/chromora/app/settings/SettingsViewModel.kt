package com.chromora.app.settings

import android.content.Context
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import java.io.ByteArrayOutputStream
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.chromora.app.data.Filters
import com.chromora.app.saved.SavedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repo: SettingsRepository, private val imageCache: ImageCacheSettings, private val savedRepository: SavedRepository, @param:ApplicationContext private val context: Context) : ViewModel() {
    val settings = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    private val initialSettingsState = MutableStateFlow<AppSettings?>(null)
    val initialSettings = initialSettingsState.asStateFlow()
    private val messageState = MutableStateFlow<String?>(null)
    val message = messageState.asStateFlow()
    val cacheLimit = imageCache.selectedLimit
    private val cacheUsageState = MutableStateFlow<Pair<Long, Long>?>(null)
    val cacheUsage = cacheUsageState.asStateFlow()
    private val cacheRestartPromptState = MutableStateFlow(false)
    val cacheRestartPrompt = cacheRestartPromptState.asStateFlow()
    private val huePreviewState = MutableStateFlow<Int?>(null)
    val huePreview = huePreviewState.asStateFlow()
    private val dockFrostPreviewState = MutableStateFlow<Int?>(null)
    val dockFrostPreview = dockFrostPreviewState.asStateFlow()
    private val dockTintPreviewState = MutableStateFlow<Int?>(null)
    val dockTintPreview = dockTintPreviewState.asStateFlow()
    private val dockRefractionPreviewState = MutableStateFlow<Int?>(null)
    val dockRefractionPreview = dockRefractionPreviewState.asStateFlow()
    private val gradientPreviewState = MutableStateFlow<List<ThemePoint>?>(null)
    val gradientPreview = gradientPreviewState.asStateFlow()
    private val stylePreviewState = MutableStateFlow<CustomThemeStyle?>(null)
    val stylePreview = stylePreviewState.asStateFlow()
    private val styleSaveMutex = kotlinx.coroutines.sync.Mutex()
    private val gradientSaveMutex = kotlinx.coroutines.sync.Mutex()
    init {
        viewModelScope.launch {
            try {
                val initial = repo.settings.first()
                initialSettingsState.value = initial
                syncLauncherIcon(initial.selectedAppIcon)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { initialSettingsState.value = AppSettings(); messageState.value = "Could not update the launcher icon state." }
        }
    }
    private fun save(action: suspend () -> Unit) { viewModelScope.launch { try { action(); messageState.value = null } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not save this setting. Please try again." } } }
    fun blurSketchy(v: Boolean) = save { repo.setBlurSketchy(v) }
    fun blurNsfw(v: Boolean) = save { repo.setBlurNsfw(v) }
    fun blurUnknown(v: Boolean) = save { repo.setBlurUnknown(v) }
    fun purityBadges(v: Boolean) = save { repo.setPurityBadges(v) }
    fun preloadMode(v: String) = save { repo.setPreloadMode(v) }
    fun experimentalRotation(v: Boolean) = save { repo.setExperimentalRotation(v) }
    fun downloadFolder(uri: String?) = save { repo.setDownloadFolder(uri) }
    fun unlockIconPack() = save { repo.unlockIconPack() }
    fun selectAppIcon(v: Int) {
        if (v !in SettingsRepository.appIconChoices) return
        viewModelScope.launch {
            try {
                syncLauncherIcon(v)
                repo.setSelectedAppIcon(v)
                messageState.value = null
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { messageState.value = "Could not change the app icon. Please try again." }
        }
    }
    private fun syncLauncherIcon(selected: Int) {
        val packageManager = context.packageManager
        val selectedComponent = ComponentName(context, launcherAliasName(selected))
        val aliases = SettingsRepository.appIconChoices.map { icon ->
            ComponentName(context, launcherAliasName(icon)) to
                if (icon == selected) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(aliases.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            aliases.filter { it.first != selectedComponent }.forEach { (component, state) ->
                packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
            packageManager.setComponentEnabledSetting(
                selectedComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
    private fun launcherAliasName(icon: Int): String = if (icon == 0) "${context.packageName}.LauncherIconDefault" else "${context.packageName}.LauncherIcon$icon"
    fun cacheLimit(v: Int) {
        if (v == imageCache.selectedLimit.value) return
        save {
            val activeLimit = withContext(Dispatchers.IO) { imageCache.setLimit(v); imageCache.usage()?.second }
            refreshCacheUsage()
            cacheRestartPromptState.value = activeLimit != v * CACHE_MEGABYTE
        }
    }
    fun requestCacheRestart() { cacheRestartPromptState.value = true }
    fun dismissCacheRestart() { cacheRestartPromptState.value = false }
    fun restartFailed() { cacheRestartPromptState.value = false; messageState.value = "Could not restart Chromora. Close the app and reopen it to apply the limit." }
    fun refreshCacheUsage() { viewModelScope.launch { cacheUsageState.value = withContext(Dispatchers.IO) { runCatching { imageCache.usage() }.getOrNull() } } }
    fun resetPrivacy() = save { repo.resetPrivacy() }
    fun appearance(v: String) = save { repo.setAppearance(v) }
    fun palette(v: String) = save { repo.setPalette(v) }
    fun columns(v: Int) = save { repo.setColumns(v) }
    fun corners(v: Int) = save { repo.setCorners(v) }
    fun spacing(v: Int) = save { repo.setSpacing(v) }
    fun crop(v: Boolean) = save { repo.setCrop(v) }
    fun fontScale(v: Int) = save { repo.setFontScale(v) }
    fun motion(v: String) = save { repo.setMotion(v) }
    fun dockOrbLeading(v: Boolean) = save { repo.setDockOrbLeading(v) }
    fun dockGlassStyle(v: String) = save { repo.setDockGlassStyle(v) }
    fun previewDockTint(v: Int?) { dockTintPreviewState.value = v }
    fun dockTint(v: Int) = save { try { repo.setDockTint(v); settings.first { it.dockTint == v } } finally { if (dockTintPreviewState.value == v) dockTintPreviewState.value = null } }
    fun previewDockFrost(v: Int?) { dockFrostPreviewState.value = v }
    fun previewDockRefraction(v: Int?) { dockRefractionPreviewState.value = v }
    fun dockFrost(v: Int) = save { try { repo.setDockFrost(v); settings.first { it.dockFrost == v } } finally { if (dockFrostPreviewState.value == v) dockFrostPreviewState.value = null } }
    fun dockRefraction(v: Int) = save { try { repo.setDockRefraction(v); settings.first { it.dockRefraction == v } } finally { if (dockRefractionPreviewState.value == v) dockRefractionPreviewState.value = null } }
    fun previewCustomHue(v: Int) { huePreviewState.value = v.coerceIn(0, 359) }
    fun clearHuePreview() { huePreviewState.value = null }
    fun customHue(v: Int) {
        val hue = v.coerceIn(0, 359)
        huePreviewState.value = hue
        viewModelScope.launch {
            try {
                repo.setCustomHue(hue)
                settings.first { it.customHue == hue }
                if (huePreviewState.value == hue) huePreviewState.value = null
                messageState.value = null
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (huePreviewState.value == hue) huePreviewState.value = null
                messageState.value = "Could not save this setting. Please try again."
            }
        }
    }
    fun customPoints(v: List<Int>) = save { repo.setCustomPoints(v) }
    fun previewGradient(v: List<ThemePoint>) { gradientPreviewState.value = v }
    fun clearGradientPreview() { gradientPreviewState.value = null }
    fun previewThemeStyle(v: CustomThemeStyle) { stylePreviewState.value = v }
    fun clearThemeStylePreview() { stylePreviewState.value = null }
    fun saveThemeStyle(v: CustomThemeStyle) {
        stylePreviewState.value = v
        viewModelScope.launch {
            styleSaveMutex.lock()
            try {
                repo.setCustomThemeStyle(v)
                settings.first { it.customThemeStyle == v || (it.palette == "Custom" && it.appearance == "AMOLED" && it.customThemeStyle == v.copy(harmony = "Auto")) }
                if (stylePreviewState.value == v) stylePreviewState.value = null
                messageState.value = null
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { if (stylePreviewState.value == v) stylePreviewState.value = null; messageState.value = "Could not save this setting. Please try again." }
            finally { styleSaveMutex.unlock() }
        }
    }
    fun applyCustomTheme(points: List<ThemePoint>, style: CustomThemeStyle, appearance: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try { repo.applyCustomTheme(points, style, appearance); messageState.value = null; onComplete(true) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { messageState.value = "Could not save this theme. Please try again."; onComplete(false) }
        }
    }
    fun saveGradient(v: List<ThemePoint>) {
        gradientPreviewState.value = v
        viewModelScope.launch {
            gradientSaveMutex.lock()
            try {
                repo.setGradientPoints(v)
                settings.first { it.gradientPoints == v || (it.palette == "Custom" && it.appearance == "AMOLED" && it.gradientPoints == v.take(1)) }
                if (gradientPreviewState.value == v) gradientPreviewState.value = null
                messageState.value = null
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (gradientPreviewState.value == v) gradientPreviewState.value = null
                messageState.value = "Could not save this setting. Please try again."
            } finally { gradientSaveMutex.unlock() }
        }
    }
    fun defaultFilters(v: Filters) = save { repo.setDefaultFilters(v) }
    fun saveSearchDefaults(v: Filters, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repo.setDefaultFilters(v)
                messageState.value = null
                onComplete(true)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { onComplete(false) }
        }
    }
    fun saveFilterPreset(name: String, value: Filters) = save { repo.saveFilterPreset(name, value) }
    fun deleteFilterPreset(name: String) = save { repo.deleteFilterPreset(name) }
    fun resetAppearance() = save { repo.resetAppearance() }
    fun setAppLock(enabled: Boolean, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repo.setAppLockEnabled(enabled)
                settings.first { it.appLockEnabled == enabled }
                messageState.value = null
                onComplete(true)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { messageState.value = "Could not save the app lock setting."; onComplete(false) }
        }
    }
    fun exportTheme(uri: Uri) { viewModelScope.launch {
        try {
            require(uri.scheme == "content")
            val snapshot = repo.settings.first()
            val json = ThemeBackupCodec.encode(ThemeBackup.fromSettings(snapshot))
            withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open document")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            messageState.value = "Theme exported."
        } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not export the theme." }
    } }
    fun importTheme(uri: Uri) { viewModelScope.launch {
        try {
            require(uri.scheme == "content")
            val json = withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open document")
                stream.use { input ->
                    val buffer = ByteArray(4096); val result = ByteArrayOutputStream()
                    while (true) {
                        val count = input.read(buffer); if (count < 0) break
                        require(result.size() + count <= 65536)
                        result.write(buffer, 0, count)
                    }
                    result.toString("UTF-8")
                }
            }
            repo.importTheme(ThemeBackupCodec.decode(json))
            messageState.value = "Theme imported."
        } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not import this theme. Check that it is a valid Chromora theme file." }
    } }
    fun exportUserData(uri: Uri) { viewModelScope.launch {
        try {
            require(uri.scheme == "content")
            val snapshot = repo.settings.first()
            val json = UserDataBackupCodec.encode(UserDataBackup(favorites = savedRepository.favoriteSnapshot(), defaultFilters = snapshot.defaultFilters, filterPresets = snapshot.filterPresets))
            withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open document")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            messageState.value = "Likes and filters exported. API key and downloads were not included."
        } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not export Likes and filters." }
    } }
    fun importUserData(uri: Uri) { viewModelScope.launch {
        try {
            require(uri.scheme == "content")
            val json = withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open document")
                stream.use { input ->
                    val buffer = ByteArray(8192); val result = ByteArrayOutputStream()
                    while (true) { val count = input.read(buffer); if (count < 0) break; require(result.size() + count <= UserDataBackup.MAX_BYTES); result.write(buffer, 0, count) }
                    result.toString("UTF-8")
                }
            }
            val backup = UserDataBackupCodec.decode(json)
            savedRepository.importFavorites(backup.favorites)
            repo.importUserFilters(backup.defaultFilters, backup.filterPresets)
            messageState.value = "Likes merged; default filters and presets restored. API key and downloads were untouched."
        } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not import this file. Choose a valid Chromora backup." }
    } }
    fun clearCache() { viewModelScope.launch { try {
        withContext(Dispatchers.IO) { val loader = SingletonImageLoader.get(context); loader.memoryCache?.clear(); loader.diskCache?.clear() }
        refreshCacheUsage()
        messageState.value = "Image cache cleared. Downloads were not affected."
    } catch (e: CancellationException) { throw e } catch (_: Exception) { messageState.value = "Could not clear the image cache." } } }
}





