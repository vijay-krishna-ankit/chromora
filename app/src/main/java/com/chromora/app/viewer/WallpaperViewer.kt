package com.chromora.app.viewer

import android.app.WallpaperManager
import android.animation.ValueAnimator
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import android.content.Intent
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import com.chromora.app.R
import com.chromora.app.rememberChromoraHaptics
import com.chromora.app.ChromoraLoadingBar
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.compose.asPainter
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.CachePolicy
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.originalThumbnailUrl
import com.chromora.app.data.fallbackThumbnailUrl
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.settings.AppSettings
import com.chromora.app.privacy.ProtectedImageGate
import com.chromora.app.privacy.ratingColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import com.chromora.app.data.Purity
import com.chromora.app.data.WallpaperTag
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.WallpaperDetail
import com.chromora.app.saved.LocalCollectionEntity
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.abs

private data class ViewerImageKey(val id: String, val source: Any)

/** Draw only previously cached thumbnails; never start a new remote preview request here. */
@Composable
internal fun ViewerCachedThumbnail(wallpaper: Wallpaper, contentScale: ContentScale = ContentScale.Fit, alignment: Alignment = Alignment.Center) {
    val context = LocalContext.current
    val preferred = originalThumbnailUrl(wallpaper.thumbnail, wallpaper.id)
    val candidates = remember(wallpaper.id, wallpaper.thumbnail) {
        listOfNotNull(preferred, wallpaper.thumbnail, fallbackThumbnailUrl(preferred, wallpaper.id)).distinct()
    }
    val memory = SingletonImageLoader.get(context).memoryCache
    val cached = candidates.firstNotNullOfOrNull { memory?.get(MemoryCache.Key(it))?.image }
    if (cached != null) {
        Image(cached.asPainter(context), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = contentScale, alignment = alignment)
    } else if (candidates.isNotEmpty()) {
        var index by remember(candidates) { mutableIntStateOf(0) }
        val request = remember(context, candidates, index) {
            ImageRequest.Builder(context).data(candidates[index]).networkCachePolicy(CachePolicy.DISABLED)
                .diskCachePolicy(CachePolicy.READ_ONLY).build()
        }
        AsyncImage(model = request, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = contentScale, alignment = alignment,
            onError = { if (index < candidates.lastIndex) index++ })
    }
}

@Composable
fun WallpaperViewer(id: String, items: List<Wallpaper>, settings: AppSettings, allowNsfw: Boolean,
    isFavorite: Boolean, onToggleFavorite: (Wallpaper) -> Unit, favoriteError: String?, collections: List<LocalCollectionEntity>,
    onAddToCollection: (String, Wallpaper) -> Unit, onSelect: (String) -> Unit, onClose: () -> Unit, onTagSearch: (WallpaperTag) -> Unit,
    savedItemUri: android.net.Uri? = null, savedItemUris: Map<String, android.net.Uri> = emptyMap(),
    localRatingOverrides: Map<String, Purity> = emptyMap(),
    onReviewRating: (() -> Unit)? = null,
    setWindowProtection: (Boolean) -> Unit,
    model: ViewerViewModel = viewModel()) {
    val modelState by model.state.collectAsStateWithLifecycle()
    val state = modelState.takeIf { it.id == id } ?: ViewerState(id = id, loading = true)
    val haptics = rememberChromoraHaptics()
    val context = LocalContext.current
    // Keep the current and previous decoded images across the page handoff. Coil's
    // memory cache can evict large originals before a newly composed request runs.
    val displayedImages = remember { LruCache<ViewerImageKey, Painter>(2) }
    LaunchedEffect(id, state.downloading) { if (!state.downloading) model.open(id, items.firstOrNull { it.id == id }) }
    val detail = state.detail ?: model.cachedDetail(id) ?: items.firstOrNull { it.id == id }?.let {
        WallpaperDetail(it, null, null, null, null, null, emptyList())
    }
    val savedUri = state.savedUri ?: savedItemUri
    val localPurity = items.firstOrNull { it.id == id }?.purity
    val displayPurity = if (savedUri != null) localPurity ?: Purity.UNKNOWN else localRatingOverrides[id] ?: detail?.wallpaper?.purity ?: Purity.UNKNOWN
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.download(allowed = true, authenticated = allowNsfw)
    }
    val index = items.indexOfFirst { it.id == id }
    LaunchedEffect(id, items, allowNsfw, settings.preloadMode) { model.watchPreloads(items, id, allowNsfw, settings.preloadMode) }
    var chooseCollection by remember(id) { mutableStateOf(false) }
    var applyUri by remember(id) { mutableStateOf<android.net.Uri?>(null) }
    var preparingApply by remember(id) { mutableStateOf(false) }
    val applyScope = rememberCoroutineScope()
    DisposableEffect(applyUri) {
        val temporaryUri = applyUri
        onDispose { if (temporaryUri != null) model.releaseApply(temporaryUri) }
    }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    val privacy = PrivacyOptions(settings.blurSketchy, settings.blurNsfw, settings.blurUnknown)
    // Explicit purity filters shape lists only. Opening a wallpaper grants an intentional viewer view.
    val imageVisible = detail != null && displayPurity != Purity.UNKNOWN && (displayPurity != Purity.NSFW || allowNsfw)
    var fitHeight by rememberSaveable(id) { mutableStateOf(false) }
    var zoom by remember(id) { mutableFloatStateOf(1f) }
    var panX by remember(id) { mutableFloatStateOf(0f) }
    var panY by remember(id) { mutableFloatStateOf(0f) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var viewerWidth by remember { mutableIntStateOf(0) }
    var dragDirection by remember(id) { mutableIntStateOf(0) }
    var navigating by remember(id) { mutableStateOf(false) }
    val dragOffset = remember(id) { mutableFloatStateOf(0f) }
    val slideScope = rememberCoroutineScope()
    val animateViewer = settings.motion != "Off" && ValueAnimator.areAnimatorsEnabled()
    fun settleSwipe() {
        if (navigating) return
        val target = if (state.downloading || preparingApply) null else swipeTarget(dragOffset.floatValue, viewerWidth, index, items.size)
        navigating = true
        slideScope.launch {
            val destination = if (target == null) 0f else if (target > index) -viewerWidth.toFloat() else viewerWidth.toFloat()
            if (animateViewer) {
                Animatable(dragOffset.floatValue).animateTo(destination, tween(200)) { dragOffset.floatValue = value }
            } else dragOffset.floatValue = destination
            if (target != null) { haptics.click(); onSelect(items[target].id) } else { dragDirection = 0; navigating = false }
        }
    }
    fun limitsFor(scale: Float): PanLimits = detail?.let {
        panLimits(previewSize.width, previewSize.height, it.wallpaper.width, it.wallpaper.height, fitHeight, scale)
    } ?: PanLimits(0f, 0f)
    val limits = limitsFor(zoom)
    LaunchedEffect(limits, fitHeight) {
        panX = panX.coerceIn(-limits.x, limits.x)
        panY = panY.coerceIn(-limits.y, limits.y)
    }
    BackHandler(onBack = onClose)
    val neighbor = items.getOrNull(index + dragDirection).takeIf { dragDirection != 0 }
    val neighborDetail = neighbor?.let { model.cachedDetail(it.id) }
    val sensitiveNeighbor = neighbor != null && (neighbor.purity != Purity.SFW || (neighborDetail != null && neighborDetail.wallpaper.purity != Purity.SFW))
    SideEffect { setWindowProtection(detail == null || displayPurity != Purity.SFW || sensitiveNeighbor) }
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Box(Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = controlsVisible, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).zIndex(2f),
                    enter = if (animateViewer) fadeIn() else EnterTransition.None, exit = if (animateViewer) fadeOut() else ExitTransition.None) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = Color(0xD91B1C25), contentColor = Color.White) {
                    Row(Modifier.padding(horizontal = 2.dp)) {
                    IconButton(enabled = detail != null, onClick = { haptics.click(); chooseCollection = true }) {
                        Icon(painterResource(R.drawable.ic_add_collection), contentDescription = "Add to local collection", tint = if (imageVisible) Color.White else Color.Gray)
                    }
                    IconButton(enabled = detail != null, onClick = { haptics.selection(); detail?.wallpaper?.let(onToggleFavorite) }) {
                        Icon(painterResource(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                            contentDescription = if (isFavorite) "Remove from local favorites" else "Add to local favorites", tint = if (!imageVisible) Color.Gray else if (isFavorite) Color(0xFFFF8090) else Color.White)
                    }
                    IconButton(enabled = imageVisible && wallpaperShareLink(id) != null, onClick = {
                        haptics.click()
                        try {
                            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, wallpaperShareLink(id))
                            context.startActivity(Intent.createChooser(intent, "Share wallpaper link"))
                        } catch (_: Exception) { model.message("No app is available to share this link.") }
                    }) {
                        Icon(painterResource(R.drawable.ic_share), contentDescription = "Share wallpaper link", tint = if (imageVisible && wallpaperShareLink(id) != null) Color.White else Color.Gray)
                    }
                    }
                    }
                    Spacer(Modifier.weight(1f))
                    if (onReviewRating != null) {
                        Surface(shape = CircleShape, color = Color(0xD91B1C25), contentColor = Color.White) {
                            RatingWarningButton(displayPurity, animateViewer, onClick = onReviewRating)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Surface(shape = CircleShape, color = Color(0xD91B1C25), contentColor = Color.White) {
                        IconButton(onClick = { haptics.click(); onClose() }) { Icon(painterResource(R.drawable.ic_close), contentDescription = "Close viewer", tint = Color.White) }
                    }
                }
                }
                Box(Modifier.fillMaxSize().onSizeChanged { viewerWidth = it.width }.clipToBounds()) {
                if (neighbor != null) {
                    val neighborPurity = if (savedItemUris[neighbor.id] != null) neighbor.purity else localRatingOverrides[neighbor.id] ?: neighborDetail?.wallpaper?.purity ?: neighbor.purity
                    val neighborUrl = trustedOriginalUrl(neighborDetail?.originalUrl)
                    val neighborImage: Any? = savedItemUris[neighbor.id] ?: neighborUrl
                    Column(Modifier.fillMaxSize().graphicsLayer { translationX = dragOffset.floatValue + dragDirection * viewerWidth.toFloat() }.background(Color.Black)) {
                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            ProtectedImageGate(purity = neighborPurity, allowed = neighborPurity != Purity.NSFW || allowNsfw, options = privacy, viewer = true) {
                                if (neighborImage != null) {
                                    val imageKey = ViewerImageKey(neighbor.id, neighborImage)
                                    val displayed = displayedImages.get(imageKey) ?: model.preparedImage(neighbor.id, neighborImage)?.asPainter(context)
                                    if (displayed != null) {
                                        SideEffect { displayedImages.put(imageKey, displayed) }
                                        Image(painter = displayed, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                    } else {
                                    ViewerCachedThumbnail(neighbor)
                                    val revision = model.preloadRevision(neighbor.id)
                                    var loaded by remember(neighbor.id, neighborImage) { mutableStateOf(false) }
                                    var attempt by remember(neighbor.id, neighborImage) { mutableIntStateOf(revision) }
                                    LaunchedEffect(revision) { if (!loaded) attempt = revision }
                                    val request = remember(context, neighborImage, attempt) { ImageRequest.Builder(context).data(neighborImage).size(coil3.size.Size.ORIGINAL).scale(coil3.size.Scale.FIT)
                                        .networkCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.READ_ONLY).memoryCachePolicy(CachePolicy.ENABLED).build() }
                                    key(neighbor.id, attempt) {
                                        AsyncImage(model = request, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                                            onLoading = { loaded = false }, onSuccess = { displayedImages.put(imageKey, it.painter); loaded = true }, onError = { loaded = false })
                                    }
                                    DelayedViewerLoadingBar(!loaded, animateViewer, Modifier.align(Alignment.Center), settings.selectedAppIcon)
                                    }
                                } else {
                                    ViewerCachedThumbnail(neighbor)
                                    DelayedViewerLoadingBar(true, animateViewer, Modifier.align(Alignment.Center), settings.selectedAppIcon)
                                }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxSize().graphicsLayer { translationX = dragOffset.floatValue }.background(Color.Black)) {
                if (detail == null && state.loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { DelayedViewerLoadingBar(true, animateViewer, iconTheme = settings.selectedAppIcon) }
                } else if (detail == null && state.error != null) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!); Button(onClick = model::retry) { Text("Retry") }
                    }
                } else if (detail != null) {
                    val original = trustedOriginalUrl(detail.originalUrl)
                    val imageSource: Any? = savedUri ?: original
                    Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { previewSize = it }
                        .pointerInput(id, index, state.downloading, preparingApply, items.size, fitHeight, previewSize, detail.wallpaper.width, detail.wallpaper.height) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var swipe = 0f
                                var multiTouch = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.count { it.pressed }
                                    if (pressed >= 2) multiTouch = true
                                    val movement = event.calculatePan()
                                    if (multiTouch || fitHeight || zoom > 1.001f) {
                                        if (multiTouch && dragOffset.floatValue != 0f) { dragOffset.floatValue = 0f; dragDirection = 0 }
                                        val maxZoom = viewerMaxZoom(previewSize.width, previewSize.height, detail.wallpaper.width, detail.wallpaper.height, fitHeight)
                                        val updatedZoom = if (pressed >= 2) (zoom * event.calculateZoom()).coerceIn(1f, maxZoom) else zoom
                                        zoom = updatedZoom
                                        val bounds = limitsFor(updatedZoom)
                                        panX = (panX + movement.x).coerceIn(-bounds.x, bounds.x)
                                        panY = (panY + movement.y).coerceIn(-bounds.y, bounds.y)
                                    } else if (!navigating && !state.downloading && !preparingApply && viewerWidth > 0) {
                                        swipe += movement.x
                                        if (abs(swipe) > viewConfiguration.touchSlop) {
                                            val adjusted = swipe - kotlin.math.sign(swipe) * viewConfiguration.touchSlop
                                            val lower = if (index >= 0 && index < items.lastIndex) -viewerWidth.toFloat() else 0f
                                            val upper = if (index > 0) viewerWidth.toFloat() else 0f
                                            dragOffset.floatValue = adjusted.coerceIn(lower, upper)
                                            dragDirection = when { dragOffset.floatValue < 0f -> 1; dragOffset.floatValue > 0f -> -1; else -> 0 }
                                        }
                                    }
                                    if (movement != androidx.compose.ui.geometry.Offset.Zero || pressed >= 2) event.changes.forEach { if (it.pressed) it.consume() }
                                } while (event.changes.any { it.pressed })
                                if (!multiTouch && dragOffset.floatValue != 0f) settleSwipe()
                            }
                        }.pointerInput(id, imageVisible) {
                            detectTapGestures(onTap = { controlsVisible = !controlsVisible }, onDoubleTap = {
                                if (imageVisible) {
                                    fitHeight = !fitHeight
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                }
                            })
                        }, contentAlignment = Alignment.Center) {
                        ProtectedImageGate(purity = displayPurity, allowed = displayPurity != Purity.NSFW || allowNsfw, options = privacy,
                            viewer = true) {
                        val viewerScale = remember(fitHeight, zoom) {
                            object : ContentScale {
                                override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
                                    val base = if (fitHeight) dstSize.height / srcSize.height else minOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
                                    return ScaleFactor(base * zoom, base * zoom)
                                }
                            }
                        }
                        val imageAlignment = BiasAlignment(if (limits.x > 0f) (-panX / limits.x).coerceIn(-1f, 1f) else 0f, if (limits.y > 0f) (-panY / limits.y).coerceIn(-1f, 1f) else 0f)
                        val thumbnailWallpaper = items.firstOrNull { it.id == id } ?: detail.wallpaper
                        if (imageSource != null) {
                            val imageKey = ViewerImageKey(id, imageSource)
                            val displayed = displayedImages.get(imageKey) ?: model.preparedImage(id, imageSource)?.asPainter(context)
                            if (displayed != null) Image(painter = displayed, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = viewerScale, alignment = imageAlignment)
                            else ViewerCachedThumbnail(thumbnailWallpaper, viewerScale, imageAlignment)
                            var loadingOriginal by remember(id, imageSource) { mutableStateOf(true) }
                            var originalFailed by remember(id, imageSource) { mutableStateOf(false) }
                            var retryOriginal by remember(id, imageSource) { mutableIntStateOf(0) }
                            key(id, imageSource, retryOriginal) {
                                val request = remember(context, imageSource) { ImageRequest.Builder(context).data(imageSource).size(coil3.size.Size.ORIGINAL).scale(coil3.size.Scale.FIT).build() }
                                AsyncImage(model = request, contentDescription = "Wallpaper $id", modifier = Modifier.fillMaxSize(), contentScale = viewerScale, alignment = imageAlignment,
                                    onLoading = { loadingOriginal = true; originalFailed = false }, onSuccess = { displayedImages.put(imageKey, it.painter); loadingOriginal = false }, onError = { loadingOriginal = false; originalFailed = displayed == null })
                            }
                            DelayedViewerLoadingBar(loadingOriginal && displayed == null, animateViewer, Modifier.align(Alignment.Center), settings.selectedAppIcon)
                            if (originalFailed) Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Full-resolution image unavailable.", color = Color.White, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { loadingOriginal = true; originalFailed = false; retryOriginal++ }) { Text("Retry") }
                            }
                        } else {
                            ViewerCachedThumbnail(thumbnailWallpaper, viewerScale, imageAlignment)
                            if (state.loading) DelayedViewerLoadingBar(true, animateViewer, Modifier.align(Alignment.Center), settings.selectedAppIcon)
                            else Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                                Text("Full-resolution image unavailable.")
                                TextButton(onClick = model::retry) { Text("Retry") }
                            }
                        }
                        }
                    }
                }
                }
                }
                if (detail != null && imageVisible) {
                    val safe = MediaPolicy.mayDownload(displayPurity, true, allowNsfw) && MediaPolicy.mayDownload(detail.wallpaper.purity, true, allowNsfw)
                    val originalAvailable = savedUri != null || trustedOriginalUrl(detail.originalUrl) != null
                    AnimatedVisibility(visible = controlsVisible, modifier = Modifier.align(Alignment.BottomCenter).zIndex(1f),
                        enter = if (animateViewer) fadeIn() + slideInVertically { it / 3 } else EnterTransition.None,
                        exit = if (animateViewer) fadeOut() + slideOutVertically { it / 3 } else ExitTransition.None) {
                        ViewerDetailsPanel(detail = detail.copy(wallpaper = detail.wallpaper.copy(purity = displayPurity)), state = state, expanded = detailsExpanded,
                            onExpandedChange = { detailsExpanded = it }, fitHeight = fitHeight,
                            onFit = { fitHeight = !fitHeight; zoom = 1f; panX = 0f; panY = 0f },
                            safe = safe, originalAvailable = originalAvailable, downloaded = savedItemUri != null, favoriteError = favoriteError, animate = animateViewer, preparingApply = preparingApply,
                            onDownload = {
                                if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else model.download(allowed = true, authenticated = allowNsfw)
                            }, onApply = {
                                val saved = savedUri
                                if (saved != null) applyUri = saved
                                else if (!preparingApply) {
                                    preparingApply = true
                                    applyScope.launch {
                                        try { applyUri = model.prepareApply(detail, true, allowNsfw) }
                                        catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { model.message("Could not prepare this wallpaper. Check your connection and try again.") }
                                        finally { preparingApply = false }
                                    }
                                }
                            }, onTagSearch = onTagSearch, onRetry = model::retry)
                    }
                }
            }
    }
    if (chooseCollection) AlertDialog(onDismissRequest = { chooseCollection = false }, title = { Text("Add to local collection") },
        text = {
            if (collections.isEmpty()) Text("Create a collection in Liked first.")
            else Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                collections.forEach { collection -> TextButton(onClick = { haptics.selection(); detail?.wallpaper?.let { onAddToCollection(collection.id, it) }; chooseCollection = false }, modifier = Modifier.fillMaxWidth()) { Text(collection.name) } }
            }
        }, confirmButton = { TextButton(onClick = { chooseCollection = false }) { Text("Close") } })
    val selectedApplyUri = applyUri
    if (selectedApplyUri != null && detail != null && imageVisible) WallpaperApplyDialog(uri = selectedApplyUri,
        sensitive = displayPurity != Purity.SFW, onClose = { applyUri = null }, onApplied = { model.message("Wallpaper applied.") },
        enableRotation = settings.experimentalRotation)
}

internal fun wallpaperShareLink(id: String): String? = id.takeIf { it.matches(Regex("[a-zA-Z0-9]{6}")) }?.let { "https://wallhaven.cc/w/$it" }

@Composable
internal fun DelayedViewerLoadingBar(loading: Boolean, animate: Boolean, modifier: Modifier = Modifier, iconTheme: Int = 1) {
    var visible by remember(loading) { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) { delay(300); visible = true }
    }
    if (loading && visible) ChromoraLoadingBar(animate, modifier, iconTheme)
}

@Composable
internal fun ViewerDetailsPanel(detail: WallpaperDetail, state: ViewerState, expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit, fitHeight: Boolean, onFit: () -> Unit, safe: Boolean,
    originalAvailable: Boolean, downloaded: Boolean, favoriteError: String?, animate: Boolean, preparingApply: Boolean, onDownload: () -> Unit,
    onApply: () -> Unit, onTagSearch: (WallpaperTag) -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberChromoraHaptics()
    val format = when (detail.mime) { "image/jpeg" -> "JPEG"; "image/png" -> "PNG"; else -> null }
    val dimensions = if (detail.wallpaper.width > 0 && detail.wallpaper.height > 0)
        "${detail.wallpaper.width} × ${detail.wallpaper.height}" else "Wallpaper"
    val secondary = Color(0xFFBFC1CC)
    var handleDrag by remember { mutableFloatStateOf(0f) }
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color(0xF21B1C25), contentColor = Color.White, shadowElevation = 12.dp) {
        Column(Modifier.then(if (animate) Modifier.animateContentSize() else Modifier).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
            Column(Modifier.fillMaxWidth().semantics { contentDescription = if (expanded) "Collapse details" else "Expand details" }.clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse details" else "Expand details") {
                haptics.click(); onExpandedChange(!expanded)
            }.pointerInput(expanded) {
                detectVerticalDragGestures(onDragStart = { handleDrag = 0f }, onVerticalDrag = { change, amount ->
                    handleDrag += amount; change.consume()
                }, onDragEnd = {
                    if (handleDrag < -24f) { haptics.click(); onExpandedChange(true) }
                    else if (handleDrag > 24f) { haptics.click(); onExpandedChange(false) }
                    handleDrag = 0f
                })
            }.padding(top = 10.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(36.dp).height(4.dp).background(Color(0xFF888B97), CircleShape))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dimensions, style = MaterialTheme.typography.titleMedium)
                        Text(listOfNotNull(format, if (state.loading) "Loading details…" else null).joinToString(" · "), color = secondary, style = MaterialTheme.typography.bodySmall)
                    }
                    if (detail.wallpaper.purity == Purity.SKETCHY || detail.wallpaper.purity == Purity.NSFW) {
                        val rating = ratingColors(detail.wallpaper.purity)
                        Surface(color = rating.background, contentColor = rating.foreground, shape = CircleShape) {
                            Text(detail.wallpaper.purity.name, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                }
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val filename = detail.originalUrl?.let { android.net.Uri.parse(it).lastPathSegment }?.takeIf { it.isNotBlank() } ?: detail.wallpaper.id
                    Text(filename, color = secondary, style = MaterialTheme.typography.bodySmall)
                    if (detail.views != null || detail.favorites != null) Text(listOfNotNull(detail.views?.let { "$it views" }, detail.favorites?.let { "$it favorites" }).joinToString(" · "), color = secondary, style = MaterialTheme.typography.bodySmall)
                    if (!detail.source.isNullOrBlank()) {
                        val source = detail.source
                        val uri = remember(source) { runCatching { android.net.Uri.parse(source) }.getOrNull() }
                        val canOpen = uri?.scheme.equals("https", true) || uri?.scheme.equals("http", true)
                        Text("Source: $source", color = if (canOpen) MaterialTheme.colorScheme.primaryContainer else secondary,
                            style = MaterialTheme.typography.bodySmall, modifier = if (canOpen) Modifier.clickable {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            } else Modifier)
                    }
                    if (detail.tags.isNotEmpty()) {
                        Text("Tags", style = MaterialTheme.typography.labelMedium)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            detail.tags.forEach { tag ->
                                val (background, foreground) = when (tag.purity) {
                                    Purity.SFW -> Color(0xFF143F2A) to Color(0xFFC4F4D0)
                                    Purity.SKETCHY -> Color(0xFF503500) to Color(0xFFFFDEA0)
                                    Purity.NSFW -> Color(0xFF5B1D28) to Color(0xFFFFD9DB)
                                    Purity.UNKNOWN -> Color(0xFF393942) to Color(0xFFE4E1E9)
                                }
                                AssistChip(onClick = { haptics.selection(); onTagSearch(tag) }, enabled = tag.id != null,
                                    modifier = Modifier.semantics { contentDescription = "${tag.name}, ${tag.purity.name.lowercase()}" },
                                    label = { Text(tag.name) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = background, labelColor = foreground,
                                        disabledContainerColor = background, disabledLabelColor = foreground), border = null)
                            }
                        }
                        if (detail.tags.any { it.id == null }) Text("Tags without an ID cannot be searched.", color = secondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            favoriteError?.let { Text(it, color = Color(0xFFFFB4AB), style = MaterialTheme.typography.bodySmall) }
            state.message?.let { Text(it, color = secondary, style = MaterialTheme.typography.bodySmall) }
            if (state.offline || state.error != null) {
                state.error?.let { Text(it, color = Color(0xFFFFB4AB), style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = onRetry) { Text("Retry connection", color = MaterialTheme.colorScheme.primaryContainer) }
            }
            if (state.downloading) {
                Text(state.progress?.let { "Downloading $it%" } ?: "Downloading…", color = secondary, style = MaterialTheme.typography.bodySmall)
                val progress = state.progress
                if (progress == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp))
                else LinearProgressIndicator(progress = { progress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconToggleButton(checked = fitHeight, onCheckedChange = { haptics.selection(); onFit() },
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(containerColor = Color(0xFF363844), contentColor = Color.White,
                        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer, checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
                    Icon(painterResource(R.drawable.ic_fit_height), contentDescription = if (fitHeight) "Show entire image" else "Fit image height")
                }
                if (!downloaded) {
                    FilledTonalIconButton(onClick = { haptics.click(); onDownload() }, enabled = safe && originalAvailable && state.savedUri == null && !state.downloading,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF363844), contentColor = Color.White)) {
                        Icon(painterResource(if (state.savedUri == null) R.drawable.ic_download else R.drawable.ic_check),
                            contentDescription = if (state.savedUri == null) "Download wallpaper" else "Wallpaper downloaded")
                    }
                }
                Button(onClick = { haptics.click(); onApply() },
                    enabled = safe && (state.savedUri != null || originalAvailable) && !state.downloading && !preparingApply,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
                    Icon(painterResource(R.drawable.ic_wallpaper), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (preparingApply) "Preparing…" else "Set wallpaper")
                }
            }
            if (!downloaded && state.savedUri == null && !state.downloading && (!safe || (!originalAvailable && !state.loading))) {
                Text(if (!safe) "Unavailable with current content settings." else "Connect to load the original image.",
                    color = secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}















