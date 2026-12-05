package com.chromora.app

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import com.chromora.app.settings.CACHE_MEGABYTE
import com.chromora.app.settings.ImageCacheSettings
import okio.Path.Companion.toOkioPath
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ChromoraApplication : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .diskCache {
            DiskCache.Builder().directory(context.cacheDir.resolve("image_cache").toOkioPath())
                .maxSizeBytes(ImageCacheSettings.initialLimit(context) * CACHE_MEGABYTE).build()
        }.build()
}
