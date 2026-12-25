package com.chromora.app.data

import androidx.compose.runtime.Immutable
import com.chromora.app.account.SecureKeyStore
import okhttp3.OkHttpClient
import com.google.gson.annotations.SerializedName
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

enum class Purity { SFW, SKETCHY, NSFW, UNKNOWN;
    companion object { fun fromApi(value: String?): Purity = when (value?.lowercase()) { "sfw" -> SFW; "sketchy" -> SKETCHY; "nsfw" -> NSFW; else -> UNKNOWN } }
}
data class PrivacyOptions(val blurSketchy: Boolean = true, val blurNsfw: Boolean = true, val blurUnknown: Boolean = true)
enum class MediaPresentation { HIDDEN, BLURRED, VISIBLE }
object MediaPolicy {
    fun mayLoad(purity: Purity) = purity == Purity.SFW
    fun mayDownload(purity: Purity, allowed: Boolean, authenticated: Boolean): Boolean = allowed && when (purity) {
        Purity.SFW, Purity.SKETCHY -> true
        Purity.NSFW -> authenticated
        Purity.UNKNOWN -> false
    }
    fun presentation(purity: Purity, allowed: Boolean, options: PrivacyOptions, viewer: Boolean, localFile: Boolean = false): MediaPresentation {
        if (purity == Purity.UNKNOWN) return if (viewer && localFile) MediaPresentation.VISIBLE else if (viewer) MediaPresentation.HIDDEN else if (options.blurUnknown) MediaPresentation.BLURRED else MediaPresentation.VISIBLE
        if (!allowed) return MediaPresentation.HIDDEN
        if (viewer || purity == Purity.SFW) return MediaPresentation.VISIBLE
        val blur = if (purity == Purity.SKETCHY) options.blurSketchy else options.blurNsfw
        return if (blur) MediaPresentation.BLURRED else MediaPresentation.VISIBLE
    }
}
@Immutable
data class Wallpaper(val id: String, val purity: Purity, val thumbnail: String?, val width: Int, val height: Int)
data class WallpaperPage(val items: List<Wallpaper>, val currentPage: Int, val lastPage: Int, val seed: String? = null)
data class SearchResponse(val data: List<WallpaperDto>? = null, val meta: MetaDto? = null)
data class DetailResponse(val data: WallpaperDto? = null)
data class WallpaperDetail(val wallpaper: Wallpaper, val originalUrl: String?, val mime: String?, val source: String?, val views: Int?, val favorites: Int?, val tags: List<WallpaperTag>, val fileSize: Long? = null)
data class WallpaperTag(val id: Long?, val name: String, val purity: Purity)
data class TagDto(val id: Long? = null, val name: String? = null, val purity: String? = null)
data class WallpaperDto(val id: String? = null, val purity: String? = null, val thumbs: ThumbsDto? = null,
    @SerializedName("dimension_x") val width: Int? = null, @SerializedName("dimension_y") val height: Int? = null, val path: String? = null, @SerializedName("file_type") val fileType: String? = null, val source: String? = null, val views: Int? = null, val favorites: Int? = null, val tags: List<TagDto>? = null, @SerializedName("file_size") val fileSize: Long? = null)
data class ThumbsDto(val large: String? = null, val small: String? = null, val original: String? = null)
data class MetaDto(@SerializedName("current_page") val currentPage: Int? = null, @SerializedName("last_page") val lastPage: Int? = null, val seed: String? = null)
interface WallhavenApi {
    @GET("search") suspend fun latest(@Query("page") page: Int, @Query("categories") categories: String = "111",
        @Query("purity") purity: String = "100", @Query("sorting") sorting: String = "date_added",
        @Query("q") query: String? = null, @Query("order") order: String? = null,
        @Query("topRange") topRange: String? = null, @Query("atleast") minimum: String? = null,
        @Query("resolutions") resolutions: String? = null, @Query("ratios") ratios: String? = null,
        @Query("colors") color: String? = null, @Query("seed") seed: String? = null): SearchResponse
    @GET("w/{id}") suspend fun detail(@Path("id") id: String): DetailResponse
}
@Singleton class WallhavenRepository @Inject constructor(private val keyStore: SecureKeyStore) {
    private val requestGate = RequestGate()
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).addInterceptor { chain ->
        val request = chain.request()
        val key = if (request.url.isHttps && request.url.host == "wallhaven.cc") runCatching { keyStore.readVerified() }.getOrNull() else null
        chain.proceed(if (key == null) request else request.newBuilder().header("X-API-Key", key).build())
    }.build()
    private val api = Retrofit.Builder().baseUrl("https://wallhaven.cc/api/v1/").client(client).addConverterFactory(GsonConverterFactory.create()).build().create(WallhavenApi::class.java)
    suspend fun search(page: Int, query: String?, filters: Filters, seed: String?): WallpaperPage {
        val authorized = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { keyStore.readVerified() != null }.getOrDefault(false) }
        return retryRateLimited { requestGate.acquire(); fetchPage(api, page, query, if (authorized) filters else filters.withoutNsfw(), seed) }
    }
    suspend fun detail(id: String): WallpaperPage = WallpaperPage(listOf(wallpaperDetail(id).wallpaper), 1, 1)
    suspend fun wallpaperDetail(id: String): WallpaperDetail = retryRateLimited { requestGate.acquire(); fetchDetail(api, id) }
}
suspend fun fetchDetail(api: WallhavenApi, id: String): WallpaperDetail {
    require(Regex("[a-zA-Z0-9]{6}").matches(id)) { "Invalid wallpaper ID" }
    val dto = api.detail(id).data ?: throw IllegalStateException("Missing wallpaper")
    val item = dto.toWallpaper() ?: throw IllegalStateException("Missing wallpaper ID")
    require(item.id.equals(id, ignoreCase = true)) { "Unexpected wallpaper ID" }
    return WallpaperDetail(item, dto.path, dto.fileType, dto.source,
        dto.views, dto.favorites, dto.tags.orEmpty().mapNotNull { tag -> tag.name?.takeIf { it.isNotBlank() }?.let { WallpaperTag(tag.id?.takeIf { it > 0 }, it, Purity.fromApi(tag.purity)) } }, dto.fileSize?.takeIf { it > 0 })
}
private fun WallpaperDto.toWallpaper(): Wallpaper? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val thumbnail = listOf(thumbs?.original, thumbs?.large, thumbs?.small).firstOrNull { !it.isNullOrBlank() }
    return Wallpaper(id, Purity.fromApi(purity), thumbnail, width ?: 0, height ?: 0)
}

/** Upgrade previously saved Wallhaven thumbnails without rewriting unrelated image URLs. */
fun originalThumbnailUrl(url: String?, wallpaperId: String): String? {
    if (url == null) return null
    val match = Regex("^https://th\\.wallhaven\\.cc/(?:lg|small)/([a-z0-9]{2})/([a-z0-9]{6})\\.jpg$", RegexOption.IGNORE_CASE).matchEntire(url) ?: return url
    val (prefix, id) = match.destructured
    if (!id.equals(wallpaperId, ignoreCase = true) || !prefix.equals(id.take(2), ignoreCase = true)) return url
    return "https://th.wallhaven.cc/orig/$prefix/$id.jpg"
}

fun fallbackThumbnailUrl(url: String?, wallpaperId: String): String? {
    if (url == null) return null
    val match = Regex("^https://th\\.wallhaven\\.cc/orig/([a-z0-9]{2})/([a-z0-9]{6})\\.jpg$", RegexOption.IGNORE_CASE).matchEntire(url) ?: return null
    val (prefix, id) = match.destructured
    if (!id.equals(wallpaperId, ignoreCase = true) || !prefix.equals(id.take(2), ignoreCase = true)) return null
    return "https://th.wallhaven.cc/lg/$prefix/$id.jpg"
}

fun wallpaperTileRatio(width: Int, height: Int): Float =
    if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.5f, 2.4f) else 0.8f
suspend fun fetchPage(api: WallhavenApi, page: Int, query: String? = null, filters: Filters = Filters(), seed: String? = null): WallpaperPage {
    require(page >= 1); require(filters.validate() == null)
    fun String.clean() = trim().replace(" ", "").ifEmpty { null }
    val response = api.latest(page, filters.categories(), filters.purityBits(), filters.sorting, query, filters.order,
        filters.topRange.takeIf { filters.sorting == "toplist" }, filters.minimum.clean(), filters.resolutions.clean(), filters.ratios.clean(), filters.color.clean(), seed)
    val meta = response.meta ?: throw IllegalStateException("Missing pagination information")
    val current = meta.currentPage ?: throw IllegalStateException("Missing current page")
    val last = meta.lastPage ?: throw IllegalStateException("Missing last page")
    if (current != page || last < 1 || current > last) throw IllegalStateException("Invalid pagination information")
    val data = response.data ?: throw IllegalStateException("Missing wallpaper list")
    return WallpaperPage(data.mapNotNull { it.toWallpaper() }, current, last, meta.seed)
}
fun friendlyError(error: Throwable): String = when {
    error is HttpException && error.code() == 429 -> "Wallhaven is receiving too many requests. Please wait and try again."
    error is HttpException && error.code() == 404 -> "Wallpaper not found. Check the ID and try again."
    error is HttpException && error.code() == 401 -> "Wallhaven rejected this request. Please try again later."
    error is HttpException -> "Wallhaven is unavailable (${error.code()}). Please try again."
    error is java.io.IOException -> "Could not connect to Wallhaven. Check your connection and try again."
    else -> "Could not load wallpapers. Please try again."
}







