package com.chromora.app.settings

import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ThemeBackup(
    val appearance: String, val palette: String, val columns: Int, val corners: Int,
    val spacing: Int, val crop: Boolean, val fontScale: Int, val motion: String,
    val customHue: Int, val customPoints: List<Int> = emptyList(),
    val gradientPoints: List<ThemePoint> = emptyList(), val customThemeStyle: CustomThemeStyle = CustomThemeStyle(),
    val dockGlassStyle: String = "Glass", val dockFrost: Int = DEFAULT_DOCK_FROST, val dockRefraction: Int = 50, val dockTint: Int = DEFAULT_DOCK_TINT
) {
    fun validate() {
        require(appearance in SettingsRepository.appearances && palette in SettingsRepository.palettes)
        require(columns in 2..5 && corners in listOf(0, 8, 16, 24) && spacing in listOf(4, 10, 16))
        require(fontScale in SettingsRepository.fontScaleOptions && motion in listOf("Off", "Reduced", "Standard"))
        require(customPoints.size <= 3 && customPoints.all { it in 0..359 })
        require(gradientPoints.size <= 3 && gradientPoints.all { it.valid() })
        require(customThemeStyle.valid())
        require(customHue in 0..359)
        require(dockGlassStyle in SettingsRepository.dockGlassStyles)
        require(dockFrost in 0..100 && dockRefraction in 0..100 && dockTint in 0..100)
    }
    companion object {
        fun fromSettings(s: AppSettings) = ThemeBackup(s.appearance, s.palette, s.columns, s.corners, s.spacing, s.crop, s.fontScale, s.motion, s.customHue, s.customPoints, s.gradientPoints, s.customThemeStyle, s.dockGlassStyle, s.dockFrost, s.dockRefraction, s.dockTint)
    }
}

object ThemeBackupCodec {
    fun encode(v: ThemeBackup): String {
        v.validate()
        return JsonObject().apply {
            addProperty("version", 3); addProperty("appearance", v.appearance); addProperty("palette", v.palette)
            addProperty("columns", v.columns); addProperty("corners", v.corners); addProperty("spacing", v.spacing)
            addProperty("crop", v.crop); addProperty("fontScale", v.fontScale); addProperty("motion", v.motion)
            addProperty("dockGlassStyle", v.dockGlassStyle)
            addProperty("dockFrost", v.dockFrost); addProperty("dockRefraction", v.dockRefraction); addProperty("dockTint", v.dockTint)
            // Retain the legacy field so older Chromora versions can read exports.
            addProperty("customHue", v.customHue); addProperty("surfaceTone", "Default"); addProperty("elevation", 0)
            add("customPoints", com.google.gson.JsonArray().apply { v.customPoints.forEach { add(it) } })
            add("gradientPoints", if (v.gradientPoints.isEmpty()) com.google.gson.JsonArray() else ThemePointsCodec.encode(v.gradientPoints))
            add("customThemeStyle", ThemeStyleCodec.encode(v.customThemeStyle))
        }.toString()
    }
    fun decode(json: String): ThemeBackup {
        require(json.length <= 65536)
        val root = JsonParser.parseString(json).asJsonObject
        fun string(name: String): String { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isString); return v.asString }
        fun number(name: String): Int { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isNumber && v.asString.matches(Regex("[0-9]{1,3}"))); return v.asInt }
        fun bool(name: String): Boolean { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isBoolean); return v.asBoolean }
        val version = number("version")
        require(version in 1..3)
        val points = root.get("customPoints")?.let { element ->
            require(element.isJsonArray && element.asJsonArray.size() <= 3)
            element.asJsonArray.map { item -> require(item.isJsonPrimitive && item.asJsonPrimitive.isNumber && item.asString.matches(Regex("[0-9]{1,3}"))); item.asInt }
        } ?: emptyList()
        val gradients = if (version == 1) emptyList() else {
            val array = root.get("gradientPoints")?.takeIf { it.isJsonArray }?.asJsonArray
            require(array != null)
            if (array.size() == 0) emptyList() else ThemePointsCodec.decode(array)
        }
        val style = if (version < 3) CustomThemeStyle() else ThemeStyleCodec.decode(root.get("customThemeStyle").asJsonObject)
        val oldDockStyle = if (root.has("dockGlassStyle")) string("dockGlassStyle") else "Glass"
        val dockStyle = if (oldDockStyle == "Frosted") "Glass" else oldDockStyle
        val frost = if (root.has("dockFrost")) number("dockFrost") else if (oldDockStyle == "Frosted") 50 else 0
        val refraction = if (root.has("dockRefraction")) number("dockRefraction") else 50
        val tint = if (root.has("dockTint")) number("dockTint") else DEFAULT_DOCK_TINT
        return ThemeBackup(string("appearance"), string("palette"), number("columns"), number("corners"), number("spacing"), bool("crop"), number("fontScale"), string("motion"), number("customHue"), points, gradients, style, dockStyle, frost, refraction, tint).also { it.validate() }
    }
}
