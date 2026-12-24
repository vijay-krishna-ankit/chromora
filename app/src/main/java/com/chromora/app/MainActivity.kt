package com.chromora.app

import android.os.Bundle
import android.net.Uri
import android.os.Build
import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import android.view.WindowManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.content.ContextCompat
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.selected as semanticsSelected
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.chromora.app.data.Filters
import com.chromora.app.data.SearchMode
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.originalThumbnailUrl
import com.chromora.app.data.fallbackThumbnailUrl
import com.chromora.app.data.wallpaperTileRatio
import com.chromora.app.explore.ExploreViewModel
import com.chromora.app.viewer.WallpaperViewer
import com.chromora.app.viewer.ViewerDetailsPanel
import com.chromora.app.viewer.ViewerState
import com.chromora.app.data.WallpaperDetail
import androidx.compose.ui.zIndex
import com.chromora.app.viewer.WallpaperApplyDialog
import com.chromora.app.account.AccountViewModel
import com.chromora.app.privacy.ProtectedImageGate
import com.chromora.app.privacy.ratingColors
import com.chromora.app.data.Purity
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.settings.SettingsScreen
import com.chromora.app.settings.SettingsSection
import com.chromora.app.settings.SettingsViewModel
import com.chromora.app.settings.AppSettings
import com.chromora.app.settings.presetColorScheme
import com.chromora.app.settings.colorContrast
import com.chromora.app.settings.improveTonalButtons
import com.chromora.app.settings.animatedThemeAccents
import com.chromora.app.settings.resolveThemeSurfaces
import com.chromora.app.settings.ThemeGradientBackground
import com.chromora.app.settings.legacyThemePoints
import com.chromora.app.saved.SavedViewModel
import com.chromora.app.viewer.DownloadsViewModel
import com.chromora.app.viewer.DownloadedImage
import com.chromora.app.viewer.RatingWarningButton
import com.chromora.app.viewer.downloadJobId
import com.chromora.app.viewer.DOWNLOAD_PROGRESS
import androidx.work.WorkInfo
import dagger.hilt.android.AndroidEntryPoint

private val LexendFontFamily = FontFamily(Font(R.font.lexend, weight = FontWeight.Normal))
private val ChromoraShapes = Shapes(small = CircleShape)
private val LexendTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = LexendFontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = LexendFontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = LexendFontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = LexendFontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = LexendFontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = LexendFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = LexendFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = LexendFontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = LexendFontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = LexendFontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = LexendFontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = LexendFontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = LexendFontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = LexendFontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = LexendFontFamily)
    )
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val pendingDeepLink = mutableStateOf<String?>(null)
    private val appLockEnabledState = mutableStateOf(false)
    private val appUnlockedState = mutableStateOf(true)
    private val appLockSettingInitialized = mutableStateOf(false)
    private val showingRecentsCover = mutableStateOf(false)
    private var authPromptActive = false
    private var needsUnlockOnResume = false
    private var contentRequiresSecureWindow = false
    private var pendingSecureClear: Runnable? = null
    private var recentsCoverReady = false

    private fun setContentWindowProtection(required: Boolean) {
        contentRequiresSecureWindow = required
        updateAppLockPrivacy()
    }

    private fun requiresSecureWindow(): Boolean {
        if (recentsCoverReady && showingRecentsCover.value && appLockEnabledState.value) return false
        return contentRequiresSecureWindow || (appLockEnabledState.value &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !appUnlockedState.value))
    }

    private fun updateAppLockPrivacy() {
        if (requiresSecureWindow()) {
            pendingSecureClear?.let { window.decorView.viewTreeObserver.unregisterFrameCommitCallback(it) }
            pendingSecureClear = null
            if (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE == 0) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        } else if (pendingSecureClear == null && window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0) {
            // Retain protection until the replacement frame has been submitted to the renderer.
            val decor = window.decorView
            if (!decor.isHardwareAccelerated) return
            val request = object : Runnable {
                override fun run() {
                    if (pendingSecureClear !== this) return
                    pendingSecureClear = null
                    if (!requiresSecureWindow()) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            pendingSecureClear = request
            decor.viewTreeObserver.registerFrameCommitCallback(request)
            decor.invalidate()
        }
    }

    private fun observeInitialAppLock(enabled: Boolean) {
        appLockSettingInitialized.value = true
        appLockEnabledState.value = enabled
        if (enabled) {
            appUnlockedState.value = false
            updateAppLockPrivacy()
            window.decorView.post { authenticateToUnlock() }
        } else {
            appUnlockedState.value = true
            updateAppLockPrivacy()
        }
    }

    private fun requestAppLockChange(enabled: Boolean, settingsModel: SettingsViewModel) {
        if (!deviceHasSecureLock()) {
            Toast.makeText(this, "Set a device PIN, pattern, or password before enabling app lock.", Toast.LENGTH_LONG).show()
            return
        }
        showDeviceAuthentication(
            title = if (enabled) "Turn on app lock" else "Turn off app lock",
            subtitle = "Confirm with your fingerprint or device screen lock"
        ) {
            settingsModel.setAppLock(enabled) { saved ->
                if (saved) {
                    appLockSettingInitialized.value = true
                    appLockEnabledState.value = enabled
                    appUnlockedState.value = true
                    needsUnlockOnResume = false
                    updateAppLockPrivacy()
                } else Toast.makeText(this, "Could not save the app lock setting.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deviceHasSecureLock(): Boolean =
        getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    private fun authenticateToUnlock() {
        if (appUnlockedState.value || authPromptActive || !appLockEnabledState.value) return
        if (!deviceHasSecureLock()) return
        showDeviceAuthentication(
            title = "Unlock Chromora",
            subtitle = "Use your fingerprint or device screen lock"
        ) {
            appUnlockedState.value = true
            needsUnlockOnResume = false
            showingRecentsCover.value = false
            updateAppLockPrivacy()
        }
    }

    private fun showDeviceAuthentication(title: String, subtitle: String, onSuccess: () -> Unit) {
        authPromptActive = true
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                authPromptActive = false
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                authPromptActive = false
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && errorCode != BiometricPrompt.ERROR_CANCELED) {
                    Toast.makeText(this@MainActivity, errString, Toast.LENGTH_LONG).show()
                }
            }
        })
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun openDeviceLockSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
            .onFailure { Toast.makeText(this, "Could not open device security settings.", Toast.LENGTH_LONG).show() }
    }

    override fun onStart() {
        super.onStart()
        if (appLockEnabledState.value) {
            recentsCoverReady = false
            showingRecentsCover.value = false
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (needsUnlockOnResume && !authPromptActive) {
                needsUnlockOnResume = false
                window.decorView.post { authenticateToUnlock() }
            }
        }
    }

    private fun coverBeforeLeaving() {
        if (!appLockEnabledState.value || authPromptActive) return
        if (!showingRecentsCover.value) {
            recentsCoverReady = false
        }
        appUnlockedState.value = false
        needsUnlockOnResume = true
        showingRecentsCover.value = true
        if (!recentsCoverReady) updateAppLockPrivacy()
    }

    override fun onUserLeaveHint() {
        coverBeforeLeaving()
        super.onUserLeaveHint()
    }

    override fun onPause() {
        coverBeforeLeaving()
        super.onPause()
    }

    override fun onStop() {
        if (appLockEnabledState.value && !authPromptActive) {
            appUnlockedState.value = false
            needsUnlockOnResume = true
        }
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLink.value = wallhavenWallpaperIdFromUri(intent?.data)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(true)
        else window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            SideEffect {
                if (showingRecentsCover.value && appLockEnabledState.value) {
                    recentsCoverReady = true
                    updateAppLockPrivacy()
                }
            }
            val settingsModel: SettingsViewModel = viewModel()
            val settings by settingsModel.settings.collectAsStateWithLifecycle()
            val initialSettings by settingsModel.initialSettings.collectAsStateWithLifecycle()
            val huePreview by settingsModel.huePreview.collectAsStateWithLifecycle()
            val gradientPreview by settingsModel.gradientPreview.collectAsStateWithLifecycle()
            val stylePreview by settingsModel.stylePreview.collectAsStateWithLifecycle()
            val displaySettings = if (settings.palette == "Custom") settings.copy(
                gradientPoints = gradientPreview ?: settings.gradientPoints,
                customPoints = gradientPreview?.map { it.hue } ?: settings.customPoints,
                customThemeStyle = stylePreview ?: settings.customThemeStyle) else settings
            val exploreModel: ExploreViewModel = viewModel()
            val exploreState by exploreModel.state.collectAsStateWithLifecycle()
            var splashTimedOut by remember { mutableStateOf(false) }
            var splashMinimumElapsed by remember { mutableStateOf(false) }
            var startupFinished by rememberSaveable { mutableStateOf(false) }
            var viewerId by rememberSaveable { mutableStateOf<String?>(null) }
            val startupCanProceed = appLockSettingInitialized.value && (!appLockEnabledState.value || appUnlockedState.value)
            LaunchedEffect(startupCanProceed, startupFinished) {
                if (startupCanProceed && !startupFinished) {
                    delay(700); splashMinimumElapsed = true
                    delay(1800); splashTimedOut = true
                }
            }
            LaunchedEffect(startupCanProceed, exploreState.page, exploreState.error, splashTimedOut, splashMinimumElapsed) {
                if (startupCanProceed && splashMinimumElapsed && !showStartupSplash(exploreState.page, exploreState.error, splashTimedOut)) startupFinished = true
            }
            val showSplash = !startupFinished
            LaunchedEffect(initialSettings) { initialSettings?.let { observeInitialAppLock(it.appLockEnabled) } }
            ChromoraTheme(if (huePreview != null && settings.palette == "Custom") displaySettings.copy(customHue = huePreview!!) else displaySettings,
                systemBarsLightOverride = when {
                    showSplash -> settings.selectedAppIcon !in listOf(1, 2, 3)
                    viewerId != null && appLockSettingInitialized.value && appUnlockedState.value -> false
                    else -> null
                }) {
                if (!appLockSettingInitialized.value) {
                    ChromoraSplash(animate = settings.motion != "Off", selectedIcon = settings.selectedAppIcon)
                } else if (appLockEnabledState.value && !appUnlockedState.value) {
                    AppLockScreen(deviceHasSecureLock(), onUnlock = ::authenticateToUnlock, onSetupLock = ::openDeviceLockSettings)
                } else if (showSplash) ChromoraSplash(animate = settings.motion != "Off", selectedIcon = settings.selectedAppIcon)
                else ExploreScreen(displaySettings, settingsModel, exploreModel, deepLinkId = pendingDeepLink.value,
                    onDeepLinkConsumed = { id -> if (pendingDeepLink.value == id) pendingDeepLink.value = null },
                    viewerId = viewerId, onViewerIdChange = { viewerId = it },
                    setWindowProtection = ::setContentWindowProtection,
                    onAppLockChange = { enabled -> requestAppLockChange(enabled, settingsModel) })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink.value = wallhavenWallpaperIdFromUri(intent.data)
    }
}

internal fun wallhavenWallpaperIdFromUri(uri: Uri?): String? {
    if (uri?.scheme != "https" || uri.host != "wallhaven.cc" || uri.port != -1 || uri.userInfo != null) return null
    val parts = uri.pathSegments
    return parts.getOrNull(1)?.takeIf { parts.size == 2 && parts[0] == "w" && it.matches(Regex("(?i)^[a-z0-9]{6}$")) }?.lowercase()
}

@Composable
private fun AppLockScreen(hasSecureLock: Boolean, onUnlock: () -> Unit, onSetupLock: () -> Unit) {
    BackHandler(enabled = true) { }
    val fingerprintTint = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(104.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(58.dp)) {
                    val stroke = Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    val cx = size.width / 2f; val cy = size.height / 2f
                    listOf(23f, 17f, 11f).forEach { radius ->
                        val r = radius.dp.toPx()
                        drawArc(fingerprintTint, 205f, 130f, false,
                            Offset(cx - r, cy - r), Size(r * 2, r * 2), style = stroke)
                    }
                    drawArc(fingerprintTint, 250f, 115f, false,
                        Offset(cx - 5.dp.toPx(), cy - 5.dp.toPx()), Size(10.dp.toPx(), 19.dp.toPx()), style = stroke)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Chromora is locked", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                if (hasSecureLock) "Your content is hidden in the app switcher. Authenticate with your fingerprint or device screen lock to continue."
                else "Set up a device screen lock to use app lock.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = if (hasSecureLock) onUnlock else onSetupLock) {
                Text(if (hasSecureLock) "Unlock Chromora" else "Set up device lock")
            }
        }
    }
}

@Composable
private fun ChromoraTheme(settings: AppSettings, systemBarsLightOverride: Boolean? = null, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.appearance) { "Light" -> false; "Dark", "AMOLED" -> true; else -> systemDark }
    val context = LocalContext.current
    val activity = LocalActivity.current
    val view = LocalView.current
    SideEffect {
        activity?.window?.let { window ->
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = systemBarsLightOverride ?: !dark
                isAppearanceLightNavigationBars = systemBarsLightOverride ?: !dark
            }
        }
    }
    val base = if (settings.palette == "System") {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else presetColorScheme(settings.palette, dark, settings.customHue,
        settings.gradientPoints.map { it.hue }.ifEmpty { settings.customPoints }, settings.gradientPoints)
    val surfaces = resolveThemeSurfaces(base, settings.appearance)
    val colors = if (settings.palette == "Cyberpunk") surfaces else improveTonalButtons(surfaces)
    val animatedColors = animatedThemeAccents(colors, settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled())
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.fontScale / 100f)) {
        MaterialTheme(colorScheme = animatedColors, typography = LexendTypography, shapes = ChromoraShapes, content = content)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreScreen(settings: AppSettings, settingsModel: SettingsViewModel, model: ExploreViewModel = viewModel(), deepLinkId: String? = null, onDeepLinkConsumed: (String) -> Unit = {},
    viewerId: String?, onViewerIdChange: (String?) -> Unit, setWindowProtection: (Boolean) -> Unit, onAppLockChange: (Boolean) -> Unit) {
    val dockBackdrop = rememberDockBackdrop(settings.dockGlassStyle != "Solid")
    val dockFrostPreview by settingsModel.dockFrostPreview.collectAsStateWithLifecycle()
    val dockRefractionPreview by settingsModel.dockRefractionPreview.collectAsStateWithLifecycle()
    val state by model.state.collectAsStateWithLifecycle()
    val initialSettings by settingsModel.initialSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberChromoraHaptics()
    val accountModel: AccountViewModel = viewModel()
    val account by accountModel.state.collectAsStateWithLifecycle()
    val savedModel: SavedViewModel = viewModel()
    val favorites by savedModel.favorites.collectAsStateWithLifecycle()
    val savedError by savedModel.error.collectAsStateWithLifecycle()
    val downloadsModel: DownloadsViewModel = viewModel()
    val downloadedImages by downloadsModel.images.collectAsStateWithLifecycle()
    val downloadJobs by downloadsModel.jobs.collectAsStateWithLifecycle()
    val downloadedImageUris = remember(downloadedImages) {
        downloadedImages.mapNotNull { image -> image.wallpaperId?.let { id -> id to image.uri } }.toMap()
    }
    var showDownloadSetup by rememberSaveable { mutableStateOf(false) }
    var downloadFolderError by rememberSaveable { mutableStateOf<String?>(null) }
    val imageReadPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) android.Manifest.permission.READ_MEDIA_IMAGES else android.Manifest.permission.READ_EXTERNAL_STORAGE
    val imageAccessPicker = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        downloadsModel.refresh()
        val fullAccess = ContextCompat.checkSelfPermission(context, imageReadPermission) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val partialAccess = Build.VERSION.SDK_INT >= 34 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!fullAccess) Toast.makeText(context, if (partialAccess) "Only selected images can be found in Pictures/Chromora." else "Existing images may be unavailable. Photo access can be changed in Android app settings.", Toast.LENGTH_LONG).show()
    }
    fun requestExistingImages() {
        if (ContextCompat.checkSelfPermission(context, imageReadPermission) == android.content.pm.PackageManager.PERMISSION_GRANTED) downloadsModel.refresh()
        else imageAccessPicker.launch(if (Build.VERSION.SDK_INT >= 34) arrayOf(imageReadPermission, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) else arrayOf(imageReadPermission))
    }
    fun useDefaultDownloadFolder() {
        settingsModel.downloadFolder(null)
        showDownloadSetup = false
        requestExistingImages()
    }
    LaunchedEffect(initialSettings, settings.downloadFolderSetupComplete) {
        if (initialSettings != null && !settings.downloadFolderSetupComplete) showDownloadSetup = true
    }
    val downloadFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                settingsModel.downloadFolder(uri.toString())
                downloadFolderError = null
                showDownloadSetup = false
            }.onFailure { downloadFolderError = "Chromora could not keep access to that folder. Please choose another folder." }
        }
    }
    var savedOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsSection by rememberSaveable { mutableStateOf(SettingsSection.OVERVIEW) }
    var settingsDefaultsAtOpen by remember { mutableStateOf(settings.defaultFilters) }
    var settingsDefaultsChanged by remember { mutableStateOf(false) }
    var libraryFilter by rememberSaveable { mutableStateOf("Both") }
    LaunchedEffect(libraryFilter) { if (libraryFilter !in listOf("Both", "Liked", "Downloaded")) libraryFilter = "Both" }
    val privacy = PrivacyOptions(settings.blurSketchy, settings.blurNsfw, settings.blurUnknown)
    val hasSensitiveItems = (settingsOpen && settingsSection == SettingsSection.ACCOUNT) ||
        (if (savedOpen) favorites else state.items).any { it.purity != Purity.SFW } ||
        (savedOpen && downloadedImages.any { it.purity != Purity.SFW })
    LaunchedEffect(account.busy, account.connected, state.filters.nsfw) { if (!account.busy && !account.connected && state.filters.nsfw) model.removeNsfw() }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchFilterSection by rememberSaveable { mutableStateOf("") }
    var searchFilterRequest by rememberSaveable { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }
    var viewerOrigin by remember { mutableStateOf<Rect?>(null) }
    var keepBrowseForViewer by remember { mutableStateOf(false) }
    LaunchedEffect(viewerId, keepBrowseForViewer) { if (viewerId != null && keepBrowseForViewer) { delay(320); keepBrowseForViewer = false } }
    var viewerItems by remember { mutableStateOf<List<Wallpaper>?>(null) }
    var viewerSavedUris by remember { mutableStateOf<Map<String, android.net.Uri>>(emptyMap()) }
    var localViewerUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var localViewerOrigin by remember { mutableStateOf<Rect?>(null) }
    var ratingEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    var verifyEntry by remember { mutableStateOf<DownloadedImage?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(deepLinkId) {
        val id = deepLinkId ?: return@LaunchedEffect
        savedOpen = false; settingsOpen = false; searchOpen = false
        viewerOrigin = null; keepBrowseForViewer = false; viewerItems = null; viewerSavedUris = emptyMap(); onViewerIdChange(id)
        onDeepLinkConsumed(id)
    }
    LaunchedEffect(settingsOpen, settings.defaultFilters) {
        if (settingsOpen && settings.defaultFilters != settingsDefaultsAtOpen) settingsDefaultsChanged = true
    }
    fun openSettings() {
        if (!settingsOpen) {
            settingsSection = SettingsSection.OVERVIEW
            settingsDefaultsAtOpen = settings.defaultFilters
            settingsDefaultsChanged = false
        }
        settingsOpen = true
    }
    fun leaveSettings() {
        val shouldApplyChangedDefaults = settingsDefaultsChanged || settings.defaultFilters != settingsDefaultsAtOpen
        settingsOpen = false
        if (shouldApplyChangedDefaults) model.explore()
    }
    fun switchPageFromSwipe(tab: String) {
        when (tab) {
            "Home" -> {
                val returningFromSettings = settingsOpen
                savedOpen = false; searchOpen = false
                if (state.queryActive) model.clearSearch()
                if (returningFromSettings) leaveSettings() else settingsOpen = false
            }
            "Library" -> {
                if (settingsOpen) leaveSettings()
                savedOpen = true; searchOpen = false; settingsOpen = false
            }
            "Settings" -> openSettings()
        }
    }
    BackHandler(enabled = (savedOpen || settingsOpen || (!searchOpen && state.queryActive)) && viewerId == null) {
        if (settingsOpen) leaveSettings()
        else if (savedOpen) savedOpen = false
        else if (state.queryActive) model.clearSearch()
    }
    val gridState = rememberLazyStaggeredGridState()
    val scrollScope = rememberCoroutineScope()
    val pageSlideOffset = remember { Animatable(0f) }
    var scrollingHome by remember { mutableStateOf(false) }
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pullState = rememberPullToRefreshState()
    val showPullPrompt by remember(pullState) { derivedStateOf { pullState.distanceFraction > 0f } }
    var refreshIndicatorActive by remember { mutableStateOf(false) }
    LaunchedEffect(state.refreshing) {
        if (state.refreshing) refreshIndicatorActive = true
        else if (refreshIndicatorActive) {
            snapshotFlow { pullState.distanceFraction }.first { it <= 0f }
            refreshIndicatorActive = false
        }
    }
    val density = LocalDensity.current
    val homeVisible = !settingsOpen && !searchOpen && !savedOpen
    val selectedTab = when { settingsOpen -> "Settings"; savedOpen -> "Library"; else -> "Home" }
    var dockFaded by remember { mutableStateOf(false) }
    LaunchedEffect(selectedTab, searchOpen, settingsSection) { dockFaded = false }
    val dockScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 1f) dockFaded = available.y < 0f
                return Offset.Zero
            }
        }
    }
    var pageWidthPx by remember { mutableStateOf(0f) }
    val searchKeyboardVisible = searchOpen && WindowInsets.ime.getBottom(density) > 0
    fun navigateToTab(tab: String, widthPx: Float, swipeDirection: Int? = null) {
        val tabs = listOf("Home", "Library", "Settings")
        val current = tabs.indexOf(selectedTab)
        val target = tabs.indexOf(tab)
        if (target < 0 || target == current) return
        scrollScope.launch {
            pageSlideOffset.snapTo(if ((swipeDirection ?: (target - current)) > 0) widthPx else -widthPx)
            switchPageFromSwipe(tab)
            pageSlideOffset.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
    }
    val pullDistancePx = with(density) { 80.dp.toPx() }
    var displayedGeneration by rememberSaveable { mutableStateOf(state.generation) }
    LaunchedEffect(state.generation) {
        if (displayedGeneration != state.generation) {
            gridState.scrollToItem(0)
            displayedGeneration = state.generation
        }
    }
    val nearEnd by remember { derivedStateOf {
        val info = gridState.layoutInfo
        info.totalItemsCount > 0 && (info.visibleItemsInfo.maxOfOrNull { it.index } ?: 0) >= info.totalItemsCount - 4
    } }
    LaunchedEffect(homeVisible, viewerId, nearEnd, state.loading, state.refreshing, state.error, state.page, scrollingHome) {
        if (homeVisible && viewerId == null && nearEnd && !scrollingHome && !state.loading &&
            !state.refreshing && state.error == null && state.items.isNotEmpty()) model.loadNext()
    }
    val browseState = rememberSaveableStateHolder()
    val resultReveal = remember { Animatable(1f) }
    var resultRevealInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(state.title, state.filters, state.queryActive, settings.motion) {
        if (resultRevealInitialized && settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()) {
            resultReveal.snapTo(0.86f)
            resultReveal.animateTo(1f, tween(200))
        } else resultReveal.snapTo(1f)
        resultRevealInitialized = true
    }
    if (viewerId == null || keepBrowseForViewer) browseState.SaveableStateProvider("browse") {
      SideEffect { if (viewerId == null) setWindowProtection(hasSensitiveItems) }
      Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Box(Modifier.fillMaxSize().onSizeChanged { pageWidthPx = it.width.toFloat() }) {
        Box(Modifier.fillMaxSize().dockBackdropSource(dockBackdrop).background(MaterialTheme.colorScheme.background)) {
        if (settings.palette == "Custom" && settings.appearance != "AMOLED") {
            ThemeGradientBackground(settings.gradientPoints.ifEmpty { legacyThemePoints(settings.customPoints, settings.customHue) },
                MaterialTheme.colorScheme.background, settings.customThemeStyle, Modifier.matchParentSize(),
                motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled())
        }
        val contentInsets = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        if (homeVisible && (showPullPrompt || state.refreshing || refreshIndicatorActive)) {
            Box(Modifier.align(Alignment.TopCenter).then(contentInsets).fillMaxWidth().height(80.dp)
                .graphicsLayer { alpha = pullState.distanceFraction.coerceIn(0f, 1f) }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.refreshing || refreshIndicatorActive) {
                        Text("Refreshing…", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                        ChromoraLoadingBar(settings.motion != "Off", iconTheme = settings.selectedAppIcon)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("↓", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text("Pull to refresh", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxSize().nestedScroll(dockScrollConnection)
            .pointerInput(selectedTab, searchOpen, state.queryActive, settingsSection) {
                val swipeEnabled = !searchOpen && when (selectedTab) {
                    "Home" -> !state.queryActive
                    "Settings" -> settingsSection == SettingsSection.OVERVIEW
                    else -> true
                }
                if (!swipeEnabled) return@pointerInput
                var dragDistance = 0f
                var startInsidePage = false
                val edgeInset = 24.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { point ->
                        dragDistance = 0f
                        startInsidePage = point.x in edgeInset..(size.width - edgeInset)
                    },
                    onHorizontalDrag = { _, amount -> if (startInsidePage) dragDistance += amount },
                    onDragEnd = {
                        val threshold = size.width * 0.18f
                        if (startInsidePage && kotlin.math.abs(dragDistance) >= threshold) {
                            val tabs = listOf("Home", "Library", "Settings")
                            val current = tabs.indexOf(selectedTab)
                            val direction = if (dragDistance < 0f) 1 else -1
                            val targetIndex = (current + direction + tabs.size) % tabs.size
                            if (targetIndex != current) navigateToTab(tabs[targetIndex], size.width.toFloat(), direction)
                        }
                    },
                    onDragCancel = { dragDistance = 0f }
                )
            }
            .graphicsLayer {
                translationX = pageSlideOffset.value
                translationY = if (homeVisible) pullState.distanceFraction.coerceIn(0f, 1.5f) * pullDistancePx else 0f
            }.then(contentInsets)) {
            if (settingsOpen) {
                SettingsScreen(settingsModel, accountModel = accountModel, allowNsfw = account.connected, section = settingsSection,
                    onSectionSelected = { settingsSection = it }, onDefaultFiltersChanged = { settingsDefaultsChanged = true },
                    onAppLockChange = onAppLockChange,
                    onChooseDownloadFolder = { downloadFolderPicker.launch(null) },
                    onUseDefaultDownloadFolder = ::useDefaultDownloadFolder,
                    onFindExistingDownloads = ::requestExistingImages)
            } else if (searchOpen) {
                SearchPanel(model, allowNsfw = account.connected, settingsModel = settingsModel, initialFilterSection = searchFilterSection, filterRequest = searchFilterRequest, focusRequester = searchFocusRequester,
                    onClose = { if (state.queryActive) model.clearSearch() else model.clearSearchDraft(); searchOpen = false }, onResults = { searchOpen = false })
            } else if (savedOpen) {
                LibraryScreen(favorites, downloadedImages, downloadJobs, downloadsModel, savedError, settings, state.filters, privacy, account.connected, navigationBottom,
                    libraryFilter = libraryFilter,
                    onOpenLocal = { image, bounds -> localViewerOrigin = bounds; localViewerUri = image.uri }, onOpen = { wallpaper, items, uris, bounds ->
                        viewerOrigin = bounds; keepBrowseForViewer = bounds != null && settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(); viewerItems = items; viewerSavedUris = uris; onViewerIdChange(wallpaper.id)
                    })
            } else {
            FeedHeader(
                selectedIcon = settings.selectedAppIcon,
                activeQuery = state.title.takeIf { state.queryActive }?.substringAfter(": ", state.title),
                onSearch = { searchFilterSection = ""; searchOpen = true },
                onClearSearch = model::clearSearch
            )
            if (state.offlineCached) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Offline · cached results", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = { haptics.click(); model.refresh() }, state = pullState, indicator = {}, modifier = Modifier.fillMaxSize()) {
            if (state.items.isEmpty() && state.loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ChromoraLoadingBar(settings.motion != "Off", iconTheme = settings.selectedAppIcon) }
            } else if (state.items.isEmpty() && state.error != null) {
                MessagePanel(state.error!!, "Retry", if (state.refreshFailed) model::refresh else model::loadNext)
            } else if (state.items.isEmpty() && state.page > 0) {
                MessagePanel("No wallpapers found. Try refreshing later.", "Refresh", model::refresh)
            } else {
                Box(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                val columns = if (maxWidth < 600.dp) settings.columns else maxOf(settings.columns, (maxWidth.value / 160f).toInt()).coerceAtMost(6)
                LazyVerticalStaggeredGrid(columns = StaggeredGridCells.Fixed(columns), state = gridState,
                    modifier = Modifier.graphicsLayer { alpha = if (settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()) resultReveal.value else 1f },
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp + navigationBottom),
                    horizontalArrangement = Arrangement.spacedBy(settings.spacing.dp), verticalItemSpacing = settings.spacing.dp) {
                    items(state.items, key = { it.id }, contentType = { "wallpaper" }) { wallpaper -> WallpaperTile(wallpaper, settings, state.filters, privacy, account.connected,
                        onClick = { bounds -> viewerOrigin = bounds; keepBrowseForViewer = bounds != null && settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(); viewerItems = state.items; viewerSavedUris = emptyMap(); onViewerIdChange(wallpaper.id) }, onLike = savedModel::addFavorite) }
                    if (state.loading) item(key = "loading", contentType = "loading", span = StaggeredGridItemSpan.FullLine) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { ChromoraLoadingBar(settings.motion != "Off", iconTheme = settings.selectedAppIcon) }
                    }
                    if (state.error != null) item(key = "error", contentType = "error", span = StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error!!); TextButton(onClick = if (state.refreshFailed) model::refresh else model::loadNext) { Text("Retry") }
                        }
                    }
                }
                }
                }
            }
            }
            }
        }
        }
        if (!searchKeyboardVisible) BottomPill(selected = if (settingsOpen) "Settings" else if (savedOpen) "Library" else "Home",
            motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(),
            orbLeading = settings.dockOrbLeading,
            orbSelected = !settingsOpen && !savedOpen && (searchOpen || state.queryActive),
            backdrop = dockBackdrop,
            glassStyle = settings.dockGlassStyle,
            frost = dockFrostPreview ?: settings.dockFrost, refraction = dockRefractionPreview ?: settings.dockRefraction,
            orb = when {
                searchOpen && !settingsOpen && !savedOpen -> DockOrb("Focus search", R.drawable.ic_search,
                    onClick = { searchFocusRequester.requestFocus() }, actions = listOf(
                        DockOrbAction("Sort", R.drawable.ic_sort_descending) { searchFilterSection = "Sort"; searchFilterRequest++ },
                        DockOrbAction("Content rating", R.drawable.ic_privacy) { searchFilterSection = "Ratings"; searchFilterRequest++ },
                        DockOrbAction("Close search", R.drawable.ic_close) { if (state.queryActive) model.clearSearch() else model.clearSearchDraft(); searchOpen = false }))
                homeVisible -> DockOrb("Search and filters", R.drawable.ic_search,
                    onClick = { searchFilterSection = ""; searchOpen = true }, actions = listOf(
                        DockOrbAction("Sort", R.drawable.ic_sort_descending) { searchFilterSection = "Sort"; searchOpen = true },
                        DockOrbAction("Random wallpapers", R.drawable.ic_refresh) { model.applyFilters(state.filters.copy(sorting = "random")) },
                        DockOrbAction("Content rating", R.drawable.ic_privacy) { searchFilterSection = "Ratings"; searchOpen = true }))
                savedOpen && !settingsOpen && !searchOpen -> DockOrb("Library options", R.drawable.ic_filters,
                    onClick = {}, actions = listOf(
                        DockOrbAction("Show all", R.drawable.ic_library) { libraryFilter = "Both" },
                        DockOrbAction("Show liked", R.drawable.ic_favorite) { libraryFilter = "Liked" },
                        DockOrbAction("Show downloaded", R.drawable.ic_download) { libraryFilter = "Downloaded" },
                        DockOrbAction("Refresh downloads", R.drawable.ic_refresh) { downloadsModel.refresh() }), opensMenuOnTap = true)
                else -> null
            },
            onHome = {
                if (!savedOpen && !settingsOpen && !searchOpen) {
                    val alreadyAtTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                    if (state.queryActive) model.clearSearch()
                    else if (alreadyAtTop) model.refresh()
                    else scrollScope.launch {
                        scrollingHome = true
                        try {
                            if (settings.motion == "Off" || !ValueAnimator.areAnimatorsEnabled()) gridState.scrollToItem(0) else gridState.animateScrollToItem(0)
                        } finally { scrollingHome = false }
                    }
                } else {
                    if (selectedTab != "Home") navigateToTab("Home", pageWidthPx)
                    else {
                        if (searchOpen) { if (state.queryActive) model.clearSearch() else model.clearSearchDraft() }
                        searchOpen = false
                        if (settingsOpen) leaveSettings() else savedOpen = false
                    }
                }
            },
            onLibrary = { navigateToTab("Library", pageWidthPx) },
            onSettings = { navigateToTab("Settings", pageWidthPx) },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp)
                .graphicsLayer { alpha = if (dockFaded) 0.8f else 1f; compositingStrategy = CompositingStrategy.ModulateAlpha }
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); dockFaded = false } })
        if (showDownloadSetup) AlertDialog(
            onDismissRequest = { settingsModel.downloadFolder(null); showDownloadSetup = false },
            title = { Text("Set up downloads") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose where Chromora saves wallpapers. Selecting a custom folder grants Chromora access to that folder; you can change it later in Settings → Storage.")
                    Text("The default is Pictures/Chromora. To find images already in that folder, Android may ask for photo access; new downloads work without it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    downloadFolderError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { downloadFolderError = null; downloadFolderPicker.launch(null) }) { Text("Choose folder") } },
            dismissButton = { TextButton(onClick = ::useDefaultDownloadFolder) { Text("Use default") } }
        )
      }
      }
    }
    val liveViewerItems = (viewerItems ?: state.items).map { item ->
        val uri = viewerSavedUris[item.id] ?: downloadedImageUris[item.id]
        val downloaded = uri?.let { target -> downloadedImages.firstOrNull { it.uri == target } }
        val favorite = favorites.firstOrNull { it.id == item.id }
        item.copy(purity = if (uri != null) downloaded?.purity ?: Purity.UNKNOWN else favorite?.purity ?: item.purity)
    }.let { items ->
        val currentId = viewerId
        val image = currentId?.let { id -> downloadedImages.firstOrNull { it.uri == (viewerSavedUris[id] ?: downloadedImageUris[id]) } }
        if (currentId != null && image != null && items.none { it.id == currentId }) items + Wallpaper(currentId, image.purity, null, image.width, image.height) else items
    }
    viewerId?.let { id ->
        val image = (viewerSavedUris[id] ?: downloadedImageUris[id])?.let { uri -> downloadedImages.firstOrNull { it.uri == uri } }
        val favorite = favorites.firstOrNull { it.id == id }
        WallpaperViewer(id = id, items = liveViewerItems, settings = settings, allowNsfw = account.connected,
        isFavorite = favorites.any { it.id == id }, onToggleFavorite = savedModel::toggle, favoriteError = savedError,
        onSelect = onViewerIdChange, onClose = { onViewerIdChange(null); keepBrowseForViewer = false; viewerOrigin = null; viewerItems = null; viewerSavedUris = emptyMap() },
        originBounds = viewerOrigin, onPrepareClose = { keepBrowseForViewer = true },
        browseSensitiveVisible = keepBrowseForViewer && hasSensitiveItems,
        onNavigate = { tab ->
            onViewerIdChange(null); viewerOrigin = null; keepBrowseForViewer = false; viewerItems = null; viewerSavedUris = emptyMap()
            if (tab != selectedTab) switchPageFromSwipe(tab)
        }, selectedTab = selectedTab,
        onTagSearch = { tag -> onViewerIdChange(null); viewerOrigin = null; keepBrowseForViewer = false; savedOpen = false; viewerSavedUris = emptyMap(); model.searchTag(tag) },
        setWindowProtection = setWindowProtection,
        savedItemUri = viewerSavedUris[id] ?: downloadedImageUris[id], savedItemUris = downloadedImageUris + viewerSavedUris,
        localRatingOverrides = favorites.associate { it.id to it.purity },
        onReviewRating = if (image != null || favorite != null) {
            { ratingEntry = LibraryEntry("wallpaper:$id", favorite, image, id, favorite != null) }
        } else null)
    }
    localViewerUri?.let { uri ->
        downloadedImages.firstOrNull { it.uri == uri }?.let { image ->
            LocalDownloadedViewer(image, settings, state.filters, account.connected,
                onClose = { localViewerUri = null; localViewerOrigin = null }, onReview = { ratingEntry = LibraryEntry("uri:$uri", null, image, null, false) },
                originBounds = localViewerOrigin,
                onNavigate = { tab -> localViewerUri = null; if (tab != selectedTab) switchPageFromSwipe(tab) }, selectedTab = selectedTab)
        }
    }
    ratingEntry?.let { entry ->
        UnknownRatingDialog(entry.download?.name ?: entry.wallpaperId.orEmpty(), entry.wallpaperId, entry.purity == Purity.UNKNOWN, entry.download != null,
            onSetWallhaven = { done ->
                val download = entry.download
                if (download != null) downloadsModel.setWallhavenRating(download, done)
                else if (entry.wallpaperId != null) downloadsModel.lookupRating(entry.wallpaperId) { purity ->
                    if (purity == null) done(false) else savedModel.setFavoriteRating(entry.wallpaperId, purity, done)
                } else done(false)
            }, onDismiss = { ratingEntry = null }, onMark = { purity, done ->
                if (entry.download != null) downloadsModel.markRating(entry.download, purity, done)
                else if (entry.liked && entry.wallpaperId != null) savedModel.setFavoriteRating(entry.wallpaperId, purity, done)
                else done(false)
            }, onVerify = entry.download?.takeIf { it.filenameRated }?.let { image -> { ratingEntry = null; verifyEntry = image } })
    }
    verifyEntry?.let { image -> AlertDialog(onDismissRequest = { if (!verifying) { verifyEntry = null; verifyMessage = null } },
        title = { Text("Verify this file?") },
        text = { Text(verifyMessage ?: "The rating currently comes from the filename. Verification compares this file with the Wallhaven original and may download up to 50 MB.") },
        confirmButton = { if (verifyMessage == null) TextButton(enabled = !verifying, onClick = {
            verifying = true
            downloadsModel.verifyOriginal(image) { message -> verifying = false; verifyMessage = message }
        }) { Text(if (verifying) "Checking…" else "Verify") } },
        dismissButton = { TextButton(enabled = !verifying, onClick = { verifyEntry = null; verifyMessage = null }) { Text(if (verifyMessage == null) "Cancel" else "Done") } }) }
}
private class BridgedDockShape(private val orbLeading: Boolean, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = size.width
        val height = size.height
        val radius = height / 2f
        val orbCenter = width - radius
        val dockEnd = width - height - with(density) { 12.dp.toPx() }
        val neckX = dockEnd + (width - height - dockEnd) / 2f
        val neckHalfHeight = height * 0.15f
        fun mix(capsule: Float, bridged: Float) = capsule + (bridged - capsule) * progress
        fun x(value: Float) = if ((layoutDirection == LayoutDirection.Ltr) != orbLeading) value else width - value
        val path = Path().apply {
            moveTo(x(radius), 0f)
            lineTo(x(mix(width - radius, dockEnd - radius)), 0f)
            cubicTo(x(mix(width - radius, dockEnd - radius * 0.35f)), 0f, x(mix(width - radius, dockEnd - radius * 0.35f)), mix(0f, radius - neckHalfHeight), x(mix(width - radius, neckX)), mix(0f, radius - neckHalfHeight))
            cubicTo(x(mix(width - radius * 0.45f, width - height + radius * 0.35f)), mix(0f, radius - neckHalfHeight), x(mix(width, orbCenter - radius * 0.8f)), mix(radius * 0.45f, 0f), x(mix(width, orbCenter)), mix(radius, 0f))
            cubicTo(x(mix(width, width - radius * 0.45f)), mix(radius, 0f), x(width), mix(radius, radius * 0.45f), x(width), radius)
            cubicTo(x(width), mix(radius, height - radius * 0.45f), x(mix(width, width - radius * 0.45f)), mix(radius, height), x(mix(width, orbCenter)), mix(radius, height))
            cubicTo(x(mix(width, orbCenter - radius * 0.8f)), mix(height - radius * 0.45f, height), x(mix(width - radius * 0.45f, width - height + radius * 0.35f)), mix(height, radius + neckHalfHeight), x(mix(width - radius, neckX)), mix(height, radius + neckHalfHeight))
            cubicTo(x(mix(width - radius, dockEnd - radius * 0.35f)), mix(height, radius + neckHalfHeight), x(mix(width - radius, dockEnd - radius * 0.35f)), height, x(mix(width - radius, dockEnd - radius)), height)
            lineTo(x(radius), height)
            cubicTo(x(radius * 0.45f), height, x(0f), height - radius * 0.45f, x(0f), radius)
            cubicTo(x(0f), radius * 0.45f, x(radius * 0.45f), 0f, x(radius), 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

internal class MovingSelectionShape(private val deformation: Float, private val idleMotion: Float, private val idleSecondary: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val radiusX = minOf(w, h) / 2f
        val radiusY = h / 2f
        val blend = deformation.coerceIn(0f, 1f)
        val shift = (idleMotion - 0.5f) * h * 0.24f * (1f - blend)
        val verticalShift = (idleSecondary - 0.5f) * h * 0.24f * (1f - blend)
        val kx = radiusX * 0.5522848f
        val ky = radiusY * 0.5522848f
        val top = maxOf(0f, verticalShift)
        val bottom = h - maxOf(0f, -verticalShift)
        val left = maxOf(0f, -shift)
        val right = w - maxOf(0f, shift)
        val topLeft = radiusX + shift
        val topRight = w - radiusX + shift
        val bottomLeft = radiusX - shift
        val bottomRight = w - radiusX - shift
        val pinch = h * 0.12f * blend
        val gap = (w - radiusX * 2f).coerceAtLeast(0f)
        return Outline.Generic(Path().apply {
            moveTo(topLeft, top)
            cubicTo(topLeft + gap * 0.35f, top, topRight - gap * 0.35f, top + pinch, topRight, top)
            cubicTo(topRight + kx, top, right, radiusY - ky + verticalShift, right, radiusY + verticalShift)
            cubicTo(right, radiusY + ky + verticalShift, bottomRight + kx, bottom, bottomRight, bottom)
            cubicTo(bottomRight - gap * 0.35f, bottom, bottomLeft + gap * 0.35f, bottom - pinch, bottomLeft, bottom)
            cubicTo(bottomLeft - kx, bottom, left, radiusY + ky - verticalShift, left, radiusY - verticalShift)
            cubicTo(left, radiusY - ky - verticalShift, topLeft - kx, top, topLeft, top)
            close()
        })
    }
}

internal data class DockOrbAction(val label: String, val icon: Int = R.drawable.ic_filters, val enabled: Boolean = true, val onClick: () -> Unit)
internal data class DockOrb(val label: String, val icon: Int, val onClick: () -> Unit, val actions: List<DockOrbAction>, val opensMenuOnTap: Boolean = false, val longPressLabel: String? = null, val onLongPress: (() -> Unit)? = null)
internal val blobIdleMotionKey = SemanticsPropertyKey<Float>("BlobIdleMotion")

@Composable
internal fun BottomPill(selected: String, onHome: () -> Unit, onLibrary: () -> Unit, onSettings: () -> Unit,
    modifier: Modifier = Modifier, motionEnabled: Boolean = true, orb: DockOrb? = null, orbLeading: Boolean = false,
    orbSelected: Boolean = false, backdrop: DockBackdrop? = null, glassStyle: String = "Glass", frost: Int = 0, refraction: Int = 50) {
    val haptics = rememberChromoraHaptics()
    val choices = listOf(Triple("Home", R.drawable.ic_home, onHome), Triple("Library", R.drawable.ic_library, onLibrary), Triple("Settings", R.drawable.ic_settings, onSettings))
    val scheme = MaterialTheme.colorScheme
    val glass = remember(scheme, backdrop != null, glassStyle) {
        dockGlassStyle(scheme, hasBackdrop = backdrop != null, solid = glassStyle == "Solid")
    }
    val (selectedColor, selectedContent) = glass.selection to glass.selectionForeground
    var actionsExpanded by remember { mutableStateOf(false) }
    var previousOrb by remember { mutableStateOf(orb) }
    LaunchedEffect(orb?.label) { actionsExpanded = false; if (orb != null) previousOrb = orb }
    val duration = if (motionEnabled) 240 else 0
    var idleMotionState by remember { mutableFloatStateOf(0.5f) }
    var idleSecondaryState by remember { mutableFloatStateOf(0.5f) }
    val activeSelection = if (orbSelected && orb != null) "orb" else selected
    LaunchedEffect(motionEnabled, activeSelection) {
        if (!motionEnabled) {
            idleMotionState = 0.5f
            idleSecondaryState = 0.5f
        } else {
            suspend fun drift(initial: Float, update: (Float) -> Unit) {
                val random = kotlin.random.Random.Default
                var current = initial
                var arriving = true
                while (true) {
                    var target: Float
                    val minimumChange = if (arriving) 0.35f else 0.18f
                    do { target = random.nextFloat() } while (kotlin.math.abs(target - current) < minimumChange)
                    val durationNanos = (if (arriving) random.nextInt(600, 851) else random.nextInt(1700, 4301)) * 1_000_000L
                    val start = withInfiniteAnimationFrameNanos { it }
                    do {
                        val frame = withInfiniteAnimationFrameNanos { it }
                        val fraction = ((frame - start).toFloat() / durationNanos).coerceIn(0f, 1f)
                        val eased = FastOutSlowInEasing.transform(fraction)
                        update(current + (target - current) * eased)
                    } while (fraction < 1f)
                    current = target
                    arriving = false
                }
            }
            launch { drift(idleMotionState) { idleMotionState = it } }
            launch { drift(idleSecondaryState) { idleSecondaryState = it } }
        }
    }
    val idleMotion = if (motionEnabled) idleMotionState else 0.5f
    val idleSecondary = if (motionEnabled) idleSecondaryState else 0.5f
    val controlBounds = remember { mutableStateMapOf<String, Rect>() }
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    val orbOnLeft = orbLeading == (LocalLayoutDirection.current == LayoutDirection.Ltr)
    val orbProgress by animateFloatAsState(if (orb != null) 1f else 0f, tween(duration), label = "dock orb shape")
    BoxWithConstraints(modifier = modifier.padding(horizontal = 16.dp).widthIn(max = 248.dp).fillMaxWidth()) {
    val dockWidth by animateDpAsState(if (orb != null) maxWidth else (maxWidth - 60.dp).coerceAtLeast(0.dp), tween(duration), label = "dock width")
    Surface(modifier = Modifier.width(dockWidth).align(Alignment.Center).testTag("navigation_surface"), shape = BridgedDockShape(orbLeading, orbProgress), color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, glass.border), shadowElevation = 6.dp) {
      Box {
      if (glassStyle != "Solid") LiquidDockBackdrop(backdrop, scheme.background, Modifier.matchParentSize(), frost = frost, refraction = refraction)
      Box(Modifier.background(Brush.verticalGradient(glass.stops))) {
      BoxWithConstraints(Modifier.fillMaxWidth().padding(4.dp).height(48.dp).onGloballyPositioned { dockBounds = it.boundsInRoot() }) {
        val destinationInset = 6.dp
        val target = controlBounds[activeSelection]
        val container = dockBounds
        if (target != null && container != null) {
            LiquidDockSelection(
                bounds = Rect(target.left - container.left, target.top - container.top,
                    target.right - container.left, target.bottom - container.top),
                color = selectedColor, contentColor = selectedContent,
                idleMotion = idleMotion, idleSecondary = idleSecondary, motionEnabled = motionEnabled
            )
        }
      Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        if (orbLeading) {
            AnimatedVisibility(visible = orb != null, enter = expandHorizontally(tween(duration)) + fadeIn(tween(duration)), exit = shrinkHorizontally(tween(duration)) + fadeOut(tween(duration))) {
                Row(verticalAlignment = Alignment.CenterVertically) { (orb ?: previousOrb)?.let { DockOrbControl(it, actionsExpanded, orbOnLeft, motionEnabled, orbSelected, selectedContent, glass.foreground, glass.iconOutline, glassStyle, backdrop, frost, refraction, { value -> actionsExpanded = value }, Modifier.onGloballyPositioned { controlBounds["orb"] = it.boundsInRoot() }) }; Spacer(Modifier.width(12.dp)) }
            }
        }
        Row(Modifier.weight(1f).fillMaxHeight().padding(horizontal = destinationInset).selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
                choices.forEach { (name, icon, action) ->
                    val active = selected == name && !orbSelected
                    val itemContentColor by animateColorAsState(
                        targetValue = if (active) selectedContent else glass.foreground,
                        animationSpec = if (motionEnabled) spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh) else tween(0),
                        label = "$name navigation content"
                    )
                    Box(Modifier.size(48.dp)
                        .onGloballyPositioned { controlBounds[name] = it.boundsInRoot() }
                        .semantics { contentDescription = name }
                        .selectable(selected = active, interactionSource = null, indication = null, role = Role.Tab) {
                            haptics.click()
                            action()
                        }, contentAlignment = Alignment.Center) {
                        CompositionLocalProvider(LocalContentColor provides itemContentColor) {
                            DockSymbol(icon, null, itemContentColor, if (active) null else glass.iconOutline,
                                adaptiveBackdrop = backdrop.takeIf { !active && glassStyle == "Glass" })
                        }
                    }
                }
        }
        if (!orbLeading) {
            AnimatedVisibility(visible = orb != null, enter = expandHorizontally(tween(duration)) + fadeIn(tween(duration)), exit = shrinkHorizontally(tween(duration)) + fadeOut(tween(duration))) {
                Row(verticalAlignment = Alignment.CenterVertically) { Spacer(Modifier.width(12.dp)); (orb ?: previousOrb)?.let { DockOrbControl(it, actionsExpanded, orbOnLeft, motionEnabled, orbSelected, selectedContent, glass.foreground, glass.iconOutline, glassStyle, backdrop, frost, refraction, { value -> actionsExpanded = value }, Modifier.onGloballyPositioned { controlBounds["orb"] = it.boundsInRoot() }) } }
            }
        }
      }
      }
      }
      }
    }
    }
}

@Composable
private fun DockOrbControl(orb: DockOrb, actionsExpanded: Boolean, orbOnLeft: Boolean, motionEnabled: Boolean,
    orbSelected: Boolean, selectedContent: Color, foreground: Color, iconOutline: Color?, glassStyle: String, backdrop: DockBackdrop?, frost: Int, refraction: Int, onExpandedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberChromoraHaptics()
    val currentExpandedChange by rememberUpdatedState(onExpandedChange)
    var keepMenuVisible by remember { mutableStateOf(false) }
    LaunchedEffect(actionsExpanded, motionEnabled) {
        if (actionsExpanded) keepMenuVisible = true
        else {
            if (motionEnabled && keepMenuVisible) delay(410)
            keepMenuVisible = false
        }
    }
    BackHandler(enabled = actionsExpanded) { onExpandedChange(false) }
    Box(modifier.size(48.dp).clip(CircleShape).semantics { semanticsSelected = orbSelected }.pointerInput(Unit) {
                var dragDistance = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragDistance = 0f },
                    onVerticalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = {
                        if (dragDistance <= -24.dp.toPx()) {
                            haptics.longPress()
                            currentExpandedChange(true)
                        }
                    },
                    onDragCancel = { dragDistance = 0f }
                )
            }.combinedClickable(
                onClickLabel = if (actionsExpanded) "Close actions" else orb.label, onLongClickLabel = orb.longPressLabel ?: "More actions",
                onClick = { haptics.click(); if (actionsExpanded) onExpandedChange(false) else if (orb.opensMenuOnTap) onExpandedChange(true) else orb.onClick() },
                onLongClick = { if (!actionsExpanded) { haptics.longPress(); if (orb.onLongPress != null) orb.onLongPress.invoke() else onExpandedChange(true) } }
            ), contentAlignment = Alignment.Center) {
                DockSymbol(if (actionsExpanded) R.drawable.ic_close else orb.icon, if (actionsExpanded) "Close actions" else orb.label,
                    if (orbSelected) selectedContent else foreground, if (orbSelected) null else iconOutline,
                    adaptiveBackdrop = backdrop.takeIf { !orbSelected && glassStyle == "Glass" })
                if (keepMenuVisible) RadialOrbMenu(orb.actions.take(4), orbOnLeft, actionsExpanded, motionEnabled, glassStyle = glassStyle, backdrop = backdrop, frost = frost, refraction = refraction, onDismiss = { onExpandedChange(false) })
    }
}

@Composable
private fun DockSymbol(icon: Int, description: String?, tint: Color, outline: Color?, adaptiveBackdrop: DockBackdrop? = null, observeSourceChanges: Boolean = true) {
    if (adaptiveBackdrop != null && Build.VERSION.SDK_INT >= 33) {
        AdaptiveDockIcon(icon, description, tint, adaptiveBackdrop, observeSourceChanges)
        return
    }
    val painter = painterResource(icon)
    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        if (outline != null) {
            listOf((-1).dp to 0.dp, 1.dp to 0.dp, 0.dp to (-1).dp, 0.dp to 1.dp).forEach { (x, y) ->
                Icon(painter, contentDescription = null, tint = outline, modifier = Modifier.offset(x, y).matchParentSize())
            }
        }
        Icon(painter, contentDescription = description, tint = tint, modifier = Modifier.matchParentSize())
    }
}

@Composable
internal fun RadialOrbMenu(actions: List<DockOrbAction>, orbOnLeft: Boolean, expanded: Boolean, motionEnabled: Boolean, glassStyle: String = "Glass", backdrop: DockBackdrop? = null, frost: Int = 0, refraction: Int = 50, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    if (configuration.screenWidthDp < 250 || configuration.screenHeightDp < 250) {
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            actions.forEach { action -> DropdownMenuItem(text = { Text(action.label) }, enabled = action.enabled, onClick = { onDismiss(); action.onClick() }) }
        }
        return
    }
    val menuWidth = 224.dp
    val menuHeight = 176.dp
    val haptics = rememberChromoraHaptics()
    val scheme = MaterialTheme.colorScheme
    val glass = remember(scheme, glassStyle, backdrop != null) { dockGlassStyle(scheme, hasBackdrop = backdrop != null, solid = glassStyle == "Solid") }
    val positioner = remember(density) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val bottomInset = with(density) { 72.dp.roundToPx() }
                return radialMenuPosition(anchorBounds, windowSize, popupContentSize, bottomInset, with(density) { 8.dp.roundToPx() })
            }
        }
    }
    Popup(popupPositionProvider = positioner, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        Box(Modifier.width(menuWidth).height(menuHeight).clickable(interactionSource = null, indication = null, onClick = onDismiss)) {
            val offsets = radialActionOffsets(actions.size)
            val originX = menuWidth.value / 2f
            val originY = menuHeight.value - 72f
            actions.forEachIndexed { index, action ->
                val progress = remember(action.label) { Animatable(0f) }
                LaunchedEffect(expanded, motionEnabled, index, actions.size) {
                    if (!motionEnabled) progress.snapTo(if (expanded) 1f else 0f)
                    else {
                        delay((if (expanded) index else actions.lastIndex - index) * 26L)
                        progress.animateTo(if (expanded) 1f else 0f, keyframes {
                            durationMillis = 320
                            if (expanded) { 0.72f at 145; 1.06f at 245 }
                            else { 1.05f at 45; 0.2f at 235 }
                        })
                    }
                }
                val travel = progress.value
                val offsetX = offsets[index].x
                val offsetY = offsets[index].y
                val x = originX + (if (orbOnLeft) -offsetX else offsetX) * travel - 24f
                val y = originY + offsetY * travel - 24f
                val visibleProgress = travel.coerceIn(0f, 1f)
                val scale = 0.35f + 0.65f * visibleProgress
                val stretch = 1f + 0.18f * (1f - kotlin.math.abs(2f * visibleProgress - 1f))
                Surface(onClick = { haptics.click(); onDismiss(); action.onClick() }, enabled = expanded && action.enabled,
                    modifier = Modifier.absoluteOffset(x = x.dp, y = y.dp).size(48.dp).graphicsLayer {
                        alpha = visibleProgress * if (action.enabled) 1f else 0.45f
                        scaleX = scale / stretch
                        scaleY = scale * stretch
                    }, shape = CircleShape,
                    color = Color.Transparent, contentColor = glass.foreground,
                    border = androidx.compose.foundation.BorderStroke(1.dp, glass.border), shadowElevation = 6.dp) {
                    Box(contentAlignment = Alignment.Center) {
                        if (glassStyle != "Solid") LiquidDockBackdrop(backdrop, scheme.background, Modifier.matchParentSize(), frost = frost, refraction = refraction, observeSourceChanges = true)
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(glass.stops)), contentAlignment = Alignment.Center) {
                            DockSymbol(action.icon, action.label, glass.foreground, glass.iconOutline,
                                adaptiveBackdrop = backdrop.takeIf { glassStyle == "Glass" }, observeSourceChanges = true)
                        }
                    }
                }
            }
        }
    }
}

internal fun radialActionOffsets(count: Int): List<Offset> {
    val angles = when (count) {
        1 -> listOf(-82)
        2 -> listOf(-126, 12)
        3 -> listOf(-126, -57, 12)
        4 -> listOf(-126, -82, -31, 12)
        else -> emptyList()
    }
    return angles.map { degrees ->
        val angle = degrees * PI / 180.0
        Offset((80 * cos(angle)).toFloat(), (80 * sin(angle)).toFloat())
    }
}

internal fun radialMenuPosition(anchor: IntRect, window: IntSize, popup: IntSize, bottomInset: Int, edgeAllowance: Int = 0): IntOffset {
    val x = anchor.center.x - popup.width / 2
    val y = anchor.center.y - popup.height + bottomInset
    // Popup's reported window height can exclude system insets even when the dock
    // uses edge-to-edge coordinates. Bottom-clamping against it displaces the fan.
    return IntOffset(x.coerceIn(-edgeAllowance, (window.width - popup.width).coerceAtLeast(0) + edgeAllowance), y.coerceAtLeast(0))
}

private data class LibraryEntry(
    val key: String,
    val wallpaper: Wallpaper?,
    val download: DownloadedImage?,
    val wallpaperId: String?,
    val liked: Boolean
) {
    // A local file's own classification takes precedence over a same-named favorite.
    val purity: Purity get() = download?.purity ?: wallpaper?.purity ?: Purity.UNKNOWN
}

@Composable
private fun LibraryScreen(favorites: List<Wallpaper>, downloadedImages: List<DownloadedImage>, downloadJobs: List<WorkInfo>,
    downloadsModel: DownloadsViewModel, error: String?, settings: AppSettings, filters: Filters, privacy: PrivacyOptions,
    allowNsfw: Boolean, navigationBottom: androidx.compose.ui.unit.Dp, libraryFilter: String, onOpenLocal: (DownloadedImage, Rect?) -> Unit,
    onOpen: (Wallpaper, List<Wallpaper>, Map<String, android.net.Uri>, Rect?) -> Unit) {
    val downloadError by downloadsModel.error.collectAsStateWithLifecycle()
    val checkingRatings by downloadsModel.checkingRatings.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { downloadsModel.refresh() }
    val downloadsById = remember(downloadedImages) {
        downloadedImages.filter { it.wallpaperId != null }.groupBy { it.wallpaperId!! }.mapValues { it.value.first() }
    }
    val favoriteIds = remember(favorites) { favorites.mapTo(hashSetOf()) { it.id } }
    val allEntries = remember(favorites, downloadedImages) {
        val entries = buildList {
            favorites.forEach { favorite -> add(LibraryEntry("wallpaper:${favorite.id}", favorite, downloadsById[favorite.id], favorite.id, liked = true)) }
            downloadedImages.groupBy { it.wallpaperId?.let { id -> "wallpaper:$id" } ?: "uri:${it.uri}" }
                .forEach { (key, group) ->
                    val image = group.first()
                    val id = image.wallpaperId
                    if (id == null || id !in favoriteIds) {
                        val wallpaper = id?.let { Wallpaper(it, image.purity, null, 0, 0) }
                        add(LibraryEntry(key, wallpaper, image, id, liked = false))
                    }
                }
        }
        entries.distinctBy { it.key }
    }
    val visibleEntries = remember(allEntries, libraryFilter) {
        when (libraryFilter) {
            "Liked" -> allEntries.filter { it.liked }
            "Downloaded" -> allEntries.filter { it.download != null }
            else -> allEntries
        }
    }
    val viewerItems = remember(visibleEntries) {
        visibleEntries.mapNotNull { entry -> entry.wallpaperId?.let { id -> entry.wallpaper?.copy(purity = entry.purity) ?: Wallpaper(id, entry.purity,
            null, entry.download?.width ?: 0, entry.download?.height ?: 0) } }.distinctBy { it.id }
    }
    val viewerUris = remember(visibleEntries) {
        visibleEntries.mapNotNull { entry -> entry.wallpaperId?.let { id -> entry.download?.uri?.let { id to it } } }.toMap()
    }
    fun openEntry(entry: LibraryEntry, bounds: Rect?) {
        if (entry.wallpaperId != null) {
            val wallpaper = entry.wallpaper?.copy(purity = entry.purity) ?: Wallpaper(entry.wallpaperId, entry.purity, null, 0, 0)
            onOpen(wallpaper, viewerItems, viewerUris, bounds)
        } else {
            entry.download?.let { onOpenLocal(it, bounds) }
        }
    }
    val visibleJobs = downloadJobs.filter { it.state != WorkInfo.State.SUCCEEDED && it.state != WorkInfo.State.CANCELLED }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Library", style = MaterialTheme.typography.headlineSmall)
                Text(if (libraryFilter == "Both") "All" else libraryFilter, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        (error ?: downloadError)?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
        if (checkingRatings) Text("Checking Wallhaven ratings from filenames…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            if (libraryFilter != "Liked" && visibleJobs.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    visibleJobs.take(2).forEach { job ->
                        val id = downloadJobId(job)
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(id?.let { "Wallpaper $it" } ?: "Wallpaper download", style = MaterialTheme.typography.labelLarge)
                                val progress = job.progress.getInt(DOWNLOAD_PROGRESS, -1)
                                Text(when (job.state) { WorkInfo.State.RUNNING -> if (progress >= 0) "Downloading $progress%" else "Downloading…"; WorkInfo.State.FAILED -> job.outputData.getString(com.chromora.app.viewer.DOWNLOAD_ERROR) ?: "Download couldn't finish."; else -> "Waiting for network" }, style = MaterialTheme.typography.bodySmall)
                                if (job.state == WorkInfo.State.RUNNING) {
                                    if (progress < 0) LinearProgressIndicator(Modifier.fillMaxWidth())
                                    else LinearProgressIndicator(progress = { progress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth())
                                }
                                if (job.state == WorkInfo.State.FAILED) TextButton(onClick = { downloadsModel.retry(job.id) }) { Text("Retry download") }
                                else TextButton(onClick = { downloadsModel.cancel(job.id) }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
            if (visibleEntries.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(when (libraryFilter) { "Liked" -> "No liked wallpapers yet. Tap the heart to keep one here."; "Downloaded" -> "Downloaded wallpapers from your selected folder will appear here."; else -> "Your liked and downloaded wallpapers will appear here." })
                }
            } else LibraryWallpaperGrid(visibleEntries, settings, filters, privacy, allowNsfw, navigationBottom, libraryFilter, onOpen = ::openEntry)
    }
}

@Composable
internal fun LocalDownloadedViewer(image: DownloadedImage, settings: AppSettings, filters: Filters, allowNsfw: Boolean,
    onClose: () -> Unit, onReview: () -> Unit, selectedTab: String = "Library", onNavigate: ((String) -> Unit)? = null,
    originBounds: Rect? = null) {
    var showApply by remember(image.uri) { mutableStateOf(false) }
    var detailsExpanded by rememberSaveable(image.uri) { mutableStateOf(false) }
    var viewerMessage by remember(image.uri) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val permitted = filters.allows(image.purity) && MediaPolicy.mayDownload(image.purity, true, allowNsfw)
    val dockBackdrop = rememberDockBackdrop(settings.dockGlassStyle != "Solid")
    val animateViewer = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()
    val transition = remember(image.uri) { Animatable(if (animateViewer && originBounds != null) 0f else 1f) }
    val transitionScope = rememberCoroutineScope()
    var openingViewport by remember(image.uri) { mutableStateOf(IntSize.Zero) }
    var currentViewport by remember(image.uri) { mutableStateOf(IntSize.Zero) }
    var closing by remember(image.uri) { mutableStateOf(false) }
    LaunchedEffect(image.uri, animateViewer) {
        if (animateViewer && originBounds != null) transition.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        else transition.snapTo(1f)
    }
    fun closeViewer() {
        if (closing) return
        if (!animateViewer || originBounds == null || openingViewport != currentViewport) { onClose(); return }
        closing = true
        transitionScope.launch { transition.animateTo(0f, tween(260, easing = FastOutSlowInEasing)); onClose() }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = ::closeViewer,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler(enabled = detailsExpanded) { detailsExpanded = false }
        Surface(Modifier.fillMaxSize().onSizeChanged {
            currentViewport = it
            if (openingViewport == IntSize.Zero) openingViewport = it
        }.graphicsLayer {
            if (originBounds != null && size.width > 0f && size.height > 0f && openingViewport == currentViewport) {
                val progress = if (animateViewer) transition.value else 1f
                scaleX = (originBounds.width / size.width).coerceIn(0.01f, 1f) * (1f - progress) + progress
                scaleY = (originBounds.height / size.height).coerceIn(0.01f, 1f) * (1f - progress) + progress
                translationX = (originBounds.center.x - size.width / 2f) * (1f - progress)
                translationY = (originBounds.center.y - size.height / 2f) * (1f - progress)
            }
        }, color = Color.Black, contentColor = Color.White) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().dockBackdropSource(dockBackdrop)) {
                ProtectedImageGate(purity = image.purity, allowed = filters.allows(image.purity) && (image.purity != Purity.NSFW || allowNsfw),
                    options = PrivacyOptions(settings.blurSketchy, settings.blurNsfw, settings.blurUnknown), viewer = true) {
                    AsyncImage(model = image.uri, contentDescription = image.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
                }
                if (permitted && detailsExpanded) Box(Modifier.fillMaxSize().zIndex(1f).clickable(interactionSource = null, indication = null) { detailsExpanded = false })
                if (permitted) Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 16.dp, top = 8.dp).zIndex(2f)) {
                    ViewerDetailsPanel(detail = WallpaperDetail(Wallpaper(image.name, image.purity, null, image.width, image.height), null,
                        image.mime, null, null, null, emptyList(), image.size.takeIf { it > 0 }),
                        state = ViewerState(message = viewerMessage), expanded = detailsExpanded, onExpandedChange = { detailsExpanded = it },
                        safe = true, originalAvailable = true, downloaded = true, favoriteError = null,
                        animate = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(), glassStyle = settings.dockGlassStyle, frost = settings.dockFrost, refraction = settings.dockRefraction,
                        backdrop = dockBackdrop, onTagSearch = {}, onRetry = {})
                }
                Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).zIndex(3f), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color(0xD91B1C25)) { RatingWarningButton(image.purity, settings.motion != "Off" && ValueAnimator.areAnimatorsEnabled(), onReview) }
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = CircleShape, color = Color(0xD91B1C25)) {
                        IconButton(onClick = ::closeViewer) { Icon(painterResource(R.drawable.ic_close), contentDescription = "Close viewer", tint = Color.White) }
                    }
                }
                if (onNavigate != null) BottomPill(selected = selectedTab,
                    onHome = { onNavigate("Home") }, onLibrary = { onNavigate("Library") }, onSettings = { onNavigate("Settings") },
                    motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(),
                    orbLeading = settings.dockOrbLeading,
                    backdrop = dockBackdrop,
                    glassStyle = settings.dockGlassStyle,
                    frost = settings.dockFrost, refraction = settings.dockRefraction,
                    orb = if (permitted) DockOrb("Wallpaper options", R.drawable.ic_filters, {}, listOf(
                        DockOrbAction("Likes unavailable for this local file", R.drawable.ic_favorite_border, enabled = false) {},
                        DockOrbAction("Wallpaper downloaded", R.drawable.ic_download, enabled = false) {},
                        DockOrbAction("Set wallpaper", R.drawable.ic_wallpaper) { showApply = true },
                        DockOrbAction("Share image", R.drawable.ic_share) {
                            try {
                                val intent = Intent(Intent.ACTION_SEND).setType(image.mime).putExtra(Intent.EXTRA_STREAM, image.uri)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(Intent.createChooser(intent, "Share image"))
                            } catch (_: Exception) { viewerMessage = "Could not share this image." }
                        }), opensMenuOnTap = true, longPressLabel = "Wallpaper downloaded", onLongPress = {}) else null,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp).zIndex(2f))
            }
        }
    }
    if (showApply && permitted) WallpaperApplyDialog(uri = image.uri, sensitive = image.purity != Purity.SFW,
        onClose = { showApply = false }, onApplied = { showApply = false }, enableRotation = settings.experimentalRotation)
}

@Composable
internal fun UnknownRatingDialog(name: String, wallpaperId: String?, unknown: Boolean, filenameLookup: Boolean, onSetWallhaven: ((Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit, onMark: (Purity, (Boolean) -> Unit) -> Unit, onVerify: (() -> Unit)?) {
    var checking by remember(name) { mutableStateOf(false) }
    var lookupMessage by remember(name) { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set a local rating") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(if (unknown) "This image has no trusted rating. Choose a rating only if you know what it contains. Your choice is stored on this device."
                    else "Choose a rating only if you know what this image contains. Your choice is stored on this device.", style = MaterialTheme.typography.bodyMedium)
                if (wallpaperId != null) {
                    ActionButton(enabled = !checking, onClick = {
                        checking = true
                        onSetWallhaven { success ->
                            checking = false
                            if (success) onDismiss() else lookupMessage = "Could not set the Wallhaven rating. Try again."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (checking) "Checking…" else "Set Wallhaven Rating") }
                    Text(if (filenameLookup) "Uses the wallpaper ID in the filename; it does not verify the file." else "Uses this wallpaper's Wallhaven ID.", style = MaterialTheme.typography.bodySmall)
                }
                lookupMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                listOf(Purity.SFW, Purity.SKETCHY, Purity.NSFW).forEach { purity ->
                    val colors = ratingColors(purity)
                    Button(enabled = !checking, onClick = {
                        checking = true
                        onMark(purity) { success -> checking = false; if (success) onDismiss() else lookupMessage = "Could not save the rating. Try again." }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = colors.background, contentColor = colors.foreground)) { Text(purity.name) }
                }
                onVerify?.let { TextButton(onClick = it) { Text("Verify file") } }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text(if (unknown) "Leave unknown" else "Cancel") } })
}

@Composable
private fun LibraryWallpaperGrid(entries: List<LibraryEntry>, settings: AppSettings, filters: Filters, privacy: PrivacyOptions, allowNsfw: Boolean,
    navigationBottom: androidx.compose.ui.unit.Dp, libraryFilter: String, onOpen: (LibraryEntry, Rect?) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth < 600.dp) settings.columns else maxOf(settings.columns, (maxWidth.value / 160f).toInt()).coerceAtMost(6)
        LazyVerticalStaggeredGrid(columns = StaggeredGridCells.Fixed(columns), contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 100.dp + navigationBottom),
            horizontalArrangement = Arrangement.spacedBy(settings.spacing.dp), verticalItemSpacing = settings.spacing.dp) {
            items(entries, key = { it.key }) { entry ->
                LibraryWallpaperTile(entry, settings, filters, privacy, allowNsfw, libraryFilter, onClick = { bounds -> onOpen(entry, bounds) })
            }
        }
    }
}

@Composable
private fun LibraryWallpaperTile(entry: LibraryEntry, settings: AppSettings, filters: Filters, privacy: PrivacyOptions, allowNsfw: Boolean,
    libraryFilter: String, onClick: (Rect?) -> Unit) {
    val tileOrigin = remember(entry.key) { TileOrigin() }
    val haptics = rememberChromoraHaptics()
    val wallpaper = entry.wallpaper
    val purity = entry.purity
    val allowed = filters.allows(purity) && (purity != Purity.NSFW || allowNsfw)
    val ratio = when {
        wallpaper != null -> wallpaperTileRatio(wallpaper.width, wallpaper.height)
        entry.download != null -> wallpaperTileRatio(entry.download.width, entry.download.height)
        else -> 0.8f
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(ratio).onGloballyPositioned { tileOrigin.bounds = it.boundsInRoot() }.clip(RoundedCornerShape(settings.corners.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            ProtectedImageGate(purity = purity, allowed = allowed, options = privacy, viewer = false, onOpen = { haptics.click(); onClick(tileOrigin.bounds) },
                motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()) {
                val imageModel: Any? = entry.download?.uri ?: wallpaper?.thumbnail
                if (imageModel != null) AsyncImage(model = imageModel, contentDescription = "${purity.name} wallpaper ${wallpaper?.id ?: entry.download?.name}",
                    contentScale = if (settings.crop) ContentScale.Crop else ContentScale.Fit, modifier = Modifier.fillMaxSize())
                else Text("Rating unknown", modifier = Modifier.align(Alignment.Center))
            }
            val rating = ratingColors(purity)
            if (purity == Purity.SKETCHY || purity == Purity.NSFW || purity == Purity.UNKNOWN) {
                Box(Modifier.matchParentSize().border(2.dp, rating.outline, RoundedCornerShape(settings.corners.dp)))
            }
            LibraryStatusBadges(entry.liked, entry.download != null, libraryFilter, Modifier.align(Alignment.TopStart).padding(6.dp))
            if (settings.showPurityBadges && purity != Purity.SFW) {
                Surface(modifier = Modifier.align(Alignment.BottomStart).padding(6.dp), color = rating.background,
                    contentColor = rating.foreground, shape = CircleShape) {
                    Text(purity.name, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
internal fun LibraryStatusBadges(liked: Boolean, downloaded: Boolean, libraryFilter: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (liked && libraryFilter != "Liked") LibraryBadge(R.drawable.ic_favorite, "Liked", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        if (downloaded && libraryFilter != "Downloaded") LibraryBadge(R.drawable.ic_download, "Downloaded", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

@Composable
private fun LibraryBadge(icon: Int, label: String, color: Color, contentColor: Color) {
    Surface(color = color, contentColor = contentColor, shape = CircleShape) {
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.padding(5.dp).size(16.dp))
    }
}

@Composable
private fun FeedHeader(selectedIcon: Int, activeQuery: String?, onSearch: () -> Unit, onClearSearch: () -> Unit) {
    val haptics = rememberChromoraHaptics()
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            ChromoraBrandMark(selectedIcon, Modifier.size(40.dp))
            Text("CHROMORA", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineMedium,
                fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.animateContentSize(), contentAlignment = Alignment.CenterEnd) {
            if (activeQuery != null) {
                Surface(
                    modifier = Modifier.widthIn(max = 190.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { haptics.click(); onSearch() }, modifier = Modifier.size(40.dp)) {
                            Icon(painterResource(R.drawable.ic_search), contentDescription = "Edit search: $activeQuery", modifier = Modifier.size(20.dp))
                        }
                        Text(activeQuery, modifier = Modifier.weight(1f, fill = false).widthIn(max = 112.dp).clickable { haptics.click(); onSearch() },
                            style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { haptics.click(); onClearSearch() }, modifier = Modifier.size(40.dp)) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = "Clear search")
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun MessagePanel(message: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick) { Text(action) }
    }
}

private class TileOrigin(var bounds: Rect? = null)

@Composable
private fun WallpaperTile(wallpaper: Wallpaper, settings: AppSettings, filters: Filters, privacy: PrivacyOptions, allowNsfw: Boolean,
    onClick: (Rect?) -> Unit, onLike: ((Wallpaper) -> Unit)? = null) {
    val tileOrigin = remember(wallpaper.id) { TileOrigin() }
    val haptics = rememberChromoraHaptics()
    val ratio = wallpaperTileRatio(wallpaper.width, wallpaper.height)
    var likeAnimationKey by remember(wallpaper.id) { mutableIntStateOf(0) }
    val canLike = onLike != null && wallpaper.purity != Purity.UNKNOWN && filters.allows(wallpaper.purity) &&
        (wallpaper.purity != Purity.NSFW || allowNsfw)
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).onGloballyPositioned { tileOrigin.bounds = it.boundsInRoot() }.clip(RoundedCornerShape(settings.corners.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        ProtectedImageGate(purity = wallpaper.purity, allowed = filters.allows(wallpaper.purity) && (wallpaper.purity != Purity.NSFW || allowNsfw), options = privacy,
            viewer = false, onOpen = { haptics.click(); onClick(tileOrigin.bounds) },
            onLongClick = if (canLike) ({ haptics.longPress(); onLike(wallpaper); likeAnimationKey++ }) else null,
            motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()) {
            if (!wallpaper.thumbnail.isNullOrBlank()) {
                val preferred = remember(wallpaper.id, wallpaper.thumbnail) { originalThumbnailUrl(wallpaper.thumbnail, wallpaper.id) }
                var imageUrl by remember(wallpaper.id, wallpaper.thumbnail) { mutableStateOf(preferred) }
                AsyncImage(model = imageUrl, contentDescription = "${wallpaper.purity.name} wallpaper ${wallpaper.id}", contentScale = if (settings.crop) ContentScale.Crop else ContentScale.Fit, modifier = Modifier.fillMaxSize(),
                    onError = { if (imageUrl == preferred) imageUrl = wallpaper.thumbnail.takeIf { it != preferred } ?: fallbackThumbnailUrl(preferred, wallpaper.id) ?: imageUrl })
            } else Text("Image unavailable", modifier = Modifier.align(Alignment.Center))
        }
        val rating = ratingColors(wallpaper.purity)
        if (wallpaper.purity == Purity.SKETCHY || wallpaper.purity == Purity.NSFW || wallpaper.purity == Purity.UNKNOWN) {
            Box(Modifier.matchParentSize().border(2.dp, rating.outline, RoundedCornerShape(settings.corners.dp)))
        }
        if (settings.showPurityBadges && wallpaper.purity != Purity.SFW) {
            Surface(modifier = Modifier.align(Alignment.BottomStart).padding(6.dp), color = rating.background, contentColor = rating.foreground, shape = CircleShape) {
                Text(wallpaper.purity.name, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        if (settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()) LikeBurstOverlay(likeAnimationKey)
    }
}

@Composable
private fun LikeBurstOverlay(trigger: Int) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
    }
    val value = progress.value
    if (trigger == 0 || value >= 1f) return
    val heart = Color(0xFFFF5277)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val unit = size.minDimension
            val fade = (1f - value).coerceIn(0f, 1f)
            drawCircle(heart.copy(alpha = fade * 0.9f), radius = unit * (0.11f + 0.18f * value), center = center, style = Stroke(width = unit * 0.012f))
            for (index in 0 until 8) {
                val angle = index * (PI / 4.0).toFloat()
                val inner = unit * (0.16f + 0.06f * value)
                val outer = inner + unit * 0.055f * fade
                val start = androidx.compose.ui.geometry.Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
                val end = androidx.compose.ui.geometry.Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
                drawLine(heart.copy(alpha = fade), start, end, strokeWidth = unit * 0.012f)
            }
        }
        val heartScale = when {
            value < 0.18f -> 0.28f + value / 0.18f * 1.05f
            value < 0.34f -> 1.33f - (value - 0.18f) / 0.16f * 0.36f
            else -> 0.97f - (value - 0.34f) / 0.66f * 0.22f
        }
        Box(Modifier.size(76.dp).graphicsLayer {
            scaleX = heartScale
            scaleY = heartScale
            rotationZ = if (value < 0.3f) -10f + value / 0.3f * 10f else 0f
            alpha = if (value < 0.58f) 1f else (1f - (value - 0.58f) / 0.42f).coerceIn(0f, 1f)
        }, contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = Color(0xCC17151D), shadowElevation = 8.dp) {
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_favorite), contentDescription = "Added to Liked", tint = heart, modifier = Modifier.size(48.dp))
                }
            }
        }
    }
}



