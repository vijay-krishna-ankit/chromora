package com.chromora.app.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.preferencesDataStore
import com.chromora.app.data.Filters
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore(name = "chromora_settings")

data class AppSettings(
    val appearance: String = "System", val palette: String = "System", val columns: Int = 2,
    val corners: Int = 16, val spacing: Int = 10, val crop: Boolean = true,
    val fontScale: Int = 100, val motion: String = "Standard", val customHue: Int = 260, val surfaceTone: String = "Default", val elevation: Int = 0,
    val blurSketchy: Boolean = true, val blurNsfw: Boolean = true, val blurUnknown: Boolean = true, val showPurityBadges: Boolean = true,
    val defaultFilters: Filters = Filters(), val filterPresets: List<FilterPreset> = emptyList(),
    val preloadMode: String = "Wi-Fi only", val experimentalRotation: Boolean = false, val experimentalPrivacyDisplay: Boolean = false,
    val iconPackUnlocked: Boolean = false, val selectedAppIcon: Int = 0, val appLockEnabled: Boolean = false,
    val downloadFolderUri: String? = null, val downloadFolderSetupComplete: Boolean = false
)
data class FilterPreset(val name: String, val filters: Filters)

@Singleton
class SettingsRepository internal constructor(private val store: DataStore<Preferences>) {
    @Inject constructor(@ApplicationContext context: Context) : this(context.settingsStore)
    private val gson = Gson()
    private val appearance = stringPreferencesKey("appearance")
    private val palette = stringPreferencesKey("palette")
    private val columns = intPreferencesKey("columns")
    private val corners = intPreferencesKey("corners")
    private val spacing = intPreferencesKey("spacing")
    private val crop = booleanPreferencesKey("crop")
    private val fontScale = intPreferencesKey("font_scale")
    private val motion = stringPreferencesKey("motion")
    private val filters = stringPreferencesKey("default_filters")
    private val filterPresets = stringPreferencesKey("filter_presets")
    private val customHue = intPreferencesKey("custom_hue")
    private val surfaceTone = stringPreferencesKey("surface_tone")
    private val elevation = intPreferencesKey("tile_elevation")
    private val blurSketchy = booleanPreferencesKey("blur_sketchy")
    private val blurNsfw = booleanPreferencesKey("blur_nsfw")
    private val blurUnknown = booleanPreferencesKey("blur_unknown")
    private val blurViewer = booleanPreferencesKey("blur_viewer")
    private val revealMode = stringPreferencesKey("reveal_mode")
    private val purityBadges = booleanPreferencesKey("purity_badges")
    private val preloadMode = stringPreferencesKey("preload_mode")
    private val experimentalRotation = booleanPreferencesKey("experimental_wallpaper_rotation")
    private val experimentalPrivacyDisplay = booleanPreferencesKey("experimental_privacy_display")
    private val iconPackUnlocked = booleanPreferencesKey("custom_icon_pack_unlocked")
    private val selectedAppIcon = intPreferencesKey("selected_app_icon")
    private val appLockEnabled = booleanPreferencesKey("app_lock_enabled")
    private val downloadFolderUri = stringPreferencesKey("download_folder_tree_uri")
    private val downloadFolderSetupComplete = booleanPreferencesKey("download_folder_setup_complete")
    val settings = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { p ->
        val parsed = runCatching { p[filters]?.let { gson.fromJson(it, Filters::class.java) } }.getOrNull()?.takeIf { runCatching { it.validate() == null }.getOrDefault(false) } ?: Filters()
        AppSettings(
            appearance = p[appearance]?.takeIf { it in appearances } ?: "System",
            palette = p[palette]?.takeIf { it in palettes } ?: "System",
            columns = p[columns]?.takeIf { it in 2..5 } ?: 2,
            corners = p[corners]?.takeIf { it in listOf(0, 8, 16, 24) } ?: 16,
            spacing = p[spacing]?.takeIf { it in listOf(4, 10, 16) } ?: 10,
            crop = p[crop] ?: true,
            fontScale = p[fontScale]?.takeIf { it in listOf(90, 100, 110, 120) } ?: 100,
            motion = p[motion]?.takeIf { it in listOf("Off", "Reduced", "Standard") } ?: "Standard",
            customHue = p[customHue]?.takeIf { it in 0..359 } ?: 260,
            surfaceTone = p[surfaceTone]?.takeIf { it in surfaceTones } ?: "Default",
            elevation = p[elevation]?.takeIf { it in listOf(0, 2, 4, 8) } ?: 0,
            blurSketchy = p[blurSketchy] ?: true, blurNsfw = p[blurNsfw] ?: true, blurUnknown = p[blurUnknown] ?: true,
            showPurityBadges = p[purityBadges] ?: true,
            defaultFilters = parsed,
            filterPresets = decodeFilterPresets(p[filterPresets], gson),
            preloadMode = p[preloadMode]?.takeIf { it in preloadModes } ?: "Wi-Fi only",
            experimentalRotation = p[experimentalRotation] ?: false,
            experimentalPrivacyDisplay = p[experimentalPrivacyDisplay] ?: false,
            iconPackUnlocked = p[iconPackUnlocked] ?: false,
            selectedAppIcon = p[selectedAppIcon]?.takeIf { it in appIconChoices } ?: 0,
            appLockEnabled = p[appLockEnabled] ?: false,
            downloadFolderUri = p[downloadFolderUri],
            downloadFolderSetupComplete = p[downloadFolderSetupComplete] ?: false
        )
    }
    suspend fun setBlurSketchy(v: Boolean) { store.edit { it[blurSketchy] = v } }
    suspend fun setBlurNsfw(v: Boolean) { store.edit { it[blurNsfw] = v } }
    suspend fun setBlurUnknown(v: Boolean) { store.edit { it[blurUnknown] = v } }
    suspend fun setPurityBadges(v: Boolean) { store.edit { it[purityBadges] = v } }
    suspend fun setPreloadMode(v: String) { require(v in preloadModes); store.edit { it[preloadMode] = v } }
    suspend fun setExperimentalRotation(v: Boolean) { store.edit { it[experimentalRotation] = v } }
    suspend fun setExperimentalPrivacyDisplay(v: Boolean) { store.edit { it[experimentalPrivacyDisplay] = v } }
    suspend fun unlockIconPack() { store.edit { it[iconPackUnlocked] = true } }
    suspend fun setSelectedAppIcon(v: Int) { require(v in appIconChoices); store.edit { it[selectedAppIcon] = v } }
    suspend fun setAppLockEnabled(v: Boolean) { store.edit { it[appLockEnabled] = v } }
    suspend fun setDownloadFolder(uri: String?) { store.edit { prefs ->
        if (uri == null) prefs.remove(downloadFolderUri) else prefs[downloadFolderUri] = uri
        prefs[downloadFolderSetupComplete] = true
    } }
    suspend fun resetPrivacy() { store.edit { it.remove(blurSketchy); it.remove(blurNsfw); it.remove(blurUnknown); it.remove(blurViewer); it.remove(purityBadges); it.remove(revealMode) } }
    suspend fun setAppearance(v: String) { require(v in appearances); store.edit { it[appearance] = v } }
    suspend fun setPalette(v: String) { require(v in palettes); store.edit { it[palette] = v } }
    suspend fun setColumns(v: Int) { require(v in 2..5); store.edit { it[columns] = v } }
    suspend fun setCorners(v: Int) { require(v in listOf(0, 8, 16, 24)); store.edit { it[corners] = v } }
    suspend fun setSpacing(v: Int) { require(v in listOf(4, 10, 16)); store.edit { it[spacing] = v } }
    suspend fun setCrop(v: Boolean) { store.edit { it[crop] = v } }
    suspend fun setFontScale(v: Int) { require(v in listOf(90, 100, 110, 120)); store.edit { it[fontScale] = v } }
    suspend fun setMotion(v: String) { require(v in listOf("Off", "Reduced", "Standard")); store.edit { it[motion] = v } }
    suspend fun setCustomHue(v: Int) { require(v in 0..359); store.edit { it[customHue] = v } }
    suspend fun setSurfaceTone(v: String) { require(v in surfaceTones); store.edit { it[surfaceTone] = v } }
    suspend fun setElevation(v: Int) { require(v in listOf(0, 2, 4, 8)); store.edit { it[elevation] = v } }
    suspend fun importTheme(v: ThemeBackup) {
        v.validate()
        store.edit {
            it[appearance] = v.appearance; it[palette] = v.palette; it[columns] = v.columns
            it[corners] = v.corners; it[spacing] = v.spacing; it[crop] = v.crop
            it[fontScale] = v.fontScale; it[motion] = v.motion; it[customHue] = v.customHue
            it[surfaceTone] = v.surfaceTone; it[elevation] = v.elevation
        }
    }
    suspend fun clearNsfwDefault() {
        store.edit { prefs ->
            val current = runCatching { prefs[filters]?.let { gson.fromJson(it, Filters::class.java) } }.getOrNull()
            if (current != null && current.nsfw) prefs[filters] = gson.toJson(current.withoutNsfw())
        }
    }
    suspend fun setDefaultFilters(v: Filters) { require(v.validate() == null); store.edit { it[filters] = gson.toJson(v) } }
    suspend fun importUserFilters(defaults: Filters, presets: List<FilterPreset>) {
        require(defaults.validate() == null && presets.size <= 20 && presets.all { it.name.trim().length in 1..50 && it.filters.validate() == null })
        store.edit { it[filters] = gson.toJson(defaults); it[filterPresets] = gson.toJson(presets.map { preset -> preset.copy(name = preset.name.trim()) }) }
    }
    suspend fun saveFilterPreset(name: String, value: Filters) {
        val clean = name.trim(); require(clean.length in 1..50 && value.validate() == null)
        store.edit { prefs ->
            val existing = decodeFilterPresets(prefs[filterPresets], gson).filterNot { it.name.equals(clean, ignoreCase = true) }
            require(existing.size < 20)
            prefs[filterPresets] = gson.toJson(existing + FilterPreset(clean, value))
        }
    }
    suspend fun deleteFilterPreset(name: String) { store.edit { prefs -> prefs[filterPresets] = gson.toJson(decodeFilterPresets(prefs[filterPresets], gson).filterNot { it.name == name }) } }
    suspend fun resetAppearance() { store.edit { it.remove(appearance); it.remove(palette); it.remove(columns); it.remove(corners); it.remove(spacing); it.remove(crop); it.remove(fontScale); it.remove(motion); it.remove(customHue); it.remove(surfaceTone); it.remove(elevation) } }
    companion object {
        val appIconChoices = listOf(0, 1, 2, 3, 7, 8, 10)
        val preloadModes = listOf("Wi-Fi only", "Any network", "Off")
        val surfaceTones = listOf("Default", "Warm", "Cool")
        val appearances = listOf("System", "Light", "Dark", "AMOLED")
        val palettes = listOf("System", "Aurora", "Forest", "Ocean", "Sunset", "Midnight", "Minimal", "Monochrome", "Cyberpunk", "Custom")
    }
}

internal fun decodeFilterPresets(json: String?, gson: Gson = Gson()): List<FilterPreset> {
    if (json.isNullOrBlank() || json.length > 65536) return emptyList()
    return runCatching {
        val type = object : com.google.gson.reflect.TypeToken<List<FilterPreset>>() {}.type
        val presets: List<FilterPreset> = gson.fromJson(json, type)
        presets.filter { it.name.trim().length in 1..50 && it.filters.validate() == null }.take(20)
    }.getOrDefault(emptyList())
}





