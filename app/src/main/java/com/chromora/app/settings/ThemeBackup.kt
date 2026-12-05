package com.chromora.app.settings

import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ThemeBackup(
    val appearance: String, val palette: String, val columns: Int, val corners: Int,
    val spacing: Int, val crop: Boolean, val fontScale: Int, val motion: String,
    val customHue: Int, val surfaceTone: String, val elevation: Int
) {
    fun validate() {
        require(appearance in SettingsRepository.appearances && palette in SettingsRepository.palettes)
        require(columns in 2..5 && corners in listOf(0, 8, 16, 24) && spacing in listOf(4, 10, 16))
        require(fontScale in listOf(90, 100, 110, 120) && motion in listOf("Off", "Reduced", "Standard"))
        require(customHue in 0..359 && surfaceTone in SettingsRepository.surfaceTones && elevation in listOf(0, 2, 4, 8))
    }
    companion object {
        fun fromSettings(s: AppSettings) = ThemeBackup(s.appearance, s.palette, s.columns, s.corners, s.spacing, s.crop, s.fontScale, s.motion, s.customHue, s.surfaceTone, s.elevation)
    }
}

object ThemeBackupCodec {
    fun encode(v: ThemeBackup): String {
        v.validate()
        return JsonObject().apply {
            addProperty("version", 1); addProperty("appearance", v.appearance); addProperty("palette", v.palette)
            addProperty("columns", v.columns); addProperty("corners", v.corners); addProperty("spacing", v.spacing)
            addProperty("crop", v.crop); addProperty("fontScale", v.fontScale); addProperty("motion", v.motion)
            addProperty("customHue", v.customHue); addProperty("surfaceTone", v.surfaceTone); addProperty("elevation", v.elevation)
        }.toString()
    }
    fun decode(json: String): ThemeBackup {
        require(json.length <= 65536)
        val root = JsonParser.parseString(json).asJsonObject
        fun string(name: String): String { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isString); return v.asString }
        fun number(name: String): Int { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isNumber && v.asString.matches(Regex("[0-9]{1,3}"))); return v.asInt }
        fun bool(name: String): Boolean { val v = root.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isBoolean); return v.asBoolean }
        require(number("version") == 1)
        return ThemeBackup(string("appearance"), string("palette"), number("columns"), number("corners"), number("spacing"), bool("crop"), number("fontScale"), string("motion"), number("customHue"), string("surfaceTone"), number("elevation")).also { it.validate() }
    }
}
