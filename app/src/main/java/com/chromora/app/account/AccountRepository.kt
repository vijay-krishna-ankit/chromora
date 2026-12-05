package com.chromora.app.account

import com.google.gson.JsonObject
import com.chromora.app.settings.SettingsRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.HttpException
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import coil3.SingletonImageLoader
import dagger.hilt.android.qualifiers.ApplicationContext

interface AccountApi {
    @GET("settings") suspend fun settings(@Header("X-API-Key") key: String): JsonObject
}

suspend fun verifyKey(api: AccountApi, key: String) {
    require(key.isNotBlank() && key.length <= 256 && key.all { it.code in 33..126 }) { "Enter a valid API key." }
    val response = api.settings(key)
    check(response.get("data")?.isJsonObject == true) { "Unexpected account response" }
}

@Singleton
class AccountRepository @Inject constructor(private val store: SecureKeyStore, private val settings: SettingsRepository,
    @ApplicationContext private val context: Context) {
    private val api = Retrofit.Builder().baseUrl("https://wallhaven.cc/api/v1/")
        .client(OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build())
        .addConverterFactory(GsonConverterFactory.create()).build().create(AccountApi::class.java)
    suspend fun verifyAndSave(key: String) {
        verifyKey(api, key)
        if (!store.isVerified()) settings.clearNsfwDefault()
        store.save(key, System.currentTimeMillis())
    }
    suspend fun recheck() {
        val key = store.read() ?: throw IllegalStateException("No saved key")
        try { verifyKey(api, key) } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                store.markRejected()
                settings.clearNsfwDefault()
                runCatching { clearImageCache() }
            }
            throw e
        }
        store.save(key, System.currentTimeMillis())
    }
    fun readVerifiedKey(): String? = store.readVerified()
    fun connected(): Boolean = store.read() != null && store.isVerified()
    fun hasStoredKey(): Boolean = store.hasStoredKey()
    fun verifiedAt(): Long? = store.verifiedAt()
    private fun clearImageCache() {
        val loader = SingletonImageLoader.get(context)
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
    }
    suspend fun remove() { clearImageCache(); settings.clearNsfwDefault(); store.remove() }
}





