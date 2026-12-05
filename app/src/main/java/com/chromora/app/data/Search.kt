package com.chromora.app.data

/** Each mode produces its own query; Retrofit performs URL encoding. */
enum class SearchMode(val label: String) { TEXT("Text"), UPLOADER("Uploader"), ID("Wallpaper ID"), SIMILAR("Similar"), TAGS("Tags") }
data class Filters(val general: Boolean = true, val anime: Boolean = true, val people: Boolean = true,
    val sfw: Boolean = true, val sketchy: Boolean = false, val nsfw: Boolean = false,
    val sorting: String = "date_added", val order: String = "desc", val topRange: String = "1M",
    val minimum: String = "", val resolutions: String = "", val ratios: String = "", val color: String = "") {
    fun categories(): String = listOf(general, anime, people).joinToString("") { if (it) "1" else "0" }
    fun purityBits(): String = listOf(sfw, sketchy, nsfw).joinToString("") { if (it) "1" else "0" }
    fun allows(purity: Purity): Boolean = when (purity) { Purity.SFW -> sfw; Purity.SKETCHY -> sketchy; Purity.NSFW -> nsfw; Purity.UNKNOWN -> false }
    fun withoutNsfw(): Filters = if (!nsfw) this else copy(nsfw = false, sfw = sfw || !sketchy)
    fun validate(): String? {
        if (!sfw && !sketchy && !nsfw) return "Choose at least one content rating."
        if (categories() == "000") return "Choose at least one category."
        val size = Regex("[1-9][0-9]*x[1-9][0-9]*")
        if (minimum.isNotBlank() && !size.matches(minimum.trim())) return "Minimum size must look like 1920x1080."
        if (resolutions.isNotBlank() && resolutions.split(',').any { !size.matches(it.trim()) }) return "Resolutions must be comma-separated sizes, such as 1920x1080."
        if (ratios.isNotBlank() && ratios.split(',').any { !size.matches(it.trim()) }) return "Ratios must look like 16x9, separated by commas."
        if (color.isNotBlank() && color !in palette) return "Choose a supported Wallhaven color."
        return null
    }
    companion object { val palette = listOf("660000", "990000", "cc0000", "cc3333", "ea4c88", "993399", "663399", "333399", "0066cc", "0099cc", "66cccc", "77cc33", "669900", "336600", "666600", "999900", "cccc33", "ffff00", "ffcc33", "ff9900", "ff6600", "cc6633", "996633", "663300", "000000", "999999", "cccccc", "ffffff", "424153") }
}
object QueryEncoder {
    private val id = Regex("[a-zA-Z0-9]{6}")
    private val username = Regex("[a-zA-Z0-9_-]{1,30}")
    fun build(mode: SearchMode, input: String): String {
        val value = input.trim()
        require(value.isNotEmpty()) { "Enter a search value." }
        return when (mode) {
            SearchMode.TEXT -> value
            SearchMode.UPLOADER -> { require(username.matches(value)) { "Enter a valid username using letters, numbers, underscores or hyphens." }; "@$value" }
            SearchMode.SIMILAR -> { require(id.matches(value)) { "Enter a six-character wallpaper ID." }; "like:$value" }
            SearchMode.ID -> { require(id.matches(value)) { "Enter a six-character wallpaper ID." }; value }
            SearchMode.TAGS -> throw IllegalArgumentException("Tag lookup is unavailable. Use Text search instead.")
        }
    }
}

/** Returns the closest supported Wallhaven palette entry in RGB space. */
fun nearestPaletteColor(red: Int, green: Int, blue: Int): String = Filters.palette.minBy { hex ->
    val rgb = hex.toInt(16)
    val dr = red.coerceIn(0, 255) - ((rgb shr 16) and 255)
    val dg = green.coerceIn(0, 255) - ((rgb shr 8) and 255)
    val db = blue.coerceIn(0, 255) - (rgb and 255)
    dr * dr + dg * dg + db * db
}

