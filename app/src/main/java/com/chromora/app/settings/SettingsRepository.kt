package com.chromora.app.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.preferencesDataStore
import com.chromora.app.data.Filters
import com.chromora.app.data.allCompositionGuides
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore(name = "chromora_settings")
internal const val DEFAULT_DOCK_FROST = 30
internal val appLockTimeoutOptions = listOf(0, 1, 2, 5)
internal const val DEFAULT_DOCK_TINT = 60

internal fun decodeCustomPoints(value: String?): List<Int> {
    if (value == null) return emptyList()
    val points = value.split(",").map { it.toIntOrNull() ?: return emptyList() }
    return points.takeIf { it.size in 1..3 && it.all { hue -> hue in 0..359 } } ?: emptyList()
}

data class AppSettings(
    val appearance: String = "System", val palette: String = "System", val columns: Int = 2,
    val corners: Int = 16, val spacing: Int = 10, val crop: Boolean = true,
    val fontScale: Int = 100, val motion: String = "Standard", val customHue: Int = 260,
    val customPoints: List<Int> = emptyList(),
    val gradientPoints: List<ThemePoint> = emptyList(),
    val customThemeStyle: CustomThemeStyle = CustomThemeStyle(),
    val blurSketchy: Boolean = true, val blurNsfw: Boolean = true, val blurUnknown: Boolean = true, val showPurityBadges: Boolean = true,
    val defaultFilters: Filters = Filters(), val filterPresets: List<FilterPreset> = emptyList(),
    val preloadMode: String = "Wi-Fi only", val experimentalRotation: Boolean = false,
    val wallpaperGuides: Set<String> = allCompositionGuides, val wallpaperGestureHint: Boolean = true,
    val iconPackUnlocked: Boolean = false, val selectedAppIcon: Int = 0, val appLockEnabled: Boolean = false, val appLockTimeoutMinutes: Int = 0,
    val downloadFolderUri: String? = null, val downloadFolderSetupComplete: Boolean = false,
    val dockOrbLeading: Boolean = false, val dockGlassStyle: String = "Glass", val dockFrost: Int = DEFAULT_DOCK_FROST, val dockRefraction: Int = 50, val dockTint: Int = DEFAULT_DOCK_TINT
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
    private val dockOrbLeading = booleanPreferencesKey("dock_orb_leading")
    private val dockGlassFrosted = booleanPreferencesKey("dock_glass_frosted")
    private val dockGlassStyle = stringPreferencesKey("dock_glass_style")
    private val dockFrost = intPreferencesKey("dock_frost")
    private val dockRefraction = intPreferencesKey("dock_refraction")
    private val dockTint = intPreferencesKey("dock_tint")
    private val filters = stringPreferencesKey("default_filters")
    private val filterPresets = stringPreferencesKey("filter_presets")
    private val customHue = intPreferencesKey("custom_hue")
    private val customPoints = stringPreferencesKey("custom_points")
    private val gradientPoints = stringPreferencesKey("gradient_points")
    private val customThemeStyle = stringPreferencesKey("custom_theme_style")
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
    private val wallpaperGuides = stringSetPreferencesKey("wallpaper_guides")
    private val wallpaperGestureHint = booleanPreferencesKey("wallpaper_gesture_hint")
    private val iconPackUnlocked = booleanPreferencesKey("custom_icon_pack_unlocked")
    private val selectedAppIcon = intPreferencesKey("selected_app_icon")
    private val appLockEnabled = booleanPreferencesKey("app_lock_enabled")
    private val appLockTimeout = intPreferencesKey("app_lock_timeout_minutes")
    private val downloadFolderUri = stringPreferencesKey("download_folder_tree_uri")
    private val downloadFolderSetupComplete = booleanPreferencesKey("download_folder_setup_complete")
    val settings = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { p ->
        val parsed = runCatching { p[filters]?.let { gson.fromJson(it, Filters::class.java) } }.getOrNull()?.takeIf { runCatching { it.validate() == null }.getOrDefault(false) } ?: Filters()
        val singleCustom = p[appearance] == "AMOLED" && p[palette] == "Custom"
        val savedHues = decodeCustomPoints(p[customPoints])
        val savedPoints = ThemePointsCodec.decodeStored(p[gradientPoints])
        val savedStyle = ThemeStyleCodec.decodeStored(p[customThemeStyle])
        AppSettings(
            appearance = p[appearance]?.takeIf { it in appearances } ?: "System",
            palette = p[palette]?.takeIf { it in palettes } ?: "System",
            columns = p[columns]?.takeIf { it in 2..5 } ?: 2,
            corners = p[corners]?.takeIf { it in listOf(0, 8, 16, 24) } ?: 16,
            spacing = p[spacing]?.takeIf { it in listOf(4, 10, 16) } ?: 10,
            crop = p[crop] ?: true,
            fontScale = p[fontScale]?.takeIf { it in fontScaleOptions } ?: 100,
            motion = p[motion]?.takeIf { it in listOf("Off", "Reduced", "Standard") } ?: "Standard",
            dockOrbLeading = p[dockOrbLeading] ?: false,
            dockGlassStyle = p[dockGlassStyle]?.takeIf { it in dockGlassStyles } ?: "Glass",
            dockFrost = p[dockFrost]?.coerceIn(0, 100) ?: if (p[dockGlassStyle] == "Frosted" || (p[dockGlassStyle] == null && p[dockGlassFrosted] == true)) 50 else DEFAULT_DOCK_FROST,
            dockRefraction = p[dockRefraction]?.coerceIn(0, 100) ?: 50,
            dockTint = p[dockTint]?.coerceIn(0, 100) ?: DEFAULT_DOCK_TINT,
            customHue = p[customHue]?.takeIf { it in 0..359 } ?: 260,
            customPoints = if (singleCustom) savedHues.take(1) else savedHues,
            gradientPoints = if (singleCustom) savedPoints.take(1) else savedPoints,
            customThemeStyle = if (singleCustom) savedStyle.copy(harmony = "Auto") else savedStyle,
            blurSketchy = p[blurSketchy] ?: true, blurNsfw = p[blurNsfw] ?: true, blurUnknown = p[blurUnknown] ?: true,
            showPurityBadges = p[purityBadges] ?: true,
            defaultFilters = parsed,
            filterPresets = decodeFilterPresets(p[filterPresets], gson),
            preloadMode = p[preloadMode]?.takeIf { it in preloadModes } ?: "Wi-Fi only",
            experimentalRotation = p[experimentalRotation] ?: false,
            wallpaperGuides = p[wallpaperGuides]?.intersect(allCompositionGuides) ?: allCompositionGuides,
            wallpaperGestureHint = p[wallpaperGestureHint] ?: true,
            iconPackUnlocked = p[iconPackUnlocked] ?: false,
            selectedAppIcon = p[selectedAppIcon]?.takeIf { it in appIconChoices } ?: 0,
            appLockEnabled = p[appLockEnabled] ?: false,
            appLockTimeoutMinutes = p[appLockTimeout]?.takeIf { it in appLockTimeoutOptions } ?: 0,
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
    suspend fun setWallpaperGuide(name: String, enabled: Boolean) {
        require(name in allCompositionGuides)
        store.edit { prefs ->
            val selected = prefs[wallpaperGuides]?.intersect(allCompositionGuides) ?: allCompositionGuides
            prefs[wallpaperGuides] = if (enabled) selected + name else selected - name
        }
    }
    suspend fun setWallpaperGestureHint(v: Boolean) { store.edit { it[wallpaperGestureHint] = v } }
    suspend fun unlockIconPack() { store.edit { it[iconPackUnlocked] = true } }
    suspend fun setSelectedAppIcon(v: Int) { require(v in appIconChoices); store.edit { it[selectedAppIcon] = v } }
    suspend fun setAppLockEnabled(v: Boolean) { store.edit { it[appLockEnabled] = v } }
    suspend fun setAppLockTimeout(v: Int) { require(v in appLockTimeoutOptions); store.edit { it[appLockTimeout] = v } }
    suspend fun setDownloadFolder(uri: String?) { store.edit { prefs ->
        if (uri == null) prefs.remove(downloadFolderUri) else prefs[downloadFolderUri] = uri
        prefs[downloadFolderSetupComplete] = true
    } }
    suspend fun resetPrivacy() { store.edit { it.remove(blurSketchy); it.remove(blurNsfw); it.remove(blurUnknown); it.remove(blurViewer); it.remove(purityBadges); it.remove(revealMode) } }
    private fun limitCustomToSingle(p: MutablePreferences) {
        val points = ThemePointsCodec.decodeStored(p[gradientPoints]).take(1)
        val hues = decodeCustomPoints(p[customPoints]).take(1)
        if (points.isNotEmpty()) p[gradientPoints] = ThemePointsCodec.encode(points).toString()
        if (hues.isNotEmpty()) p[customPoints] = hues.joinToString(",")
        p[customThemeStyle] = ThemeStyleCodec.encode(ThemeStyleCodec.decodeStored(p[customThemeStyle]).copy(harmony = "Auto")).toString()
    }
    suspend fun setAppearance(v: String) { require(v in appearances); store.edit { if (v == "AMOLED" && it[palette] == "Custom") limitCustomToSingle(it); it[appearance] = v } }
    suspend fun setPalette(v: String) { require(v in palettes); store.edit { if (v == "Custom" && it[appearance] == "AMOLED") limitCustomToSingle(it); it[palette] = v } }
    suspend fun setColumns(v: Int) { require(v in 2..5); store.edit { it[columns] = v } }
    suspend fun setCorners(v: Int) { require(v in listOf(0, 8, 16, 24)); store.edit { it[corners] = v } }
    suspend fun setSpacing(v: Int) { require(v in listOf(4, 10, 16)); store.edit { it[spacing] = v } }
    suspend fun setCrop(v: Boolean) { store.edit { it[crop] = v } }
    suspend fun setFontScale(v: Int) { require(v in fontScaleOptions); store.edit { it[fontScale] = v } }
    suspend fun setMotion(v: String) { require(v in listOf("Off", "Reduced", "Standard")); store.edit { it[motion] = v } }
    suspend fun setDockOrbLeading(v: Boolean) { store.edit { it[dockOrbLeading] = v } }
    suspend fun setDockGlassStyle(v: String) { require(v in dockGlassStyles); store.edit { if (it[dockFrost] == null && (it[dockGlassStyle] == "Frosted" || (it[dockGlassStyle] == null && it[dockGlassFrosted] == true))) it[dockFrost] = 50; it[dockGlassStyle] = v; it.remove(dockGlassFrosted) } }
    suspend fun setDockFrost(v: Int) { require(v in 0..100); store.edit { it[dockFrost] = v } }
    suspend fun setDockRefraction(v: Int) { require(v in 0..100); store.edit { it[dockRefraction] = v } }
    suspend fun setDockTint(v: Int) { require(v in 0..100); store.edit { it[dockTint] = v } }
    suspend fun setCustomHue(v: Int) { require(v in 0..359); store.edit { it[customHue] = v } }
    suspend fun setCustomPoints(v: List<Int>) { require(v.size in 1..3 && v.all { it in 0..359 }); store.edit { p -> p[customPoints] = (if (p[palette] == "Custom" && p[appearance] == "AMOLED") v.take(1) else v).joinToString(",") } }
    suspend fun setGradientPoints(v: List<ThemePoint>) { ThemePointsCodec.encode(v); store.edit { p ->
        val effective = if (p[palette] == "Custom" && p[appearance] == "AMOLED") v.take(1) else v
        p[gradientPoints] = ThemePointsCodec.encode(effective).toString(); p[customPoints] = effective.joinToString(",") { point -> point.hue.toString() }
    } }
    suspend fun setCustomThemeStyle(v: CustomThemeStyle) { ThemeStyleCodec.encode(v); store.edit { p ->
        p[customThemeStyle] = ThemeStyleCodec.encode(if (p[palette] == "Custom" && p[appearance] == "AMOLED") v.copy(harmony = "Auto") else v).toString()
    } }
    suspend fun applyCustomTheme(points: List<ThemePoint>, style: CustomThemeStyle, mode: String) {
        require(mode in appearances)
        ThemePointsCodec.encode(points)
        ThemeStyleCodec.encode(style)
        val effectivePoints = customPointsForMode(points, mode)
        val effectiveStyle = if (mode == "AMOLED") style.copy(harmony = "Auto") else style
        val encodedPoints = ThemePointsCodec.encode(effectivePoints).toString()
        val encodedStyle = ThemeStyleCodec.encode(effectiveStyle).toString()
        store.edit { it[gradientPoints] = encodedPoints; it[customPoints] = effectivePoints.joinToString(",") { point -> point.hue.toString() }; it[customThemeStyle] = encodedStyle; it[palette] = "Custom"; it[appearance] = mode }
    }
    suspend fun importTheme(v: ThemeBackup) {
        v.validate()
        store.edit {
            it[appearance] = v.appearance; it[palette] = v.palette; it[columns] = v.columns
            it[corners] = v.corners; it[spacing] = v.spacing; it[crop] = v.crop
            it[fontScale] = v.fontScale; it[motion] = v.motion; it[customHue] = v.customHue
            it[dockGlassStyle] = v.dockGlassStyle; it[dockFrost] = v.dockFrost; it[dockRefraction] = v.dockRefraction; it[dockTint] = v.dockTint; it.remove(dockGlassFrosted)
            if (v.customPoints.isEmpty()) it.remove(customPoints) else it[customPoints] = v.customPoints.joinToString(",")
            if (v.gradientPoints.isEmpty()) it.remove(gradientPoints) else it[gradientPoints] = ThemePointsCodec.encode(v.gradientPoints).toString()
            it[customThemeStyle] = ThemeStyleCodec.encode(v.customThemeStyle).toString()
            if (v.appearance == "AMOLED" && v.palette == "Custom") limitCustomToSingle(it)
            it.remove(surfaceTone); it.remove(elevation)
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
    suspend fun resetAppearance() { store.edit { it.remove(appearance); it.remove(palette); it.remove(columns); it.remove(corners); it.remove(spacing); it.remove(crop); it.remove(fontScale); it.remove(motion); it.remove(customHue); it.remove(customPoints); it.remove(gradientPoints); it.remove(customThemeStyle); it.remove(surfaceTone); it.remove(elevation); it.remove(dockGlassStyle); it.remove(dockGlassFrosted); it.remove(dockFrost); it.remove(dockRefraction); it.remove(dockTint) } }
    companion object {
        val fontScaleOptions = (90..120 step 5).toList()
        val appIconChoices = listOf(0, 1, 2, 3, 7, 8, 10, 11, 12, 13, 14)
        val preloadModes = listOf("Wi-Fi only", "Any network", "Off")
        val appearances = listOf("System", "Light", "Dark", "AMOLED")
        val dockGlassStyles = listOf("Glass", "Solid")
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





