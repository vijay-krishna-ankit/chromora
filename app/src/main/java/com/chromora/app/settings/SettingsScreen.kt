package com.chromora.app.settings

import android.content.Intent
import android.animation.ValueAnimator
import android.content.Context
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chromora.app.FilterDialog
import com.chromora.app.ActionButton
import com.chromora.app.ChromoraToggle
import com.chromora.app.OptionDial
import com.chromora.app.BuildConfig
import com.chromora.app.R
import com.chromora.app.RestartActivity
import com.chromora.app.BottomPill
import com.chromora.app.DockOrb
import com.chromora.app.rememberDockBackdrop
import com.chromora.app.dockBackdropSource
import com.chromora.app.ChromoraBrandMark
import com.chromora.app.chromoraIconBackground
import com.chromora.app.rememberChromoraHaptics
import com.chromora.app.data.Filters
import com.chromora.app.data.Purity
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.MediaPresentation
import com.chromora.app.privacy.ProtectedImageGate
import com.chromora.app.data.CompositionGuide
import com.chromora.app.privacy.ratingColors
import com.chromora.app.account.AccountSection
import com.chromora.app.account.AccountViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.roundToInt

internal enum class SettingsSection(val title: String, val icon: Int) {
    OVERVIEW("Settings", R.drawable.ic_settings), ACCOUNT("Account", R.drawable.ic_account), PRIVACY("Content privacy", R.drawable.ic_privacy),
    APPEARANCE("Appearance", R.drawable.ic_palette), LAYOUT("Feed layout", R.drawable.ic_layout),
    MOTION("Motion", R.drawable.ic_motion), STORAGE("Storage", R.drawable.ic_storage),
    EXPERIMENTAL("Wallpaper setter", R.drawable.ic_wallpaper), ABOUT("About Chromora", R.drawable.ic_info)
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun SettingsScreen(model: SettingsViewModel, accountModel: AccountViewModel, allowNsfw: Boolean, section: SettingsSection,
    onSectionSelected: (SettingsSection) -> Unit, onDefaultFiltersChanged: () -> Unit, onAppLockChange: (Boolean) -> Unit,
    onChooseDownloadFolder: () -> Unit, onUseDefaultDownloadFolder: () -> Unit, onFindExistingDownloads: () -> Unit) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val huePreview by model.huePreview.collectAsStateWithLifecycle()
    val dockTintPreview by model.dockTintPreview.collectAsStateWithLifecycle()
    val dockFrostPreview by model.dockFrostPreview.collectAsStateWithLifecycle()
    val dockRefractionPreview by model.dockRefractionPreview.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val cacheLimit by model.cacheLimit.collectAsStateWithLifecycle()
    val cacheUsage by model.cacheUsage.collectAsStateWithLifecycle()
    val cacheRestartPrompt by model.cacheRestartPrompt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val iconUnlockScope = rememberCoroutineScope()
    val haptics = rememberChromoraHaptics()
    BackHandler(enabled = section != SettingsSection.OVERVIEW) { onSectionSelected(SettingsSection.OVERVIEW) }
    var editFilters by rememberSaveable { mutableStateOf(false) }
    var showCustomTheme by rememberSaveable { mutableStateOf(false) }
    var catTapCount by remember { mutableIntStateOf(0) }
    var showIconUnlock by remember { mutableStateOf(false) }
    var kittenPeeks by remember { mutableStateOf(emptyList<KittenPeek>()) }
    var retractKittens by remember { mutableStateOf(false) }
    val onCatTap = {
        if (!settings.iconPackUnlocked) {
            vibrateCatTap(context)
            if (retractKittens) {
                kittenPeeks = emptyList()
                retractKittens = false
            }
            val next = catTapCount + 1
            val edge = KittenEdge.entries[Random.nextInt(KittenEdge.entries.size)]
            val peek = KittenPeek(kind = next - 1, edge = edge, position = Random.nextFloat().coerceIn(0.16f, 0.84f))
            kittenPeeks = kittenPeeks + peek
            if (next >= 7) {
                catTapCount = 0
                model.unlockIconPack()
                showIconUnlock = true
                iconUnlockScope.launch { delay(80); vibrateIconUnlock(context) }
            }
            else catTapCount = next
        }
    }
    LaunchedEffect(catTapCount, settings.iconPackUnlocked, section) {
        if (section != SettingsSection.ABOUT || settings.iconPackUnlocked) {
            if (catTapCount > 0) catTapCount = 0
            if (kittenPeeks.isNotEmpty()) retractKittens = true
        } else if (catTapCount > 0) {
            val tapCountAtStart = catTapCount
            delay(2500)
            if (catTapCount == tapCountAtStart) {
                catTapCount = 0
                retractKittens = true
            }
        }
    }
    LaunchedEffect(retractKittens) {
        if (retractKittens) {
            delay(460)
            if (catTapCount == 0) kittenPeeks = emptyList()
            retractKittens = false
        }
    }
    LaunchedEffect(section) {
        while (section == SettingsSection.STORAGE) { model.refreshCacheUsage(); delay(2000) }
    }
    Surface(Modifier.fillMaxSize(), color = if (settings.palette == "Custom" && settings.appearance != "AMOLED") Color.Transparent else MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SettingsPageHeader(section) { haptics.click(); onSectionSelected(SettingsSection.OVERVIEW) }
            HorizontalDivider()
            val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomSpace = 100.dp + navigationBottom
            AnimatedContent(
                targetState = section,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (settings.motion != "Standard" || !ValueAnimator.areAnimatorsEnabled()) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else if (targetState == SettingsSection.OVERVIEW) {
                        (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(150)))
                    } else {
                        (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(150)))
                    }
                },
                label = "settings page navigation"
            ) { page ->
                if (page == SettingsSection.OVERVIEW) {
                    SettingsCategoryOverview(
                        modifier = Modifier.fillMaxSize(),
                        bottomSpace = bottomSpace,
                        settings = settings,
                        onSelect = onSectionSelected
                    )
                } else {
                val contentScroll = rememberScrollState()
                LaunchedEffect(page) { contentScroll.scrollTo(0) }
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                Column(Modifier.fillMaxSize().verticalScroll(contentScroll).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomSpace), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
                    when (page) {
                        SettingsSection.OVERVIEW -> Unit
                        SettingsSection.ACCOUNT -> {
                            AccountSection(accountModel)
                        }
                        SettingsSection.PRIVACY -> {
                            SettingsGroup("App security") {
                                PrivacySwitch("App lock", settings.appLockEnabled, onAppLockChange, "Use your fingerprint or device lock to protect Chromora.", motionEnabled = settings.motion == "Standard")
                                if (settings.appLockEnabled) {
                                    AppLockTimeoutPicker(settings.appLockTimeoutMinutes, settings.motion != "Off", model::setAppLockTimeout)
                                    SettingsDescription("Choose how long Chromora can remain in the background before it locks.")
                                }
                                SettingsDescription("Recent-app previews are protected when sensitive content is present.")
                            }
                            SettingsGroup("Thumbnail privacy") {
                                SettingsDescription("These choices apply across Home, search results and Library. Unknown-rated remote images remain hidden in the viewer.")
                                ThumbnailPrivacyPreview(settings)
                                PrivacySwitch("Blur Sketchy thumbnails", settings.blurSketchy, model::blurSketchy, "Conceal thumbnails rated Sketchy in grids.", motionEnabled = settings.motion == "Standard")
                                PrivacySwitch("Blur NSFW thumbnails", settings.blurNsfw, model::blurNsfw, "Conceal thumbnails rated NSFW in grids.", motionEnabled = settings.motion == "Standard")
                                PrivacySwitch("Blur unknown thumbnails", settings.blurUnknown, model::blurUnknown, "Conceal thumbnails whose rating is unknown.", motionEnabled = settings.motion == "Standard")
                                PrivacySwitch("Show purity badges on thumbnails", settings.showPurityBadges, model::purityBadges, "Label images with their content rating.", motionEnabled = settings.motion == "Standard")
                                ActionButton(onClick = model::resetPrivacy, icon = R.drawable.ic_refresh) { Text("Reset privacy controls") }
                            }
                            SettingsGroup("Home defaults") {
                                SettingsDescription("Choose which wallpapers appear when you open the app.")
                                ActionButton(onClick = { editFilters = true }, icon = R.drawable.ic_filters) { Text("Edit Home default filters") }
                            }
                        }
                        SettingsSection.APPEARANCE -> {
                            SettingsGroup("Display") {
                            AppearanceModeChoices(settings.appearance, model::appearance)
                            key(showCustomTheme) {
                                PaletteChoices(settings.palette, huePreview ?: settings.customHue, settings.gradientPoints, settings.motion != "Off") { name ->
                                    if (name == "Custom") showCustomTheme = true else model.palette(name)
                                }
                            }
                            if (settings.palette == "Custom") {
                                ActionButton(onClick = { showCustomTheme = true }, icon = R.drawable.ic_palette) { Text("Edit custom theme") }
                                if (settings.appearance == "AMOLED") Text("AMOLED keeps the background black; switch mode to see the gradient.", style = MaterialTheme.typography.bodySmall)
                            }
                            TextSizeSlider(settings.fontScale, model::fontScale)
                            }
                            SettingsGroup("Navigation dock") {
                            DockAppearancePreview(settings, dockTintPreview ?: settings.dockTint, dockFrostPreview ?: settings.dockFrost, dockRefractionPreview ?: settings.dockRefraction)
                            SettingsDial("Dock style", SettingsRepository.dockGlassStyles, settings.dockGlassStyle, settings.motion != "Off", "dock_glass", model::dockGlassStyle)
                            if (settings.dockGlassStyle == "Glass") {
                                DockEffectSlider("Tint", settings.dockTint, model::previewDockTint, model::dockTint)
                                DockEffectSlider("Frost", settings.dockFrost, model::previewDockFrost, model::dockFrost)
                                DockEffectSlider("Refraction", settings.dockRefraction, model::previewDockRefraction, model::dockRefraction)
                                SettingsDescription("Tint 0 removes the color overlay. Icons gain an outline when needed for contrast. Refraction is available on Android 13 and later.")
                            }
                            }
                            SettingsGroup("Theme files") {
                            SettingsDescription("Theme files include appearance and layout, never your API key or filters. Reset restores appearance and feed layout defaults.")
                            ThemeTransferActions(model)
                            }
                        }
                        SettingsSection.LAYOUT, SettingsSection.MOTION -> {
                            FeedLayoutControls(settings, model::columns, model::corners, model::spacing, model::crop, model::motion, model::dockOrbLeading)
                        }
                        SettingsSection.STORAGE -> {
                            SettingsGroup("Image cache") {
                            val usage = cacheUsage
                            CacheUsageSummary(usage)
                            SettingsDial("Cache limit", cacheLimitOptions.map { "$it MB" }, "$cacheLimit MB", settings.motion != "Off", "cache_limit_dial") { model.cacheLimit(it.substringBefore(' ').toInt()) }
                            if (usage != null && usage.second != cacheLimit * CACHE_MEGABYTE) {
                                Text("Restart Chromora to apply the new limit. The current limit remains ${usage.second / CACHE_MEGABYTE} MB until then.", style = MaterialTheme.typography.bodySmall)
                                ActionButton(onClick = model::requestCacheRestart, icon = R.drawable.ic_refresh) { Text("Restart Chromora") }
                            }
                            Text("Clear cached image previews and originals. Saved downloads and your API key stay on the device.", style = MaterialTheme.typography.bodyMedium)
                            ActionButton(onClick = model::clearCache, icon = R.drawable.ic_storage) { Text("Clear image cache") }
                            }
                            SettingsGroup("Download folder") {
                            val folderLabel = settings.downloadFolderUri?.let { value ->
                                runCatching { android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(value)).substringAfter(':') }
                                    .getOrNull()?.takeIf { it.isNotBlank() } ?: "Selected folder"
                            } ?: "Pictures/Chromora"
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Current folder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(folderLabel, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            SettingsDescription("Choose where saved wallpapers are written. Android grants access only to the folder you select.")
                            ActionButton(onClick = onChooseDownloadFolder, icon = R.drawable.ic_folder) { Text("Choose download folder") }
                            if (settings.downloadFolderUri != null) TextButton(onClick = onUseDefaultDownloadFolder) { Text("Use Pictures/Chromora") }
                            if (settings.downloadFolderUri == null) TextButton(onClick = onFindExistingDownloads) { Text("Find existing images") }
                            }
                            SettingsGroup("Preloading") {
                            SettingsDial("Preload nearby wallpapers", SettingsRepository.preloadModes, settings.preloadMode, settings.motion != "Off", "preload_dial", model::preloadMode)
                            SettingsDescription("Preloading uses data to make swiping faster. Wi-Fi only is the default.")
                            }
                            SettingsGroup("Backup & restore") {
                            SettingsDescription("Export or restore Likes, Home defaults and saved filter presets. API keys and downloaded files are never included.")
                            UserDataTransferActions(model)
                            }
                        }
                        SettingsSection.EXPERIMENTAL -> {
                            WallpaperSetterSettings(settings, model::experimentalRotation, model::wallpaperGuide, model::wallpaperGestureHint)
                        }
                        SettingsSection.ABOUT -> {
                            AboutIdentity(settings.selectedAppIcon)
                            SettingsGroup("About & attribution") {
                            Text("Chromora is a wallpaper discovery app built around Wallhaven. Browse a live feed, search and filter by your preferences, then preview images before downloading or setting them as wallpaper.", style = MaterialTheme.typography.bodyMedium)
                            Text("Your Likes and app preferences are stored locally on this device. Wallpaper listings and image content are provided by Wallhaven and their contributors.", style = MaterialTheme.typography.bodySmall)
                            Text("Chromora is an independent app and is not affiliated with or endorsed by Wallhaven. Wallpapers are provided through Wallhaven and may be subject to rights held by their respective creators or other rights holders. Check the wallpaper's source and applicable license before sharing or reusing it.", style = MaterialTheme.typography.bodySmall)
                            val contactLinkColor = MaterialTheme.colorScheme.primary
                            Text(buildAnnotatedString {
                                append("For copyright concerns about an image hosted on Wallhaven, see ")
                                withLink(LinkAnnotation.Clickable("wallhaven-contact", TextLinkStyles(style = SpanStyle(color = contactLinkColor, textDecoration = TextDecoration.Underline))) {
                                    runCatching {
                                        val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
                                            .setData(Uri.parse("https://wallhaven.cc/contact"))
                                        context.startActivity(browser)
                                    }.onFailure { Toast.makeText(context, "Couldn't open the browser", Toast.LENGTH_SHORT).show() }
                                }) { append("Wallhaven's contact page") }
                                append(".")
                            }, style = MaterialTheme.typography.bodySmall)
                            }
                            if (settings.iconPackUnlocked) {
                                SettingsGroup("Launcher icon") {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("App icon", style = MaterialTheme.typography.titleSmall)
                                        Text("Choose a launcher icon and matching Chromora splash and loading style.", style = MaterialTheme.typography.bodySmall)
                                    }
                                    CartoonCat(phase = 0, happy = true, animate = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(), modifier = Modifier.size(76.dp))
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingsRepository.appIconChoices.forEach { icon ->
                                        val name = customIconName(icon)
                                        val active = settings.selectedAppIcon == icon
                                        val shape = RoundedCornerShape(14.dp)
                                        Column(Modifier.width(78.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
                                            .clickable { haptics.selection(); model.selectAppIcon(icon) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(chromoraIconBackground(icon)), contentAlignment = Alignment.Center) {
                                                val texture = when (icon) {
                                                    2 -> R.drawable.ic_chromora_cyberpunk_launcher_background
                                                    3 -> R.drawable.ic_chromora_aurora_sky
                                                    7 -> R.drawable.ic_chromora_retro_paper
                                                    else -> null
                                                }
                                                if (texture != null) Image(painterResource(texture), contentDescription = null,
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                ChromoraBrandMark(icon, Modifier.size(if (icon == 2 || icon == 8 || icon == 11) 64.dp else 60.dp))
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center)
                                            if (active) Text("Active", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                }
                            }
                            SettingsGroup("Links & support") {
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wallhaven.cc"))) } }) { Text("Open Wallhaven") }
                            ActionButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wallhaven.cc/contact"))) } }) { Text("Wallhaven copyright contact") }
                            ActionButton(onClick = {
                                runCatching {
                                    val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
                                        .setData(Uri.parse("https://github.com/vijay-krishna-ankit/chromora/issues"))
                                    context.startActivity(browser)
                                }.onFailure {
                                    Toast.makeText(context, "Couldn't open the browser", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(painterResource(R.drawable.ic_bug_report), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Report a bug")
                            }
                            }
                            if (!settings.iconPackUnlocked) {
                                UnlockCat(phase = catTapCount, animate = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(), onTap = onCatTap)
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
        if (kittenPeeks.isNotEmpty()) KittenPeeksOverlay(kittenPeeks, retractKittens, Modifier.fillMaxSize())
        }
    }
    if (cacheRestartPrompt) AlertDialog(onDismissRequest = model::dismissCacheRestart,
        title = { Text("Restart Chromora?") },
        text = { Text("Restart to apply the $cacheLimit MB cache limit. Active downloads may be interrupted.") },
        confirmButton = { TextButton(onClick = {
            runCatching {
                context.startActivity(Intent(context, RestartActivity::class.java).putExtra(RestartActivity.EXTRA_OLD_PID, android.os.Process.myPid()))
            }.onFailure { model.restartFailed() }
        }) { Text("Restart") } },
        dismissButton = { TextButton(onClick = model::dismissCacheRestart) { Text("Later") } })
    if (showIconUnlock) IconPackUnlockedDialog(settings.selectedAppIcon, animate = settings.motion != "Off", onDismiss = {
        showIconUnlock = false
        retractKittens = true
    })
    if (showCustomTheme) CustomThemeDialog(settings.gradientPoints, settings.customPoints, settings.customHue, settings.customThemeStyle,
        appearance = settings.appearance, motionEnabled = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled(),
        onApply = model::applyCustomTheme, onDismiss = { showCustomTheme = false })
    if (editFilters) FilterDialog(initial = settings.defaultFilters, onDismiss = { editFilters = false }, allowNsfw = allowNsfw, settingsModel = model,
        title = "Home defaults", actionLabel = "Save defaults", description = "These filters are applied when you return to Home.", onApply = { value: Filters ->
        val error = value.validate()
        if (error == null) {
            if (value != settings.defaultFilters) onDefaultFiltersChanged()
            model.defaultFilters(value)
        }
        error
    })
}

private fun vibrateCatTap(context: Context) {
    runCatching {
        context.getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }
            ?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

private fun vibrateIconUnlock(context: Context) {
    runCatching {
        context.getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }
            ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 65, 45, 90, 45, 210), -1))
    }
}

private fun customIconName(icon: Int): String = when (icon) {
    0 -> "Default"
    2 -> "Cyberpunk"
    3 -> "Aurora"
    7 -> "Retro"
    8 -> "Cosmic"
    10 -> "Pastel"
    11 -> "Stained Glass"
    12 -> "Enamel Garden"
    13 -> "Ink & Gold"
    14 -> "Crystal"
    else -> "Spectrum"
}

private enum class KittenEdge { TOP, RIGHT, BOTTOM, LEFT }
private data class KittenPeek(val kind: Int, val edge: KittenEdge, val position: Float)

@Composable
private fun KittenPeeksOverlay(peekList: List<KittenPeek>, retract: Boolean, modifier: Modifier = Modifier) {
    Box(modifier) {
        peekList.forEach { kitten ->
            val progress by animateFloatAsState(
                targetValue = if (retract) 0f else 1f,
                animationSpec = tween(durationMillis = 360),
                label = "kitten peek ${kitten.kind}"
            )
            Canvas(Modifier.fillMaxSize()) {
                val head = 24.dp.toPx()
                val travel = head * 0.78f * progress
                val center = when (kitten.edge) {
                    KittenEdge.LEFT -> androidx.compose.ui.geometry.Offset(-head * 0.48f + travel, size.height * kitten.position)
                    KittenEdge.RIGHT -> androidx.compose.ui.geometry.Offset(size.width + head * 0.48f - travel, size.height * kitten.position)
                    KittenEdge.TOP -> androidx.compose.ui.geometry.Offset(size.width * kitten.position, -head * 0.48f + travel)
                    KittenEdge.BOTTOM -> androidx.compose.ui.geometry.Offset(size.width * kitten.position, size.height + head * 0.48f - travel)
                }
                val rotation = when (kitten.edge) {
                    KittenEdge.TOP -> 180f
                    KittenEdge.RIGHT -> -90f
                    KittenEdge.BOTTOM -> 0f
                    KittenEdge.LEFT -> 90f
                }
                rotate(rotation, center) {
                    drawKittenFace(kitten.kind, center, head)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKittenFace(kind: Int, center: androidx.compose.ui.geometry.Offset, head: Float) {
    val fur = listOf(Color(0xFFE99A43), Color(0xFF87909D), Color(0xFFF1E9D8), Color(0xFFF2D6A3), Color(0xFF34343D), Color(0xFFF7F4EC), Color(0xFF9A6543))[kind]
    val accent = listOf(Color(0xFFB75D27), Color(0xFF505763), Color(0xFFE67B44), Color(0xFF725042), Color(0xFF171820), Color(0xFFA6AFB7), Color(0xFF67412E))[kind]
    val muzzle = listOf(Color(0xFFFFE5C4), Color(0xFFE9E9E8), Color(0xFFFAF7EE), Color(0xFFFFEAD0), Color(0xFFF3F0EA), Color(0xFFFFFFFF), Color(0xFFF2D5B8))[kind]
    val eye = listOf(Color(0xFF4A9C54), Color(0xFF70B5A4), Color(0xFFB99A39), Color(0xFF64A9AD), Color(0xFFFFC94F), Color(0xFF6D9A68), Color(0xFF9DAD4A))[kind]
    val cx = center.x
    val cy = center.y
    val radius = head * 0.40f
    val earPath = Path().apply {
        moveTo(cx - head * 0.34f, cy - head * 0.25f)
        quadraticTo(cx - head * 0.47f, cy - head * 0.51f, cx - head * 0.31f, cy - head * 0.40f)
        quadraticTo(cx - head * 0.21f, cy - head * 0.34f, cx - head * 0.12f, cy - head * 0.31f)
        close()
        moveTo(cx + head * 0.34f, cy - head * 0.25f)
        quadraticTo(cx + head * 0.47f, cy - head * 0.51f, cx + head * 0.31f, cy - head * 0.40f)
        quadraticTo(cx + head * 0.21f, cy - head * 0.34f, cx + head * 0.12f, cy - head * 0.31f)
        close()
    }
    drawPath(earPath, fur)
    val earInner = Path().apply {
        moveTo(cx - head * 0.34f, cy - head * 0.31f)
        quadraticTo(cx - head * 0.40f, cy - head * 0.45f, cx - head * 0.31f, cy - head * 0.38f)
        lineTo(cx - head * 0.24f, cy - head * 0.34f)
        close()
        moveTo(cx + head * 0.34f, cy - head * 0.31f)
        quadraticTo(cx + head * 0.40f, cy - head * 0.45f, cx + head * 0.31f, cy - head * 0.38f)
        lineTo(cx + head * 0.24f, cy - head * 0.34f)
        close()
    }
    drawPath(earInner, Color(0xFFE9A6A2))
    val facePath = Path().apply {
        moveTo(cx - head * 0.29f, cy - head * 0.30f)
        quadraticTo(cx, cy - head * 0.54f, cx + head * 0.29f, cy - head * 0.30f)
        quadraticTo(cx + head * 0.46f, cy - head * 0.08f, cx + head * 0.38f, cy + head * 0.19f)
        lineTo(cx - head * 0.38f, cy + head * 0.19f)
        quadraticTo(cx - head * 0.46f, cy - head * 0.08f, cx - head * 0.29f, cy - head * 0.30f)
        close()
    }
    drawPath(facePath, fur)

    // Each coat gets a distinct face marking so the seven peeks read as different cats.
    when (kind) {
        0, 6 -> {
            drawLine(accent, androidx.compose.ui.geometry.Offset(cx, cy - head * 0.30f), androidx.compose.ui.geometry.Offset(cx, cy - head * 0.21f), strokeWidth = head * 0.04f)
            drawLine(accent, androidx.compose.ui.geometry.Offset(cx - head * 0.22f, cy - head * 0.27f), androidx.compose.ui.geometry.Offset(cx - head * 0.14f, cy - head * 0.19f), strokeWidth = head * 0.035f)
            drawLine(accent, androidx.compose.ui.geometry.Offset(cx + head * 0.22f, cy - head * 0.27f), androidx.compose.ui.geometry.Offset(cx + head * 0.14f, cy - head * 0.19f), strokeWidth = head * 0.035f)
        }
        2 -> {
            drawCircle(Color(0xFFE68043), head * 0.10f, androidx.compose.ui.geometry.Offset(cx - head * 0.27f, cy - head * 0.12f))
            drawCircle(Color(0xFF45424A), head * 0.09f, androidx.compose.ui.geometry.Offset(cx + head * 0.28f, cy - head * 0.12f))
        }
        3 -> {
            drawCircle(accent, head * 0.09f, androidx.compose.ui.geometry.Offset(cx - head * 0.3f, cy - head * 0.12f))
            drawCircle(accent, head * 0.09f, androidx.compose.ui.geometry.Offset(cx + head * 0.3f, cy - head * 0.12f))
        }
        4 -> drawOval(muzzle, topLeft = androidx.compose.ui.geometry.Offset(cx - head * 0.06f, cy - head * 0.32f), size = androidx.compose.ui.geometry.Size(head * 0.12f, head * 0.24f))
        5 -> drawCircle(accent, head * 0.09f, androidx.compose.ui.geometry.Offset(cx + head * 0.3f, cy - head * 0.12f))
    }

    val eyeY = cy - head * 0.06f
    listOf(-1f, 1f).forEach { direction ->
        val eyeCenter = androidx.compose.ui.geometry.Offset(cx + direction * head * 0.16f, eyeY)
        drawOval(Color.White, topLeft = androidx.compose.ui.geometry.Offset(eyeCenter.x - head * 0.06f, eyeCenter.y - head * 0.05f), size = androidx.compose.ui.geometry.Size(head * 0.12f, head * 0.10f))
        drawCircle(eye, head * 0.037f, eyeCenter)
        drawCircle(Color(0xFF20212A), head * 0.018f, eyeCenter)
        drawCircle(Color.White, head * 0.01f, androidx.compose.ui.geometry.Offset(eyeCenter.x - head * 0.01f, eyeCenter.y - head * 0.018f))
    }

    drawCircle(muzzle, head * 0.10f, androidx.compose.ui.geometry.Offset(cx - head * 0.08f, cy + head * 0.11f))
    drawCircle(muzzle, head * 0.10f, androidx.compose.ui.geometry.Offset(cx + head * 0.08f, cy + head * 0.11f))
    val nose = Path().apply {
        moveTo(cx - head * 0.045f, cy + head * 0.15f)
        quadraticTo(cx, cy + head * 0.21f, cx + head * 0.045f, cy + head * 0.15f)
        quadraticTo(cx, cy + head * 0.12f, cx - head * 0.045f, cy + head * 0.15f)
        close()
    }
    drawPath(nose, Color(0xFFE77E8A))
}

@Composable
private fun IconPackUnlockedDialog(selectedIcon: Int, animate: Boolean, onDismiss: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "icon unlock celebration")
    val phase = if (animate) {
        val animated by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "confetti")
        animated
    } else 0.5f
    val pulse = if (animate) {
        val animated by transition.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "logo pulse")
        animated
    } else 1f
    Dialog(onDismissRequest = onDismiss) {
        Surface(Modifier.fillMaxWidth().heightIn(min = 360.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp, shadowElevation = 12.dp) {
            Box(Modifier.fillMaxWidth().heightIn(min = 360.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val colors = listOf(Color(0xFF0489D1), Color(0xFF36AD50), Color(0xFFF8C400), Color(0xFFF28A00), Color(0xFFE64128), Color(0xFFBA75EF))
                    repeat(38) { index ->
                        val x = ((index * 0.618f) % 1f) * size.width
                        val y = (((phase + index * 0.137f) % 1f)) * size.height
                        val radius = 2.dp.toPx() + (index % 3) * 1.dp.toPx()
                        drawCircle(colors[index % colors.size], radius = radius, center = androidx.compose.ui.geometry.Offset(x, y))
                    }
                }
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChromoraBrandMark(selectedIcon, Modifier.size(112.dp).graphicsLayer { scaleX = pulse; scaleY = pulse })
                    Text("Icon collection unlocked!", style = MaterialTheme.typography.headlineSmall)
                    Text("You have unlocked the Chromora icon collection. Choose an icon in About; its splash and loading animation will follow it.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onDismiss) { Text("Explore icons") }
                }
            }
        }
    }
}

@Composable
internal fun FeedLayoutControls(settings: AppSettings, onColumns: (Int) -> Unit, onCorners: (Int) -> Unit,
    onSpacing: (Int) -> Unit, onCrop: (Boolean) -> Unit, onMotion: (String) -> Unit, onOrbLeading: ((Boolean) -> Unit)? = null) {
    SettingsGroup("Live preview") {
        SettingsDescription("Illustration of your current phone grid settings. Larger screens adapt to the available width.")
        FeedGridPreview(settings)
    }
    SettingsGroup("Grid") {
        LayoutChoices("Phone columns", listOf("2", "3", "4", "5"), settings.columns.toString()) { onColumns(it.toInt()) }
        LayoutChoices("Spacing", listOf("Compact", "Comfortable", "Roomy"), when (settings.spacing) { 4 -> "Compact"; 16 -> "Roomy"; else -> "Comfortable" }) {
            onSpacing(when (it) { "Compact" -> 4; "Roomy" -> 16; else -> 10 })
        }
    }
    SettingsGroup("Images") {
        LayoutChoices("Thumbnail corners", listOf("0 dp", "8 dp", "16 dp", "24 dp"), "${settings.corners} dp") { onCorners(it.substringBefore(' ').toInt()) }
        ThumbnailFitChoices(settings.crop, onCrop)
        SettingsDescription("Fill crops images to cover their tiles; Fit shows the whole image.")
    }
    if (onOrbLeading != null) FeedNavigationControls(settings, onOrbLeading)
    SettingsGroup("Motion") {
        LayoutChoices("App animations", listOf("Off", "Reduced", "Standard"), settings.motion, onMotion)
        SettingsDescription("Controls animations across Chromora. System animation settings are respected.")
    }
}

@Composable
private fun FeedNavigationControls(settings: AppSettings, onOrbLeading: (Boolean) -> Unit) {
    SettingsGroup("Navigation") {
        LayoutChoices("Context orb position", listOf("Leading", "Trailing"), if (settings.dockOrbLeading) "Leading" else "Trailing") { onOrbLeading(it == "Leading") }
        SettingsDescription("Leading follows the start side of your language direction.")
    }
}

@Composable
private fun ThumbnailFitChoices(crop: Boolean, onCrop: (Boolean) -> Unit) {
    val haptics = rememberChromoraHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Thumbnail fit", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "Fit", true to "Fill").forEach { (value, label) ->
                val selected = crop == value
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .selectable(selected, role = Role.RadioButton) { haptics.selection(); onCrop(value) }
                    .semantics { contentDescription = "Thumbnail fit: $label" }.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth(if (value) 1f else 0.65f).fillMaxHeight(if (value) 1f else 0.72f)
                            .clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_wallpaper), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                        }
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Text(if (value) "Fill tile" else "Show whole image", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}
@Composable
internal fun ThumbnailPrivacyPreview(settings: AppSettings) {
    val options = PrivacyOptions(settings.blurSketchy, settings.blurNsfw, settings.blurUnknown)
    val samples = listOf(Purity.SKETCHY to "Sketchy", Purity.NSFW to "NSFW", Purity.UNKNOWN to "Unknown")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Thumbnail preview", style = MaterialTheme.typography.labelLarge)
        Text("Illustration only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            samples.forEach { (purity, label) ->
                val blurred = MediaPolicy.presentation(purity, true, options, viewer = false) == MediaPresentation.BLURRED
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp))
                        .semantics { contentDescription = "$label preview: ${if (blurred) "blurred" else "visible"}, ${if (settings.showPurityBadges) "badge shown" else "badge hidden"}" }) {
                        ProtectedImageGate(purity = purity, allowed = true, options = options, viewer = false) {
                            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(
                                MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer))))
                            Canvas(Modifier.fillMaxSize()) {
                                val mountain = Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.4f, size.height * 0.32f); lineTo(size.width * 0.65f, size.height * 0.64f); lineTo(size.width * 0.82f, size.height * 0.45f); lineTo(size.width, size.height * 0.7f); lineTo(size.width, size.height); close() }
                                drawPath(mountain, Color(0xFF627596).copy(alpha = 0.75f))
                            }
                        }
                        if (settings.showPurityBadges) {
                            val colors = ratingColors(purity)
                            Surface(modifier = Modifier.align(Alignment.BottomStart).padding(4.dp), shape = CircleShape,
                                color = colors.background, contentColor = colors.foreground) {
                                Text(label, Modifier.padding(horizontal = 5.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun CacheUsageSummary(usage: Pair<Long, Long>?) {
    val locale = LocalConfiguration.current.locales[0]
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cache usage", style = MaterialTheme.typography.labelLarge)
            Text(if (usage == null) "Checking cache usage…" else "${String.format(locale, "%.1f", usage.first.toDouble() / CACHE_MEGABYTE)} MB of ${usage.second / CACHE_MEGABYTE} MB used", style = MaterialTheme.typography.bodyMedium)
            if (usage != null && usage.second > 0) LinearProgressIndicator(
                progress = { (usage.first.toFloat() / usage.second).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().clip(CircleShape).semantics { contentDescription = "Image cache usage" })
        }
    }
}

@Composable
internal fun UnlockCat(phase: Int = 0, animate: Boolean, onTap: () -> Unit) {
    CartoonCat(phase = phase, happy = false, animate = animate, modifier = Modifier.size(120.dp).clickable(role = Role.Button, onClick = onTap))
}

@Composable
internal fun AboutIdentity(icon: Int, onExplorer: (() -> Unit)? = null) {
    val context = LocalContext.current
    var versionTaps by remember { mutableIntStateOf(0) }
    SettingsGroup("Chromora") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChromoraBrandMark(icon, Modifier.size(52.dp), standalone = true)
            Text("Conjure your perfect screen.", style = MaterialTheme.typography.titleMedium)
        }
        Text("Version ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.clickable(role = Role.Button) {
                versionTaps++
                if (versionTaps == 7) {
                    versionTaps = 0
                    if (onExplorer != null) onExplorer() else Toast.makeText(context, "You're quite the explorer. I like it!", Toast.LENGTH_SHORT).show()
                }
            })
    }
}

@Composable
internal fun WallpaperSetterSettings(settings: AppSettings, onRotationChange: (Boolean) -> Unit,
    onGuideChange: (String, Boolean) -> Unit, onHintChange: (Boolean) -> Unit) {
    var chooseGuides by rememberSaveable { mutableStateOf(false) }
    SettingsGroup("Positioning") {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val accent = MaterialTheme.colorScheme.primary
                val panel = MaterialTheme.colorScheme.primaryContainer
                Canvas(Modifier.size(58.dp)) {
                    drawRoundRect(panel, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.18f))
                    rotate(-15f) {
                        drawRoundRect(accent.copy(alpha = 0.8f), topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.27f, size.height * 0.17f),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.46f, size.height * 0.66f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.06f))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Rotate while positioning", style = MaterialTheme.typography.titleSmall)
                    SettingsDescription("Use two fingers to rotate the wallpaper in the positioning preview.")
                }
            }
        }
        PrivacySwitch("Free rotate", settings.experimentalRotation, onRotationChange,
            "Twist with two fingers to rotate the wallpaper. Home and Lock can have different rotations.", motionEnabled = settings.motion == "Standard")
        PrivacySwitch("Show gesture hint", settings.wallpaperGestureHint, onHintChange,
            "Show positioning gestures when the wallpaper setter opens.", motionEnabled = settings.motion == "Standard")
    }
    SettingsGroup("Composition guides") {
        SettingsDescription("Choose which guides appear in the wallpaper setter. Guides are only shown in the preview; Off is always available.")
        OutlinedButton(onClick = { chooseGuides = true }) { Text("Choose guides (${settings.wallpaperGuides.size} selected)") }
    }
    if (chooseGuides) {
        AlertDialog(onDismissRequest = { chooseGuides = false }, title = { Text("Composition guides") },
            text = {
                Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    CompositionGuide.entries.filter { it != CompositionGuide.OFF }.forEach { option ->
                        val selected = option.name in settings.wallpaperGuides
                        Row(Modifier.fillMaxWidth().clickable { onGuideChange(option.name, !selected) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(option.label, Modifier.weight(1f))
                            Checkbox(checked = selected, onCheckedChange = null)
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { chooseGuides = false }) { Text("Done") } })
    }
}
@Composable
private fun SettingsGroup(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingsDescription(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun DockAppearancePreview(settings: AppSettings, tint: Int, frost: Int, refraction: Int) {
    val backdrop = rememberDockBackdrop(settings.dockGlassStyle == "Glass")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Dock preview", style = MaterialTheme.typography.labelLarge)
        Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(16.dp))
            .clearAndSetSemantics { contentDescription = "Dock preview: ${settings.dockGlassStyle}, tint $tint, frost $frost, refraction $refraction" }) {
            Box(Modifier.fillMaxSize().dockBackdropSource(backdrop).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(
                MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondaryContainer)))) {
                Canvas(Modifier.fillMaxSize()) {
                    val hills = Path().apply {
                        moveTo(0f, size.height); lineTo(0f, size.height * 0.65f); lineTo(size.width * 0.32f, size.height * 0.28f)
                        lineTo(size.width * 0.58f, size.height * 0.64f); lineTo(size.width * 0.78f, size.height * 0.39f)
                        lineTo(size.width, size.height * 0.6f); lineTo(size.width, size.height); close()
                    }
                    drawPath(hills, Color.Black.copy(alpha = 0.22f))
                }
            }
            BottomPill(selected = "Settings", onHome = {}, onLibrary = {}, onSettings = {},
                modifier = Modifier.align(Alignment.Center), motionEnabled = false,
                orb = DockOrb("Preview search", R.drawable.ic_search, {}, emptyList()), orbLeading = settings.dockOrbLeading,
                backdrop = backdrop, glassStyle = settings.dockGlassStyle, tint = tint, frost = frost, refraction = refraction)
        }
        SettingsDescription("Illustration only. Adjust the controls below to preview the dock.")
    }
}

@Composable
private fun FeedGridPreview(settings: AppSettings) {
    val gap = (settings.spacing * 0.45f).dp
    val corner = (settings.corners * 0.5f).dp
    val colors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.secondaryContainer)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)
        .semantics { contentDescription = "Grid preview: ${settings.columns} columns, ${if (settings.crop) "fill" else "fit"}" },
        verticalArrangement = Arrangement.spacedBy(gap)) {
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                repeat(settings.columns) { column ->
                    Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        val color = colors[(row + column) % colors.size]
                        Canvas(Modifier.fillMaxWidth(if (settings.crop) 1f else 0.7f).fillMaxHeight(if (settings.crop) 1f else 0.72f)) {
                            drawRect(color)
                            val hills = Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.38f, size.height * 0.3f); lineTo(size.width * 0.68f, size.height * 0.72f); lineTo(size.width * 0.82f, size.height * 0.48f); lineTo(size.width, size.height * 0.7f); lineTo(size.width, size.height); close() }
                            drawPath(hills, Color(0xFF667A9E).copy(alpha = 0.7f))
                            drawCircle(Color.White.copy(alpha = 0.7f), size.minDimension * 0.08f, androidx.compose.ui.geometry.Offset(size.width * 0.75f, size.height * 0.25f))
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun LayoutChoices(label: String, choices: List<String>, selected: String, onSelect: (String) -> Unit) {
    val haptics = rememberChromoraHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availablePerChoice = maxWidth.value / LocalDensity.current.fontScale / choices.size
        if (availablePerChoice < if (choices.any { it.length > 8 }) 76f else 45f) {
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                choices.forEach { choice ->
                    FilterChip(selected = choice == selected, onClick = { haptics.selection(); onSelect(choice) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "$label: $choice" }, label = { Text(choice) })
                }
            }
        } else {
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically) {
            choices.forEach { choice ->
                val active = choice == selected
                Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { haptics.selection(); onSelect(choice) })
                    .semantics { contentDescription = "$label: $choice" }, contentAlignment = Alignment.Center) {
                    Text(choice, style = MaterialTheme.typography.labelLarge, maxLines = 1, textAlign = TextAlign.Center,
                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        }
        }
    }
}

@Composable
internal fun AppLockTimeoutPicker(minutes: Int, animate: Boolean, onSelect: (Int) -> Unit) {
    val labels = listOf("Immediately", "1 minute", "2 minutes", "5 minutes")
    val current = appLockTimeoutOptions.indexOf(minutes).coerceAtLeast(0)
    SettingsDial("Lock after leaving", labels, labels[current], animate, "app_lock_timeout") { label ->
        onSelect(appLockTimeoutOptions[labels.indexOf(label)])
    }
}

@Composable
internal fun SettingsDial(label: String, choices: List<String>, selected: String, animate: Boolean, tag: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        OptionDial(choices, choices.indexOf(selected).coerceAtLeast(0), { onSelect(choices[it]) }, animate,
            description = label, tag = tag, modifier = Modifier.fillMaxWidth(), centerFraction = 0.42f, uniformLabels = true)
    }
}

@Composable
internal fun TextSizeSlider(value: Int, onSave: (Int) -> Unit) {
    val haptics = rememberChromoraHaptics()
    var draft by rememberSaveable { mutableIntStateOf(value) }
    LaunchedEffect(value) { draft = value }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Text size", style = MaterialTheme.typography.titleSmall)
        Text("$draft%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(value = draft.toFloat(), onValueChange = {
        val next = (90 + ((it - 90) / 5).roundToInt() * 5).coerceIn(90, 120)
        if (next != draft) { draft = next; haptics.selection() }
    }, onValueChangeFinished = { if (draft != value) onSave(draft) }, valueRange = 90f..120f, steps = 5,
        modifier = Modifier.semantics { contentDescription = "Text size" })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("90%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("120%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun DockEffectSlider(label: String, value: Int, onPreview: (Int?) -> Unit, onSave: (Int) -> Unit) {
    var draft by rememberSaveable(label) { mutableIntStateOf(value) }
    val latestPreview by rememberUpdatedState(onPreview)
    DisposableEffect(label) { onDispose { latestPreview(null) } }
    LaunchedEffect(value) { draft = value }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text("$draft%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(value = draft.toFloat(), onValueChange = { draft = it.roundToInt().coerceIn(0, 100); onPreview(draft) },
        onValueChangeFinished = { if (draft != value) onSave(draft) else onPreview(null) }, valueRange = 0f..100f,
        modifier = Modifier.semantics { contentDescription = label })
}

@Composable
private fun ChoicePreviewCard(label: String, selected: Boolean, colors: Pair<Color, Color>, description: String, onClick: () -> Unit) {
    Column(Modifier.width(104.dp).clip(RoundedCornerShape(14.dp))
        .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .semantics { contentDescription = "$description: $label" }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(8.dp)).background(
            androidx.compose.ui.graphics.Brush.linearGradient(listOf(colors.first, colors.second))), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth(0.7f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
                Box(Modifier.fillMaxWidth(0.65f).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun AppearanceModeChoices(selected: String, onSelect: (String) -> Unit) {
    val haptics = rememberChromoraHaptics()
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { 112.dp.roundToPx() }
    LaunchedEffect(selected) { scroll.scrollTo((SettingsRepository.appearances.indexOf(selected).coerceAtLeast(0) * step).coerceAtMost(scroll.maxValue)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Mode", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll).selectableGroup().testTag("appearance_mode_dial"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsRepository.appearances.forEach { mode ->
                val colors = when (mode) {
                    "Light" -> Color(0xFFE8E7FB) to Color(0xFF9296D4)
                    "Dark" -> Color(0xFF45445D) to Color(0xFF171722)
                    "AMOLED" -> Color(0xFF181820) to Color.Black
                    else -> Color(0xFFBFC4E5) to Color(0xFF32344D)
                }
                ChoicePreviewCard(mode, mode == selected, colors, "Mode") { haptics.selection(); onSelect(mode) }
            }
        }
    }
}

@Composable
internal fun PaletteChoices(selected: String, customHue: Int, customPoints: List<ThemePoint>, animate: Boolean, onSelect: (String) -> Unit) {
    val haptics = rememberChromoraHaptics()
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { 112.dp.roundToPx() }
    LaunchedEffect(selected) { scroll.scrollTo((SettingsRepository.palettes.indexOf(selected).coerceAtLeast(0) * step).coerceAtMost(scroll.maxValue)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Colors", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll).selectableGroup().testTag("appearance_palette_dial"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsRepository.palettes.forEach { name ->
                val colors = if (name == "Custom" && customPoints.isNotEmpty()) customPoints[0].color() to customPoints[0].color()
                    else paletteSwatches(name, customHue)
                ChoicePreviewCard(name, name == selected, colors, "Colors") { haptics.selection(); onSelect(name) }
            }
        }
    }
}
@Composable
internal fun SettingsPageHeader(section: SettingsSection, onBack: () -> Unit) {
    val displayedSection = if (section == SettingsSection.MOTION) SettingsSection.LAYOUT else section
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (section != SettingsSection.OVERVIEW) {
            IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back to Settings") }
            SettingsCategoryIcon(displayedSection, 36.dp, 19.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(displayedSection.title, style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f).padding(horizontal = if (section == SettingsSection.OVERVIEW) 12.dp else 0.dp))
    }
}

@Composable
private fun SettingsCategoryIcon(section: SettingsSection, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp) {
    val (background, foreground) = settingsIconColors(section, MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(painterResource(section.icon), contentDescription = null, tint = foreground, modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun SettingsCategoryOverview(modifier: Modifier, bottomSpace: androidx.compose.ui.unit.Dp, settings: AppSettings = AppSettings(), onSelect: (SettingsSection) -> Unit) {
    val haptics = rememberChromoraHaptics()
    val descriptions = mapOf(
        SettingsSection.ACCOUNT to "Connect or manage your Wallhaven account",
        SettingsSection.PRIVACY to "App lock, content ratings and thumbnail blur",
        SettingsSection.APPEARANCE to "Themes, colors, fonts and appearance",
        SettingsSection.LAYOUT to "Wallpaper grid, image fit and motion",
        SettingsSection.STORAGE to "Image cache, downloads and preloading",
        SettingsSection.EXPERIMENTAL to "Rotation, composition guides and gesture hints",
        SettingsSection.ABOUT to "App information, licenses and custom icons"
    )
    val summaries = mapOf(
        SettingsSection.APPEARANCE to "${settings.appearance} · ${settings.palette}",
        SettingsSection.LAYOUT to "${settings.columns} columns · ${if (settings.crop) "Fill" else "Fit"}",
        SettingsSection.PRIVACY to if (settings.appLockEnabled) "App lock on" else "App lock off"
    )
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = bottomSpace),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Make Chromora yours", style = MaterialTheme.typography.titleMedium)
        Text("Choose a category to manage.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        // Retain the old enum value for restored screen state, without listing a separate category.
        SettingsSection.entries.filter { it != SettingsSection.OVERVIEW && it != SettingsSection.MOTION }.forEach { item ->
            Card(
                onClick = { haptics.click(); onSelect(item) },
                modifier = Modifier.fillMaxWidth().animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    SettingsCategoryIcon(item, 46.dp, 22.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(descriptions[item].orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        summaries[item]?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

private fun settingsIconColors(section: SettingsSection, dark: Boolean): Pair<Color, Color> {
    val (lightBackground, lightIcon, darkBackground, darkIcon) = when (section) {
        SettingsSection.ACCOUNT -> listOf(Color(0xFFE4E2FF), Color(0xFF443A92), Color(0xFF373159), Color(0xFFD0C7FF))
        SettingsSection.PRIVACY -> listOf(Color(0xFFFFE1E3), Color(0xFF923A4D), Color(0xFF592B38), Color(0xFFFFB5BE))
        SettingsSection.APPEARANCE -> listOf(Color(0xFFF5DFFF), Color(0xFF793887), Color(0xFF4E2A58), Color(0xFFEBB5F3))
        SettingsSection.LAYOUT -> listOf(Color(0xFFD8EBFF), Color(0xFF285C93), Color(0xFF244465), Color(0xFFA7CBFF))
        SettingsSection.STORAGE -> listOf(Color(0xFFD5F0E6), Color(0xFF176B50), Color(0xFF1E4B3D), Color(0xFF96DCC0))
        SettingsSection.EXPERIMENTAL -> listOf(Color(0xFFFFE9C7), Color(0xFF80520C), Color(0xFF523B1D), Color(0xFFFFCC80))
        SettingsSection.ABOUT -> listOf(Color(0xFFFFE3D7), Color(0xFF90472C), Color(0xFF593529), Color(0xFFFFB99C))
        else -> listOf(Color(0xFFE4E2FF), Color(0xFF443A92), Color(0xFF373159), Color(0xFFD0C7FF))
    }
    return if (dark) darkBackground to darkIcon else lightBackground to lightIcon
}

@Composable
private fun ThemeTransferActions(model: SettingsViewModel) {
    val exportTheme = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(model::exportTheme) }
    val importTheme = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(model::importTheme) }
    ThemeActionButtons(onExport = { exportTheme.launch("chromora-theme.json") }, onImport = { importTheme.launch(arrayOf("application/json")) }, onReset = model::resetAppearance)
}

@Composable
internal fun ThemeActionButtons(onExport: () -> Unit, onImport: () -> Unit, onReset: () -> Unit) {
    val haptics = rememberChromoraHaptics()
    val scheme = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilledTonalButton(onClick = { haptics.click(); onExport() }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer), contentPadding = PaddingValues(horizontal = 14.dp)) {
            Icon(painterResource(R.drawable.ic_export_theme), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Export theme")
        }
        FilledTonalButton(onClick = { haptics.click(); onImport() }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer), contentPadding = PaddingValues(horizontal = 14.dp)) {
            Icon(painterResource(R.drawable.ic_import_theme), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Import theme")
        }
        FilledTonalButton(onClick = { haptics.click(); onReset() }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer), contentPadding = PaddingValues(horizontal = 14.dp)) {
            Icon(painterResource(R.drawable.ic_refresh), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Reset")
        }
    }
}

@Composable
private fun UserDataTransferActions(model: SettingsViewModel) {
    val exportData = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(model::exportUserData) }
    val importData = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(model::importUserData) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton(onClick = { exportData.launch("chromora-backup.json") }, icon = R.drawable.ic_export_theme) { Text("Export Likes & filters") }
        ActionButton(onClick = { importData.launch(arrayOf("application/json", "text/json", "text/plain")) }, icon = R.drawable.ic_import_theme) { Text("Restore backup") }
    }
}

@Composable
private fun ChoiceGroup(label: String, choices: List<String>, selected: String, onSelect: (String) -> Unit) {
    val haptics = rememberChromoraHaptics()
    Text(label, style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEach { value -> FilterChip(selected = value == selected, onClick = { haptics.selection(); onSelect(value) }, label = { Text(value) }) }
    }
}

@Composable
private fun PrivacySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, description: String? = null, motionEnabled: Boolean = true) {
    val haptics = rememberChromoraHaptics()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            description?.let { SettingsDescription(it) }
        }
        ChromoraToggle(checked = checked, onCheckedChange = { haptics.selection(); onChange(it) },
            modifier = Modifier.semantics { contentDescription = label }, motionEnabled = motionEnabled && ValueAnimator.areAnimatorsEnabled())
    }
}
