package com.chromora.app.settings

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Integer percentages make saved positions and HSV values stable across devices. */
data class ThemePoint(val hue: Int, val saturation: Int, val value: Int, val x: Int, val y: Int, val wheelAngle: Int? = null, val wheelRadius: Int? = null) {
    fun valid() = hue in 0..359 && saturation in 0..100 && value in 0..100 && x in 0..100 && y in 0..100 && (wheelAngle == null || wheelAngle in 0..359) && (wheelRadius == null || wheelRadius in 0..100)
}

internal fun legacyThemePoints(hues: List<Int>, hue: Int): List<ThemePoint> =
    hues.ifEmpty { listOf(hue) }.mapIndexed { i, h ->
        val positions = listOf(20 to 25, 80 to 35, 50 to 80)
        ThemePoint(h, 70, 85, positions[i].first, positions[i].second)
    }

/** A fixed arrangement keeps the same colors in the editor and on the app surface. */
internal fun fixedThemePoints(points: List<ThemePoint>): List<ThemePoint> {
    val positions = when (points.size) {
        1 -> listOf(50 to 50)
        2 -> listOf(25 to 35, 75 to 65)
        3 -> listOf(20 to 25, 80 to 30, 50 to 80)
        else -> return emptyList()
    }
    return points.mapIndexed { index, point -> point.copy(x = positions[index].first, y = positions[index].second) }
}
internal fun customBackgroundPoints(points: List<ThemePoint>) = points.take(1)
/** Geometry changes do not alter the colors used to build the Material scheme. */
internal fun themeColorPoints(points: List<ThemePoint>): List<ThemePoint> =
    points.map { ThemePoint(it.hue, it.saturation, it.value, 0, 0) }
internal fun customPointsForMode(points: List<ThemePoint>, appearance: String): List<ThemePoint> =
    if (appearance == "AMOLED") points.take(1) else points

/** Muted segments sampled from the supplied palette mockup, starting at twelve o'clock. */
internal val harmonyRingRgb = listOf(0xC54D34, 0xD17C3B, 0xD69F44, 0x8D9C61, 0x7B9D85, 0x84ABA8,
    0xB59588, 0xC86F61, 0x9E83AC, 0x5D597E, 0x25354D, 0x76434A)
internal fun ringSegment(angle: Int) = ((angle.coerceIn(0, 359) + 15) / 30) % 12
internal fun closestRingAngle(point: ThemePoint): Int {
    val color = point.color()
    return harmonyRingRgb.indices.minBy { index ->
        val rgb = harmonyRingRgb[index]
        val dr = color.red - ((rgb shr 16) and 255) / 255f
        val dg = color.green - ((rgb shr 8) and 255) / 255f
        val db = color.blue - (rgb and 255) / 255f
        dr * dr + dg * dg + db * db
    } * 30
}
internal fun ringPoint(point: ThemePoint, angle: Int, radius: Int = 100): ThemePoint {
    val normalized = ((angle % 360) + 360) % 360
    val rgb = harmonyRingRgb[ringSegment(normalized)]
    val distance = radius.coerceIn(0, 100) / 100f
    fun tint(channel: Int) = 0.95f * (1f - distance) + channel / 255f * distance
    val r = tint((rgb shr 16) and 255)
    val g = tint((rgb shr 8) and 255)
    val b = tint(rgb and 255)
    val high = maxOf(r, g, b); val low = minOf(r, g, b); val delta = high - low
    val hue = when {
        delta == 0f -> 0f
        high == r -> 60f * (((g - b) / delta) % 6f)
        high == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    return point.copy(hue = ((kotlin.math.round(hue).toInt() + 360) % 360),
        saturation = if (high == 0f) 0 else kotlin.math.round(delta / high * 100).toInt(),
        value = kotlin.math.round(high * 100).toInt(), wheelAngle = normalized, wheelRadius = radius.coerceIn(0, 100))
}
internal fun ringHarmonyPoints(primary: ThemePoint, count: Int, harmony: String): List<ThemePoint> {
    val offsets = when (harmonyForCount(harmony, count)) {
        "Complementary" -> listOf(0, 180)
        "Single analogous" -> listOf(0, 310)
        "Split complementary" -> listOf(0, 150, 210)
        "Analogous" -> listOf(0, 50, 310)
        "Triadic" -> listOf(0, 120, 240)
        else -> listOf(0)
    }
    val angle = primary.wheelAngle ?: primary.hue
    return offsets.mapIndexed { index, offset -> if (index == 0) primary else ringPoint(primary, (angle + offset) % 360) }
}

internal fun harmonizedPoints(primary: ThemePoint, count: Int): List<ThemePoint> {
    val offsets = when (count) { 1 -> listOf(0); 2 -> listOf(0, 180); 3 -> listOf(0, 150, 210); else -> error("Invalid point count") }
    return offsets.map { primary.copy(hue = (primary.hue + it) % 360) }
}

val themeHarmonies = listOf("Auto", "Complementary", "Single analogous", "Split complementary", "Analogous", "Triadic", "Floating")
val themeTextures = listOf("None", "Grain", "Sand", "Denim", "Tweed")
data class CustomThemeStyle(val harmony: String = "Auto", val opacity: Int = 80, val texture: String = "None", val textureAmount: Int = 0) {
    fun valid() = harmony in themeHarmonies && opacity in 0..100 && texture in themeTextures && textureAmount in 0..100
}
internal fun harmonyForCount(harmony: String, count: Int): String = when {
    count == 1 -> "Auto"
    harmony == "Floating" -> harmony
    count == 2 && harmony in listOf("Complementary", "Single analogous") -> harmony
    count == 3 && harmony in listOf("Split complementary", "Analogous", "Triadic") -> harmony
    count == 2 -> "Complementary"
    else -> "Split complementary"
}
internal fun harmonyPoints(primary: ThemePoint, count: Int, harmony: String): List<ThemePoint> {
    val offsets = when (harmonyForCount(harmony, count)) {
        "Complementary" -> listOf(0, 180)
        "Single analogous" -> listOf(0, 310)
        "Split complementary" -> listOf(0, 150, 210)
        "Analogous" -> listOf(0, 50, 310)
        "Triadic" -> listOf(0, 120, 240)
        else -> listOf(0)
    }
    return offsets.map { primary.copy(hue = (primary.hue + it) % 360) }
}
internal object ThemeStyleCodec {
    fun encode(style: CustomThemeStyle): JsonObject {
        require(style.valid())
        return JsonObject().apply { addProperty("harmony", style.harmony); addProperty("opacity", style.opacity); addProperty("texture", style.texture); addProperty("textureAmount", style.textureAmount) }
    }
    fun decode(obj: JsonObject): CustomThemeStyle {
        fun string(key: String): String { val v = obj.get(key)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isString); return v.asString }
        fun number(key: String): Int { val v = obj.get(key)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive; require(v != null && v.isNumber && v.asString.matches(Regex("[0-9]{1,3}"))); return v.asInt }
        return CustomThemeStyle(string("harmony"), number("opacity"), string("texture"), number("textureAmount")).also { require(it.valid()) }
    }
    fun decodeStored(json: String?): CustomThemeStyle = runCatching {
        if (json == null || json.length > 4096) CustomThemeStyle() else decode(JsonParser.parseString(json).asJsonObject)
    }.getOrDefault(CustomThemeStyle())
}

internal object ThemePointsCodec {
    fun encode(points: List<ThemePoint>): JsonArray {
        require(points.size in 1..3 && points.all { it.valid() })
        return JsonArray().apply { points.forEach { p -> add(JsonObject().apply {
            addProperty("hue", p.hue); addProperty("saturation", p.saturation); addProperty("value", p.value)
            addProperty("x", p.x); addProperty("y", p.y)
            p.wheelAngle?.let { addProperty("wheelAngle", it) }
            p.wheelRadius?.let { addProperty("wheelRadius", it) }
        }) } }
    }
    fun decode(array: JsonArray): List<ThemePoint> {
        require(array.size() in 1..3)
        return array.map { item ->
            require(item.isJsonObject)
            val obj = item.asJsonObject
            fun number(key: String): Int {
                val v = obj.get(key)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
                require(v != null && v.isNumber && v.asString.matches(Regex("[0-9]{1,3}")))
                return v.asInt
            }
            ThemePoint(number("hue"), number("saturation"), number("value"), number("x"), number("y"),
                if (obj.has("wheelAngle")) number("wheelAngle") else null,
                if (obj.has("wheelRadius")) number("wheelRadius") else null).also { require(it.valid()) }
        }
    }
    fun decodeStored(json: String?): List<ThemePoint> = runCatching {
        if (json == null || json.length > 4096) emptyList() else decode(JsonParser.parseString(json).asJsonArray)
    }.getOrDefault(emptyList())
}
