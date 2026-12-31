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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateCentroid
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.res.painterResource
import com.chromora.app.R
import com.chromora.app.rememberChromoraHaptics
import com.chromora.app.ChromoraLoadingBar
import com.chromora.app.BottomPill
import com.chromora.app.DockOrb
import com.chromora.app.DockOrbAction
import com.chromora.app.DiscoveryHint
import com.chromora.app.rememberDockBackdrop
import com.chromora.app.dockBackdropSource
import com.chromora.app.DockBackdrop
import com.chromora.app.LiquidDockBackdrop
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.math.abs

private data class ViewerImageKey(val id: String, val source: Any)

internal fun viewerNeedsWindowProtection(detailKnown: Boolean, purity: Purity, sensitiveNeighbor: Boolean, sensitiveBrowseVisible: Boolean): Boolean =
    !detailKnown || purity != Purity.SFW || sensitiveNeighbor || sensitiveBrowseVisible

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
    isFavorite: Boolean, onToggleFavorite: (Wallpaper) -> Unit, favoriteError: String?,
    onSelect: (String) -> Unit, onClose: () -> Unit, onTagSearch: (WallpaperTag) -> Unit,
    savedItemUri: android.net.Uri? = null, savedItemUris: Map<String, android.net.Uri> = emptyMap(),
    localRatingOverrides: Map<String, Purity> = emptyMap(),
    onReviewRating: (() -> Unit)? = null,
    setWindowProtection: (Boolean) -> Unit,
    originBounds: Rect? = null, onPrepareClose: () -> Unit = {}, onDismissDragChange: (Boolean) -> Unit = {}, browseSensitiveVisible: Boolean = false,
    selectedTab: String = "Home", onNavigate: ((String) -> Unit)? = null,
    model: ViewerViewModel = viewModel(), fromLibrary: Boolean = false) {
    val modelState by model.state.collectAsStateWithLifecycle()
    val localOnly = id.startsWith("local:") && savedItemUri != null
    val state = if (localOnly) ViewerState(id = id, detail = items.firstOrNull { it.id == id }?.let { localViewerDetail(it) }) else modelState.takeIf { it.id == id } ?: ViewerState(id = id, loading = true)
    val dockBackdrop = rememberDockBackdrop(settings.dockGlassStyle != "Solid")
    val haptics = rememberChromoraHaptics()
    val context = LocalContext.current
    val share: () -> Unit = {
        wallpaperShareLink(id)?.let { link ->
            try {
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link)
                context.startActivity(Intent.createChooser(intent, "Share wallpaper link"))
            } catch (_: Exception) { model.message("No app is available to share this link.") }
        }
    }
    // Keep the current and previous decoded images across the page handoff. Coil's
    // memory cache can evict large originals before a newly composed request runs.
    val displayedImages = remember { LruCache<ViewerImageKey, Painter>(2) }
    LaunchedEffect(id, state.downloading, savedItemUri) { if (!localOnly && !state.downloading) model.open(id, items.firstOrNull { it.id == id }, localAvailable = savedItemUri != null) }
    val detail = state.detail ?: model.cachedDetail(id) ?: items.firstOrNull { it.id == id }?.let {
        localViewerDetail(it)
    }
    val savedUri = state.savedUri ?: savedItemUri
    var decodedLocalSize by remember(id, savedUri) { mutableStateOf(IntSize.Zero) }
    val localItem = items.firstOrNull { it.id == id }
    val localWidth = if (decodedLocalSize.width > 0 && decodedLocalSize.height > 0) decodedLocalSize.width else localItem?.width ?: 0
    val localHeight = if (decodedLocalSize.width > 0 && decodedLocalSize.height > 0) decodedLocalSize.height else localItem?.height ?: 0
    val geometryWallpaper = detail?.wallpaper?.let { if (savedUri != null) withLocalDimensions(it, localWidth, localHeight) else it }
    val imageWidth = geometryWallpaper?.width ?: 0
    val imageHeight = geometryWallpaper?.height ?: 0
    val localPurity = items.firstOrNull { it.id == id }?.purity
    val displayPurity = if (savedUri != null) localPurity ?: Purity.UNKNOWN else localRatingOverrides[id] ?: detail?.wallpaper?.purity ?: Purity.UNKNOWN
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.download(allowed = true, authenticated = allowNsfw)
    }
    val index = items.indexOfFirst { it.id == id }
    LaunchedEffect(id, items, allowNsfw, settings.preloadMode) { model.watchPreloads(items.filterNot { it.id.startsWith("local:") }, id, allowNsfw, settings.preloadMode) }
    var applyUri by remember(id) { mutableStateOf<android.net.Uri?>(null) }
    var preparingApply by remember(id) { mutableStateOf(false) }
    val applyScope = rememberCoroutineScope()
    DisposableEffect(applyUri) {
        val temporaryUri = applyUri
        onDispose { if (temporaryUri != null) model.releaseApply(temporaryUri) }
    }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var detailsExpanded by rememberSaveable(id) { mutableStateOf(false) }
    val privacy = PrivacyOptions(settings.blurSketchy, settings.blurNsfw, settings.blurUnknown)
    val canViewNsfw = allowNsfw || fromLibrary
    val ratingAllowed = displayPurity != Purity.NSFW || canViewNsfw
    val imageVisible = detail != null && (displayPurity != Purity.UNKNOWN || savedUri != null) && ratingAllowed
    var fitHeight by rememberSaveable(id) { mutableStateOf(false) }
    var zoom by remember(id) { mutableFloatStateOf(1f) }
    var panX by remember(id) { mutableFloatStateOf(0f) }
    var panY by remember(id) { mutableFloatStateOf(0f) }
    var fitAnimation by remember(id) { mutableStateOf<Job?>(null) }
    var panFling by remember(id) { mutableStateOf<Job?>(null) }
    var fitTarget by remember(id) { mutableStateOf(fitHeight) }
    DisposableEffect(id) { onDispose { fitAnimation?.cancel(); panFling?.cancel() } }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var viewerWidth by remember { mutableIntStateOf(0) }
    var dragDirection by remember(id) { mutableIntStateOf(0) }
    var navigating by remember(id) { mutableStateOf(false) }
    val dragOffset = remember(id) { mutableFloatStateOf(0f) }
    val dismissOffset = remember(id) { mutableFloatStateOf(0f) }
    var dismissReset by remember(id) { mutableStateOf<Job?>(null) }
    val slideScope = rememberCoroutineScope()
    val animateViewer = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()
    val panDecay = rememberSplineBasedDecay<Float>()
    val openingId = remember { id }
    var openingViewport by remember { mutableStateOf(IntSize.Zero) }
    var currentViewport by remember { mutableStateOf(IntSize.Zero) }
    val entryProgress = remember { Animatable(if (animateViewer && originBounds != null) 0f else 1f) }
    val exitProgress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    fun resetDismissDrag() {
        dismissReset?.cancel()
        if (!animateViewer) { dismissOffset.floatValue = 0f; onDismissDragChange(false) }
        else dismissReset = slideScope.launch {
            Animatable(dismissOffset.floatValue).animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 650f)) { dismissOffset.floatValue = value }
            onDismissDragChange(false)
        }
    }
    LaunchedEffect(animateViewer) {
        if (animateViewer && originBounds != null) entryProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        else entryProgress.snapTo(1f)
    }
    fun closeViewer() {
        if (closing) return
        panFling?.cancel()
        dismissReset?.cancel()
        closing = true
        if (!animateViewer) { onClose(); return }
        onPrepareClose()
        if (originBounds != null && id == openingId && openingViewport == currentViewport) {
            slideScope.launch { entryProgress.animateTo(0f, tween(260, easing = FastOutSlowInEasing)); onClose() }
        } else {
            slideScope.launch { exitProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing)); onClose() }
        }
    }
    fun settleSwipe() {
        if (navigating) return
        val target = if (state.downloading || preparingApply) null else swipeTarget(dragOffset.floatValue, viewerWidth, index, items.size)
        navigating = true
        slideScope.launch {
            val destination = if (target == null) 0f else if (target > index) -viewerWidth.toFloat() else viewerWidth.toFloat()
            if (animateViewer) {
                Animatable(dragOffset.floatValue).animateTo(destination, spring(dampingRatio = 0.88f, stiffness = 650f)) { dragOffset.floatValue = value }
            } else dragOffset.floatValue = destination
            if (target != null) { haptics.click(); onSelect(items[target].id) } else { dragDirection = 0; navigating = false }
        }
    }
    fun limitsFor(scale: Float): PanLimits = detail?.let {
        panLimits(previewSize.width, previewSize.height, imageWidth, imageHeight, fitHeight, scale)
    } ?: PanLimits(0f, 0f)
    val limits = limitsFor(zoom)
    LaunchedEffect(limits, fitHeight) {
        panFling?.cancel()
        panX = panX.coerceIn(-limits.x, limits.x)
        panY = panY.coerceIn(-limits.y, limits.y)
    }
    BackHandler(onBack = ::closeViewer)
    BackHandler(enabled = detailsExpanded && controlsVisible) { detailsExpanded = false }
    val neighbor = items.getOrNull(index + dragDirection).takeIf { dragDirection != 0 }
    val neighborDetail = neighbor?.let { model.cachedDetail(it.id) }
    val sensitiveNeighbor = neighbor != null && (neighbor.purity != Purity.SFW || (neighborDetail != null && neighborDetail.wallpaper.purity != Purity.SFW))
    val showViewerControls = controlsVisible && dismissOffset.floatValue <= 0f && !closing
    SideEffect { setWindowProtection(viewerNeedsWindowProtection(detail != null, displayPurity, sensitiveNeighbor, browseSensitiveVisible)) }
    Box(Modifier.fillMaxSize().testTag("viewer-gesture-input").background(Color.Black.copy(alpha = viewerBackdropAlpha(dismissOffset.floatValue, currentViewport.height, if (closing && originBounds != null && id == openingId && openingViewport == currentViewport) entryProgress.value else 1f, exitProgress.value)))
                        .pointerInput(id, index, state.downloading, preparingApply, items.size, previewSize, imageWidth, imageHeight, animateViewer, imageVisible, detailsExpanded, applyUri) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (detail == null || !imageVisible || detailsExpanded || applyUri != null) return@awaitEachGesture
                                panFling?.cancel()
                                dismissReset?.cancel()
                                dismissOffset.floatValue = 0f
                                val velocity = VelocityTracker()
                                velocity.addPosition(down.uptimeMillis, down.position)
                                var swipe = 0f
                                var verticalSwipe = 0f
                                var gestureAxis = 0 // 1 = horizontal, 2 = vertical
                                var multiTouch = false
                                var panning = false
                                var gestureFinished = false
                                var revealedBrowse = false
                                try {
                                do {
                                    val event = awaitPointerEvent()
                                    event.changes.firstOrNull { it.id == down.id }?.let { velocity.addPosition(it.uptimeMillis, it.position) }
                                    val pressed = event.changes.count { it.pressed }
                                    if (pressed >= 2) multiTouch = true
                                    val movement = event.calculatePan()
                                    val effectiveScale = zoom * if (fitHeight) heightFitRatio(previewSize.width, previewSize.height, imageWidth, imageHeight) else 1f
                                    if (multiTouch || effectiveScale > 1.001f) {
                                        if (dismissOffset.floatValue != 0f) { dismissOffset.floatValue = 0f; onDismissDragChange(false); revealedBrowse = false }
                                        if (!multiTouch && movement != androidx.compose.ui.geometry.Offset.Zero) panning = true
                                        if (fitAnimation?.isActive == true && (pressed >= 2 || movement != androidx.compose.ui.geometry.Offset.Zero)) {
                                            fitAnimation?.cancel()
                                            fitAnimation = null
                                            fitTarget = fitHeight
                                        }
                                        if (multiTouch && dragOffset.floatValue != 0f) { dragOffset.floatValue = 0f; dragDirection = 0 }
                                        val fitRatio = heightFitRatio(previewSize.width, previewSize.height, imageWidth, imageHeight)
                                        val oldScale = zoom * if (fitHeight) fitRatio else 1f
                                        val zoomChange = if (pressed >= 2) event.calculateZoom() else 1f
                                        val maxScale = viewerMaxZoom(previewSize.width, previewSize.height, imageWidth, imageHeight, false)
                                        val newScale = (oldScale * zoomChange).coerceIn(1f, maxScale)
                                        if (fitHeight && zoomChange < 1f && newScale < fitRatio + 0.0001f) { fitHeight = false; fitTarget = false }
                                        val updatedZoom = newScale / if (fitHeight) fitRatio else 1f
                                        zoom = updatedZoom
                                        val bounds = limitsFor(updatedZoom)
                                        val centroid = event.calculateCentroid(useCurrent = false)
                                        val scaleChange = newScale / oldScale
                                        if (centroid.isSpecified) {
                                            panX = anchoredPan(panX, centroid.x, previewSize.width / 2f, movement.x, scaleChange, bounds.x)
                                            panY = anchoredPan(panY, centroid.y, previewSize.height / 2f, movement.y, scaleChange, bounds.y)
                                        }
                                    } else if (!navigating && !closing && !state.downloading && !preparingApply && viewerWidth > 0) {
                                        swipe += movement.x
                                        verticalSwipe += movement.y
                                        if (gestureAxis == 0 && maxOf(abs(swipe), abs(verticalSwipe)) > viewConfiguration.touchSlop) {
                                            gestureAxis = if (abs(swipe) > abs(verticalSwipe)) 1 else 2
                                        }
                                        if (gestureAxis == 1) {
                                            val adjusted = swipe - kotlin.math.sign(swipe) * viewConfiguration.touchSlop
                                            val lower = if (index >= 0 && index < items.lastIndex) -viewerWidth.toFloat() else 0f
                                            val upper = if (index > 0) viewerWidth.toFloat() else 0f
                                            dragOffset.floatValue = adjusted.coerceIn(lower, upper)
                                            dragDirection = when { dragOffset.floatValue < 0f -> 1; dragOffset.floatValue > 0f -> -1; else -> 0 }
                                        } else if (gestureAxis == 2) {
                                            dismissOffset.floatValue = (verticalSwipe - viewConfiguration.touchSlop).coerceAtLeast(0f)
                                            if (dismissOffset.floatValue > 0f && !revealedBrowse) { revealedBrowse = true; onDismissDragChange(true) }
                                        }
                                    }
                                    if (movement != androidx.compose.ui.geometry.Offset.Zero || pressed >= 2) event.changes.forEach { if (it.pressed) it.consume() }
                                } while (event.changes.any { it.pressed })
                                if (!multiTouch && gestureAxis == 2 && verticalSwipe > viewConfiguration.touchSlop) {
                                    haptics.click(); closeViewer()
                                } else if (gestureAxis == 2) resetDismissDrag()
                                else if (!multiTouch && dragOffset.floatValue != 0f) settleSwipe()
                                else if (!multiTouch && panning && animateViewer) {
                                    val speed = velocity.calculateVelocity()
                                    val bounds = limitsFor(zoom)
                                    panFling = slideScope.launch {
                                        launch {
                                            val animation = Animatable(panX)
                                            animation.updateBounds(-bounds.x, bounds.x)
                                            animation.animateDecay(speed.x, panDecay) { panX = value }
                                        }
                                        launch {
                                            val animation = Animatable(panY)
                                            animation.updateBounds(-bounds.y, bounds.y)
                                            animation.animateDecay(speed.y, panDecay) { panY = value }
                                        }
                                    }
                                }
                                gestureFinished = true
                                } finally {
                                    if (!gestureFinished && !closing) { dismissOffset.floatValue = 0f; onDismissDragChange(false) }
                                }
                            }
                        }) {
    Surface(Modifier.fillMaxSize().onSizeChanged {
        currentViewport = it
        if (openingViewport == IntSize.Zero) openingViewport = it
    }.graphicsLayer {
        alpha = 1f - exitProgress.value
        val returnFraction = if (closing && originBounds != null && id == openingId && openingViewport == currentViewport) entryProgress.value else 1f
        val dragScale = 1f - (1f - viewerDragScale(dismissOffset.floatValue, currentViewport.height)) * returnFraction
        scaleX = dragScale
        scaleY = dragScale
        translationY = dismissOffset.floatValue * returnFraction + size.height * 0.12f * exitProgress.value
        val origin = originBounds
        if (origin != null && size.width > 0f && size.height > 0f && id == openingId && openingViewport == currentViewport) {
            val fraction = if (animateViewer) entryProgress.value else 1f
            scaleX *= (origin.width / size.width).coerceIn(0.01f, 1f) * (1f - fraction) + fraction
            scaleY *= (origin.height / size.height).coerceIn(0.01f, 1f) * (1f - fraction) + fraction
            translationX = (origin.center.x - size.width / 2f) * (1f - fraction)
            translationY += (origin.center.y - size.height / 2f) * (1f - fraction)
        }
    }.testTag("viewer-dragged-image"), color = Color.Transparent, contentColor = Color.White) {
            Box(Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = showViewerControls, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).zIndex(2f),
                    enter = if (animateViewer) fadeIn() else EnterTransition.None, exit = if (animateViewer) fadeOut() else ExitTransition.None) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    if (onReviewRating != null) {
                        Surface(shape = CircleShape, color = Color(0xD91B1C25), contentColor = Color.White) {
                            RatingWarningButton(displayPurity, animateViewer, onClick = onReviewRating)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Surface(shape = CircleShape, color = Color(0xD91B1C25), contentColor = Color.White) {
                        IconButton(onClick = { haptics.click(); closeViewer() }) { Icon(painterResource(R.drawable.ic_close), contentDescription = "Close viewer", tint = Color.White) }
                    }
                }
                }
                Box(Modifier.fillMaxSize().dockBackdropSource(dockBackdrop).onSizeChanged { viewerWidth = it.width }.clipToBounds()) {
                if (neighbor != null) {
                    val neighborPurity = if (savedItemUris[neighbor.id] != null) neighbor.purity else localRatingOverrides[neighbor.id] ?: neighborDetail?.wallpaper?.purity ?: neighbor.purity
                    val neighborUrl = trustedOriginalUrl(neighborDetail?.originalUrl)
                    val neighborImage: Any? = savedItemUris[neighbor.id] ?: neighborUrl
                    Column(Modifier.fillMaxSize().graphicsLayer {
                        val distance = if (viewerWidth > 0) (kotlin.math.abs(dragOffset.floatValue) / viewerWidth).coerceIn(0f, 1f) else 0f
                        translationX = dragOffset.floatValue + dragDirection * viewerWidth.toFloat()
                        val scale = if (animateViewer) 0.96f + 0.04f * distance else 1f
                        scaleX = scale; scaleY = scale
                    }.background(Color.Black)) {
                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            ProtectedImageGate(purity = neighborPurity, allowed = neighborPurity != Purity.NSFW || canViewNsfw, options = privacy, viewer = true, localFile = savedItemUris[neighbor.id] != null) {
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
                Box(Modifier.fillMaxSize().graphicsLayer {
                    translationX = dragOffset.floatValue
                    val distance = if (viewerWidth > 0) (kotlin.math.abs(dragOffset.floatValue) / viewerWidth).coerceIn(0f, 1f) else 0f
                    val scale = if (animateViewer) 1f - 0.035f * distance else 1f
                    scaleX = scale; scaleY = scale
                }) {
                if (detail == null && state.loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { DelayedViewerLoadingBar(true, animateViewer, iconTheme = settings.selectedAppIcon) }
                } else if (detail == null && state.error != null) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!); Button(onClick = model::retry) { Text("Retry") }
                    }
                } else if (detail != null) {
                    val original = trustedOriginalUrl(detail.originalUrl)
                    val imageSource: Any? = savedUri ?: original
                    Box(Modifier.fillMaxSize().testTag("viewer-image-gesture").onSizeChanged { previewSize = it }
                        .pointerInput(id, imageVisible, imageWidth, imageHeight, previewSize, animateViewer) {
                            detectTapGestures(onTap = { controlsVisible = !controlsVisible }, onDoubleTap = { tap ->
                                panFling?.cancel()
                                if (imageVisible) {
                                    val wasAnimating = fitAnimation?.isActive == true
                                    val nextFitHeight = if (wasAnimating) !fitTarget else !fitHeight
                                    val fitRatio = heightFitRatio(previewSize.width, previewSize.height, imageWidth, imageHeight)
                                    val startScale = zoom * if (fitHeight) fitRatio else 1f
                                    val startPanX = panX
                                    val startPanY = panY
                                    val targetScale = if (nextFitHeight) fitRatio else 1f
                                    val targetLimits = panLimits(previewSize.width, previewSize.height,
                                        imageWidth, imageHeight, nextFitHeight, 1f)
                                    val scaleChange = targetScale / startScale.coerceAtLeast(0.001f)
                                    val targetPanX = if (nextFitHeight) centeredTapPan(startPanX, tap.x, previewSize.width / 2f, scaleChange, targetLimits.x) else 0f
                                    val targetPanY = if (nextFitHeight) centeredTapPan(startPanY, tap.y, previewSize.height / 2f, scaleChange, targetLimits.y) else 0f
                                    fitAnimation?.cancel()
                                    fitTarget = nextFitHeight
                                    // Animate using fit-to-screen units so the scale stays continuous when the mode changes.
                                    fitHeight = false
                                    zoom = startScale
                                    if (!animateViewer) {
                                        fitHeight = nextFitHeight; zoom = 1f; panX = targetPanX; panY = targetPanY
                                    } else fitAnimation = slideScope.launch {
                                        animateViewerFit(ViewerTransform(startScale, startPanX, startPanY),
                                            ViewerTransform(targetScale, targetPanX, targetPanY)) { frame ->
                                            zoom = frame.scale
                                            panX = frame.panX
                                            panY = frame.panY
                                        }
                                        fitHeight = nextFitHeight; zoom = 1f; panX = targetPanX; panY = targetPanY
                                    }
                                }
                            })
                        }, contentAlignment = Alignment.Center) {
                        ProtectedImageGate(purity = displayPurity, allowed = ratingAllowed, options = privacy,
                            viewer = true, localFile = savedUri != null) {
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
                                    onLoading = { loadingOriginal = true; originalFailed = false }, onSuccess = { result ->
                                        displayedImages.put(imageKey, result.painter); loadingOriginal = false
                                        val size = result.painter.intrinsicSize
                                        if (savedUri != null && size.isSpecified && size.width.isFinite() && size.height.isFinite() && size.width >= 1f && size.height >= 1f)
                                            decodedLocalSize = IntSize(size.width.toInt(), size.height.toInt())
                                    }, onError = { loadingOriginal = false; originalFailed = displayed == null })
                            }
                            DelayedViewerLoadingBar(loadingOriginal && displayed == null, animateViewer, Modifier.align(Alignment.Center), settings.selectedAppIcon)
                            if (originalFailed) Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (savedUri != null) "Could not open the saved image." else "Full-resolution image unavailable. It may not be cached.",
                                    color = Color.White, style = MaterialTheme.typography.bodySmall)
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
                    val safe = MediaPolicy.mayDownload(displayPurity, true, allowNsfw) && (savedUri != null || MediaPolicy.mayDownload(detail.wallpaper.purity, true, allowNsfw))
                    val originalAvailable = savedUri != null || trustedOriginalUrl(detail.originalUrl) != null
                    val download: () -> Unit = {
                        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else model.download(allowed = true, authenticated = allowNsfw)
                    }
                    val apply: () -> Unit = {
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
                    }
                    val canDownload = safe && originalAvailable && savedUri == null && !state.downloading
                    val canApply = safe && originalAvailable && !state.downloading && !preparingApply
                    if (showViewerControls && onNavigate != null && !detailsExpanded && applyUri == null) {
                        DiscoveryHint("viewer_actions",
                            "Tap options to like, download, set or share when available.",
                            Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, bottom = 80.dp).zIndex(2f))
                    }
                    if (showViewerControls && detailsExpanded) Box(Modifier.fillMaxSize().zIndex(1f)
                        .clickable(interactionSource = null, indication = null) { detailsExpanded = false })
                    AnimatedVisibility(visible = showViewerControls, modifier = Modifier.align(Alignment.TopStart)
                        .statusBarsPadding().padding(start = 16.dp, top = 8.dp).zIndex(2f),
                        enter = if (animateViewer) fadeIn() else EnterTransition.None,
                        exit = if (animateViewer) fadeOut() else ExitTransition.None) {
                        ViewerDetailsPanel(detail = detail.copy(wallpaper = detail.wallpaper.copy(purity = displayPurity)), state = state, expanded = detailsExpanded,
                            onExpandedChange = { detailsExpanded = it },
                            safe = safe, originalAvailable = originalAvailable, downloaded = savedItemUri != null, favoriteError = favoriteError, animate = animateViewer, glassStyle = settings.dockGlassStyle, frost = settings.dockFrost, refraction = settings.dockRefraction, backdrop = dockBackdrop,
                            onTagSearch = onTagSearch, onRetry = model::retry)
                    }
                    if (onNavigate != null) AnimatedVisibility(visible = showViewerControls,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp).zIndex(2f),
                        enter = if (animateViewer) fadeIn() else EnterTransition.None, exit = if (animateViewer) fadeOut() else ExitTransition.None) {
                        BottomPill(selected = selectedTab, onHome = { onNavigate("Home") }, onLibrary = { onNavigate("Library") },
                            onSettings = { onNavigate("Settings") }, motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(), orbLeading = settings.dockOrbLeading, backdrop = dockBackdrop, glassStyle = settings.dockGlassStyle, frost = settings.dockFrost, refraction = settings.dockRefraction, tint = settings.dockTint,
                            orb = DockOrb("Wallpaper options", R.drawable.ic_wallpaper_actions, {}, listOf(
                                DockOrbAction(if (localOnly) "Likes unavailable for this local file" else if (isFavorite) "Remove from local favorites" else "Add to local favorites", if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border, enabled = !localOnly) { onToggleFavorite(detail.wallpaper) },
                                DockOrbAction(if (savedUri != null) "Wallpaper downloaded" else "Download wallpaper", R.drawable.ic_download, enabled = canDownload, onClick = download),
                                DockOrbAction("Set wallpaper", R.drawable.ic_wallpaper, enabled = canApply, onClick = apply),
                                DockOrbAction(if (savedUri != null) "Share image" else "Share wallpaper link", R.drawable.ic_share, enabled = if (savedUri != null) safe else wallpaperShareLink(id) != null) { if (savedUri != null) { try { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(context.contentResolver.getType(savedUri) ?: "image/*").putExtra(Intent.EXTRA_STREAM, savedUri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share image")) } catch (_: Exception) { model.message("Could not share this image.") } } else share() }),
                                opensMenuOnTap = true))
                    }
                }
                if (onNavigate != null && (detail == null || !imageVisible)) {
                    AnimatedVisibility(visible = showViewerControls,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp).zIndex(2f),
                        enter = if (animateViewer) fadeIn() else EnterTransition.None, exit = if (animateViewer) fadeOut() else ExitTransition.None) {
                        BottomPill(selected = selectedTab, onHome = { onNavigate("Home") }, onLibrary = { onNavigate("Library") },
                            onSettings = { onNavigate("Settings") }, motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(), orbLeading = settings.dockOrbLeading, backdrop = dockBackdrop, glassStyle = settings.dockGlassStyle, frost = settings.dockFrost, refraction = settings.dockRefraction, tint = settings.dockTint)
                    }
                }
            }
    }
    }
    val selectedApplyUri = applyUri
    if (selectedApplyUri != null && detail != null && imageVisible) WallpaperApplyDialog(uri = selectedApplyUri,
        sensitive = displayPurity != Purity.SFW, onClose = { applyUri = null }, onApplied = { model.message("Wallpaper applied.") },
        enableRotation = settings.experimentalRotation, dockSettings = settings)
}

internal fun wallpaperShareLink(id: String): String? = id.takeIf { it.matches(Regex("[a-zA-Z0-9]{6}")) }?.let { "https://wallhaven.cc/w/$it" }

internal fun viewerBackdropAlpha(drag: Float, height: Int, returnFraction: Float, exitFraction: Float): Float {
    val dragFraction = if (height > 0) (drag / (height * 0.6f)).coerceIn(0f, 1f) else 0f
    return ((1f - 0.85f * dragFraction) * returnFraction * (1f - exitFraction)).coerceIn(0f, 1f)
}

internal fun viewerDragScale(drag: Float, height: Int): Float =
    if (height > 0) 1f - 0.18f * (drag / (height * 0.35f)).coerceIn(0f, 1f) else 1f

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
    onExpandedChange: (Boolean) -> Unit, safe: Boolean,
    originalAvailable: Boolean, downloaded: Boolean, favoriteError: String?, animate: Boolean, glassStyle: String = "Solid", frost: Int = 0, refraction: Int = 50, backdrop: DockBackdrop? = null,
    onTagSearch: (WallpaperTag) -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberChromoraHaptics()
    val format = when (detail.mime) { "image/jpeg" -> "JPEG"; "image/png" -> "PNG"; else -> null }
    val dimensions = if (detail.wallpaper.width > 0 && detail.wallpaper.height > 0)
        "${detail.wallpaper.width} × ${detail.wallpaper.height}" else "Wallpaper"
    val secondary = Color(0xFFBFC1CC)
    var handleDrag by remember { mutableFloatStateOf(0f) }
    Surface(modifier = if (expanded) Modifier.widthIn(max = 280.dp).fillMaxWidth() else Modifier.widthIn(max = 240.dp), shape = RoundedCornerShape(22.dp),
        color = Color.Transparent, contentColor = Color.White, shadowElevation = 6.dp) {
        Box {
        if (glassStyle != "Solid") LiquidDockBackdrop(backdrop, Color(0xFF1B1C25), Modifier.matchParentSize(), frost = frost, refraction = refraction)
        val scrim = if (glassStyle == "Glass") 0.58f else 0.72f
        Column(Modifier.background(Color(0xFF1B1C25).copy(alpha = scrim)).then(if (animate) Modifier.animateContentSize() else Modifier).padding(horizontal = 16.dp, vertical = 4.dp)) {
            Column(Modifier.semantics { contentDescription = if (expanded) "Collapse details" else "Expand details" }.clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse details" else "Expand details") {
                haptics.click(); onExpandedChange(!expanded)
            }.pointerInput(expanded) {
                detectVerticalDragGestures(onDragStart = { handleDrag = 0f }, onVerticalDrag = { change, amount ->
                    handleDrag += amount; change.consume()
                }, onDragEnd = {
                    if (handleDrag > 24f) { haptics.click(); onExpandedChange(true) }
                    else if (handleDrag < -24f) { haptics.click(); onExpandedChange(false) }
                    handleDrag = 0f
                })
            }.heightIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_info), contentDescription = null, modifier = Modifier.size(20.dp), tint = secondary)
                    Spacer(Modifier.width(8.dp))
                    Text(dimensions, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    if (detail.wallpaper.purity == Purity.SKETCHY || detail.wallpaper.purity == Purity.NSFW) {
                        val rating = ratingColors(detail.wallpaper.purity)
                        Spacer(Modifier.width(10.dp))
                        Surface(color = rating.background, contentColor = rating.foreground, shape = CircleShape) {
                            Text(detail.wallpaper.purity.name, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val filename = detail.originalUrl?.let { android.net.Uri.parse(it).lastPathSegment }?.takeIf { it.isNotBlank() } ?: detail.wallpaper.id
                    format?.let { Text("Format: $it", color = secondary, style = MaterialTheme.typography.bodySmall) }
                    detail.fileSize?.let { Text("File size: ${android.text.format.Formatter.formatShortFileSize(context, it)}", color = secondary, style = MaterialTheme.typography.bodySmall) }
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
                        val tagScroll = rememberScrollState()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Tags", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                                modifier = Modifier.size(16.dp).graphicsLayer { alpha = if (tagScroll.canScrollForward) 1f else 0f }, tint = secondary)
                        }
                        Row(Modifier.horizontalScroll(tagScroll), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
            AnimatedVisibility(visible = state.downloading,
                enter = if (animate) fadeIn(tween(150)) + slideInVertically(tween(180)) { -it / 3 } else EnterTransition.None,
                exit = if (animate) fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 3 } else ExitTransition.None) {
                Column {
                    Text(state.progress?.let { "Downloading $it%" } ?: "Downloading…", color = secondary, style = MaterialTheme.typography.bodySmall)
                    val progress = state.progress
                    val smoothProgress by animateFloatAsState((progress ?: 0).coerceIn(0, 100) / 100f,
                        if (animate) tween(220) else tween(0), label = "download progress")
                    if (progress == null) {
                        if (animate) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp))
                    } else LinearProgressIndicator(progress = { if (animate) smoothProgress else progress.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                }
            }
            AnimatedVisibility(visible = state.savedUri != null && !state.downloading,
                enter = if (animate) fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 3 } else EnterTransition.None,
                exit = if (animate) fadeOut(tween(120)) else ExitTransition.None) {
                Text("Download complete", color = MaterialTheme.colorScheme.primaryContainer, style = MaterialTheme.typography.labelMedium)
            }
            if (!downloaded && state.savedUri == null && !state.downloading && (!safe || (!originalAvailable && !state.loading))) {
                Text(if (!safe) "Unavailable with current content settings." else "Connect to load the original image.",
                    color = secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
        }
    }
}















