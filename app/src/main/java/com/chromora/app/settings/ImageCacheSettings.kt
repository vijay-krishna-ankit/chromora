package com.chromora.app.settings

import android.content.Context
import coil3.SingletonImageLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

internal const val CACHE_MEGABYTE = 1024L * 1024L
internal val cacheLimitOptions = listOf(128, 256, 512)
internal fun cacheLimitMb(value: Int): Int = value.takeIf { it in cacheLimitOptions } ?: 256

@Singleton
class ImageCacheSettings @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val preferences = context.getSharedPreferences("image_cache_options", Context.MODE_PRIVATE)
    private val selected = MutableStateFlow(cacheLimitMb(preferences.getInt("limit_mb", 256)))
    val selectedLimit = selected.asStateFlow()

    fun setLimit(value: Int) {
        require(value in cacheLimitOptions)
        check(preferences.edit().putInt("limit_mb", value).commit())
        selected.value = value
    }

    fun usage(): Pair<Long, Long>? = SingletonImageLoader.get(context).diskCache?.let { it.size to it.maxSize }

    companion object {
        fun initialLimit(context: Context): Int = cacheLimitMb(context.getSharedPreferences("image_cache_options", Context.MODE_PRIVATE).getInt("limit_mb", 256))
    }
}
