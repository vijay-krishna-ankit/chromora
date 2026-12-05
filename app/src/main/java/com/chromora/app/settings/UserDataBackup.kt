package com.chromora.app.settings

import com.chromora.app.data.Filters
import com.chromora.app.data.Purity
import com.chromora.app.data.Wallpaper
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken

data class UserDataBackup(
    val format: String = FORMAT,
    val version: Int = 1,
    val favorites: List<Wallpaper> = emptyList(),
    val defaultFilters: Filters = Filters(),
    val filterPresets: List<FilterPreset> = emptyList()
) {
    fun validate() {
        require(format == FORMAT && version == 1)
        require(favorites.size <= MAX_FAVORITES)
        require(defaultFilters.validate() == null)
        require(filterPresets.size <= 20)
        require(filterPresets.all { it.name.trim().length in 1..50 && it.filters.validate() == null })
        require(favorites.all { wallpaper ->
            wallpaper.id.matches(Regex("(?i)^[a-z0-9]{6}$")) && wallpaper.width in 0..30000 && wallpaper.height in 0..30000 &&
                wallpaper.purity in Purity.entries && (wallpaper.thumbnail == null ||
                runCatching { val uri = java.net.URI(wallpaper.thumbnail); uri.scheme == "https" && uri.host == "th.wallhaven.cc" && uri.userInfo == null }.getOrDefault(false))
        })
    }

    companion object { const val FORMAT = "chromora-user-data"; const val MAX_FAVORITES = 10000; const val MAX_BYTES = 2 * 1024 * 1024 }
}

object UserDataBackupCodec {
    private val gson = Gson()
    fun encode(value: UserDataBackup): String { value.validate(); return gson.toJson(value) }
    fun decode(json: String): UserDataBackup {
        require(json.toByteArray(Charsets.UTF_8).size <= UserDataBackup.MAX_BYTES)
        val value = gson.fromJson(json, UserDataBackup::class.java) ?: throw JsonParseException("Missing backup")
        value.validate()
        return value
    }
}
