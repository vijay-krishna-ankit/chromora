package com.chromora.app

import android.animation.ValueAnimator


import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.chromora.app.data.Filters
import com.chromora.app.rememberChromoraHaptics
import com.chromora.app.data.SearchMode
import com.chromora.app.data.Purity
import com.chromora.app.privacy.ratingColors
import com.chromora.app.data.nearestPaletteColor
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.PI
import com.chromora.app.explore.ExploreViewModel
import com.chromora.app.settings.SettingsViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// Preserve unsubmitted edits when the activity is recreated, including on fold/unfold.
internal val filtersSaver = listSaver<Filters, Any>(
    save = { listOf(it.general, it.anime, it.people, it.sfw, it.sketchy, it.nsfw,
        it.sorting, it.order, it.topRange, it.minimum, it.resolutions, it.ratios, it.color) },
    restore = { Filters(it[0] as Boolean, it[1] as Boolean, it[2] as Boolean,
        it[3] as Boolean, it[4] as Boolean, it[5] as Boolean, it[6] as String,
        it[7] as String, it[8] as String, it[9] as String, it[10] as String,
        it[11] as String, it[12] as String) }
)

@Composable
internal fun SearchPanel(model: ExploreViewModel, allowNsfw: Boolean, settingsModel: SettingsViewModel, onClose: () -> Unit, onResults: () -> Unit, initialFilterSection: String = "", filterRequest: Int = 0, focusRequester: FocusRequester? = null, preset: PresetSelection = rememberPresetSelection()) {
    val haptics = rememberChromoraHaptics()
    val state by model.state.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    val historyError by model.historyError.collectAsStateWithLifecycle()
    val settings by settingsModel.settings.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var presetAction by rememberSaveable { mutableStateOf<PresetAction?>(null) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val mode = SearchMode.TEXT
    val hint = "Search wallpapers"
    var draft by remember(mode) { mutableStateOf(model.draft(mode)) }
    var filters by rememberSaveable(stateSaver = filtersSaver) { mutableStateOf(if (allowNsfw) state.filters else state.filters.withoutNsfw()) }
    LaunchedEffect(allowNsfw) { if (!allowNsfw) filters = filters.withoutNsfw() }
    var error by remember { mutableStateOf<String?>(null) }
    val notices = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(error) {
        if (error != null) notices.currentSnackbarData?.dismiss()
    }
    fun showNotice(message: String) {
        notices.currentSnackbarData?.dismiss()
        scope.launch {
            notices.showSnackbar(message, withDismissAction = true, duration = SnackbarDuration.Long)
        }
    }
    var savingDefaults by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    var menuOpen by remember { mutableStateOf(false) }
    var queryFocused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun saveHomeDefaults() {
        val selected = if (allowNsfw) filters else filters.withoutNsfw()
        val validation = selected.validate()
        error = validation
        if (validation == null) {
            savingDefaults = true
            settingsModel.saveSearchDefaults(selected) { success ->
                savingDefaults = false
                if (!success) error = "Could not save defaults. Please try again."
                else showNotice(if (filters == selected) "Saved as Home defaults."
                    else "Previous selection saved as Home defaults.")
            }
        }
    }
    fun submit() {
        haptics.click()
        error = if (draft.isBlank()) model.applyFilters(filters, clearQuery = true) else model.search(mode, draft, filters)
        if (error == null) onResults()
    }
    fun resetAll() {
        haptics.selection()
        SearchMode.entries.forEach { model.saveDraft(it, "") }
        draft = ""
        preset.clear()
        filters = Filters()
        error = null
        notices.currentSnackbarData?.dismiss()
    }
    val animateEntry = settings.motion == "Standard" && ValueAnimator.areAnimatorsEnabled()
    val orbOnLeft = settings.dockOrbLeading == (LocalLayoutDirection.current == LayoutDirection.Ltr)
    val entry = remember { Animatable(if (animateEntry) 0f else 1f) }
    LaunchedEffect(animateEntry) { if (animateEntry) entry.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) else entry.snapTo(1f) }
    Column(Modifier.fillMaxSize().graphicsLayer {
        val progress = if (animateEntry) entry.value else 1f
        alpha = progress
        transformOrigin = TransformOrigin(if (orbOnLeft) 0.1f else 0.9f, 1f)
        scaleX = 0.96f + 0.04f * progress
        scaleY = 0.96f + 0.04f * progress
        translationY = size.height * 0.035f * (1f - progress)
    }.navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_arrow_back), "Close search") }
            Text("Search & filters", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            Box {
                IconButton(onClick = { focus.clearFocus(); menuOpen = true }, modifier = Modifier.semantics { contentDescription = "Search options" }) { Text("⋮", style = MaterialTheme.typography.headlineSmall) }
                DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Presets") }, onClick = { menuOpen = false; presetAction = PresetAction.Browse })
                    DropdownMenuItem(text = { Column { Text("Save as Home default"); Text("Filters only", style = MaterialTheme.typography.bodySmall) } }, enabled = !savingDefaults, onClick = { menuOpen = false; saveHomeDefaults() })
                    DropdownMenuItem(text = { Text("Reset search and filters") }, onClick = { menuOpen = false; resetAll() })
                }
            }
        }
        if (error == null) SnackbarHost(notices, modifier = Modifier.padding(horizontal = 16.dp)) { data ->
            Snackbar(
                shape = MaterialTheme.shapes.medium,
                dismissAction = {
                    IconButton(onClick = { data.dismiss() }) {
                        Icon(painterResource(R.drawable.ic_close), "Dismiss message")
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp))
                    Text(data.visuals.message, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        error?.let { message ->
            Snackbar(
                modifier = Modifier.padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                dismissActionContentColor = MaterialTheme.colorScheme.onErrorContainer,
                dismissAction = {
                    IconButton(onClick = { error = null }) {
                        Icon(painterResource(R.drawable.ic_close), "Dismiss error")
                    }
                }
            ) { Text(message, style = MaterialTheme.typography.bodyLarge) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = draft, onValueChange = { draft = it; model.saveDraft(mode, it); error = null },
                    placeholder = { Text(hint) }, singleLine = true, shape = CircleShape,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { queryFocused = it.isFocused }
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
                    trailingIcon = if (draft.isNotEmpty()) ({ IconButton(onClick = { haptics.click(); draft = ""; model.saveDraft(mode, ""); error = null }) { Icon(painterResource(R.drawable.ic_close), contentDescription = "Clear search text") } }) else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }))
            if (queryFocused && history.any { it.mode == mode.name }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent searches", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { haptics.click(); confirmClear = true }) { Text("Clear all") }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    history.forEach { entry ->
                        if (entry.mode == SearchMode.TEXT.name) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(entry.input, maxLines = 1, style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Use recent search ${entry.input}") { haptics.selection(); draft = entry.input; model.saveDraft(SearchMode.TEXT, draft); error = null }.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp))
                                    IconButton(onClick = { haptics.click(); model.deleteHistory(entry.id) }, modifier = Modifier.size(40.dp)) {
                                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Remove ${entry.input} from recent searches", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            historyError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            FilterSections(filters, {
                if (it != filters) preset.clear()
                filters = it
                error = null
            }, allowNsfw, settings.motion != "Off", initialFilterSection, filterRequest)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterHeading("Presets")
                AppliedPreset(preset, settings.filterPresets, filters, allowNsfw) {
                    filters = it
                    error = null
                    showNotice("Previous filters restored.")
                }
                PresetButtons(settings.filterPresets.isNotEmpty()) { presetAction = it }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (draft.isBlank()) "Show wallpapers" else "Search wallpapers") }
        }
        if (!keyboardVisible) Spacer(Modifier.height(SearchDockClearance))
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear search history?") },
        text = { Text("Your recent searches will be removed from this device.") },
        confirmButton = { TextButton(onClick = { haptics.click(); model.clearHistory(); confirmClear = false }) { Text("Clear history") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
    presetAction?.let { action ->
        FilterPresetDialog(settingsModel, filters, allowNsfw, action,
            onSelect = { selected, name ->
                if (name != null) preset.select(name, filters)
                filters = selected
                error = null
                showNotice(if (name == null) "Preset saved." else "Applied preset “$name”.")
                presetAction = null
            },
            onDismiss = { presetAction = null })
    }
}

@Composable
fun FilterDialog(initial: Filters, onDismiss: () -> Unit, allowNsfw: Boolean, settingsModel: SettingsViewModel,
    onApply: (Filters) -> String?, title: String = "Filters", actionLabel: String = "Apply filters", description: String = "Choose what appears in your wallpaper feed.") {
    val haptics = rememberChromoraHaptics()
    val settings by settingsModel.settings.collectAsStateWithLifecycle()
    var filters by rememberSaveable(stateSaver = filtersSaver) { mutableStateOf(if (allowNsfw) initial else initial.withoutNsfw()) }
    val preset = rememberPresetSelection()
    LaunchedEffect(allowNsfw) { if (!allowNsfw) filters = filters.withoutNsfw() }
    var error by remember { mutableStateOf<String?>(null) }
    var presetAction by rememberSaveable { mutableStateOf<PresetAction?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineSmall)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { haptics.click(); presetAction = PresetAction.Browse }) { Text("Presets") }
                    TextButton(onClick = { haptics.click(); onDismiss() }) { Text("Close") }
                }
                HorizontalDivider()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterSections(filters, {
                        if (it != filters) preset.clear()
                        filters = it
                        error = null
                    }, allowNsfw, settings.motion != "Off")
                    FilterHeading("Presets")
                    AppliedPreset(preset, settings.filterPresets, filters, allowNsfw) {
                        filters = it
                        error = null
                    }
                    PresetButtons(settings.filterPresets.isNotEmpty()) { presetAction = it }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 4.dp)) }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { haptics.selection(); preset.clear(); filters = Filters(); error = null }) { Text("Reset") }
                    Button(onClick = { haptics.click(); error = onApply(filters); if (error == null) onDismiss() }, modifier = Modifier.weight(1f)) { Text(actionLabel) }
                }
            }
        }
    }
    presetAction?.let { action ->
        FilterPresetDialog(settingsModel, filters, allowNsfw, action,
            onSelect = { selected, name ->
                if (name != null) preset.select(name, filters)
                filters = selected
                error = null
                presetAction = null
            },
            onDismiss = { presetAction = null })
    }
}

private enum class PresetAction { Save, Browse }

internal class PresetSelection(nameState: MutableState<String?>, previousState: MutableState<Filters>) {
    var name by nameState
        private set
    var previous by previousState
        private set

    fun select(newName: String, current: Filters) {
        if (name == null) previous = current
        name = newName
    }

    fun clear() {
        name = null
        previous = Filters()
    }
}

@Composable
internal fun rememberPresetSelection(): PresetSelection {
    val name = rememberSaveable { mutableStateOf<String?>(null) }
    val previous = rememberSaveable(stateSaver = filtersSaver) { mutableStateOf(Filters()) }
    return remember { PresetSelection(name, previous) }
}

@Composable
private fun AppliedPreset(
    selection: PresetSelection,
    presets: List<com.chromora.app.settings.FilterPreset>,
    filters: Filters,
    allowNsfw: Boolean,
    onRestore: (Filters) -> Unit
) {
    val name = selection.name ?: return
    val saved = presets.find { it.name == name }?.filters
    val effective = if (allowNsfw) saved else saved?.withoutNsfw()
    if (effective != filters) {
        LaunchedEffect(name, effective, filters) { selection.clear() }
        return
    }
    val haptics = rememberChromoraHaptics()
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = scheme.primary, contentColor = scheme.onPrimary) {
                Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(5.dp).size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Applied preset", style = MaterialTheme.typography.labelMedium)
                Text(name, style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = {
                haptics.selection()
                onRestore(if (allowNsfw) selection.previous else selection.previous.withoutNsfw())
                selection.clear()
            }) {
                Icon(painterResource(R.drawable.ic_close), "Remove applied preset and restore previous filters")
            }
        }
    }
}

@Composable
private fun PresetButtons(hasPresets: Boolean, onOpen: (PresetAction) -> Unit) {
    val focus = LocalFocusManager.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth / LocalDensity.current.fontScale >= 320.dp) 2 else 1
        FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = columns,
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val button = Modifier.weight(1f).heightIn(min = 48.dp)
            val padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            FilledTonalButton(
                onClick = { focus.clearFocus(); onOpen(PresetAction.Save) },
                modifier = button,
                shape = MaterialTheme.shapes.medium,
                contentPadding = padding,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Icon(painterResource(R.drawable.ic_add_collection), null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save as preset")
            }
            if (hasPresets) {
                FilledTonalButton(
                    onClick = { focus.clearFocus(); onOpen(PresetAction.Browse) },
                    modifier = button,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = padding
                ) {
                    Icon(painterResource(R.drawable.ic_filters), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apply preset")
                }
            }
        }
    }
}

@Composable
private fun FilterPresetDialog(
    settingsModel: SettingsViewModel,
    filters: Filters,
    allowNsfw: Boolean,
    action: PresetAction,
    onSelect: (Filters, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val settings by settingsModel.settings.collectAsStateWithLifecycle()
    val presets = settings.filterPresets
    var saving by rememberSaveable { mutableStateOf(action == PresetAction.Save) }
    var deletePreset by rememberSaveable { mutableStateOf<String?>(null) }
    if (saving) {
        var name by rememberSaveable { mutableStateOf("") }
        var pending by remember { mutableStateOf(false) }
        var failure by remember { mutableStateOf(false) }
        val clean = name.trim()
        val replacing = presets.any { it.name.equals(clean, ignoreCase = true) }
        val selected = if (allowNsfw) filters else filters.withoutNsfw()
        val problem = selected.validate() ?: if (presets.size >= 20 && !replacing)
            "You have 20 presets. Replace an existing preset or delete one first." else null
        AlertDialog(
            onDismissRequest = { if (!pending) onDismiss() },
            title = { Text("Save as preset") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Saves the current filters on this device. Search text is excluded.")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(50); failure = false },
                        enabled = !pending,
                        label = { Text("Preset name") },
                        singleLine = true
                    )
                    if (replacing) Text("A preset named “$clean” already exists. Replace its filters?")
                    if (problem != null) Text(problem, color = MaterialTheme.colorScheme.error)
                    if (failure) Text("Could not save this preset. Try again.", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(enabled = clean.isNotEmpty() && problem == null && !pending, onClick = {
                    pending = true
                    settingsModel.saveFilterPreset(clean, selected) { success ->
                        pending = false
                        if (success) onSelect(selected, null) else failure = true
                    }
                }) { Text(if (replacing) "Replace preset" else "Save preset") }
            },
            dismissButton = { TextButton(enabled = !pending, onClick = onDismiss) { Text("Cancel") } }
        )
        return
    }

    val message by settingsModel.message.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter presets") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (presets.isEmpty()) Text("Save your current filters to reuse them here.")
                else Text("Apply a preset to update the filters and keep your search text.")
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                presets.forEach { preset ->
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val selected = if (allowNsfw) preset.filters else preset.filters.withoutNsfw()
                            onSelect(selected, preset.name)
                        }) { Text("Apply") }
                        TextButton(onClick = { deletePreset = preset.name }) { Text("Delete") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { saving = true }) { Text("Save as preset") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
    deletePreset?.let { name ->
        AlertDialog(
            onDismissRequest = { deletePreset = null },
            title = { Text("Delete preset?") },
            text = { Text("Remove “$name” from this device?") },
            confirmButton = {
                TextButton(onClick = { settingsModel.deleteFilterPreset(name); deletePreset = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletePreset = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSections(filters: Filters, onChange: (Filters) -> Unit, allowNsfw: Boolean, animate: Boolean, initialSection: String = "", filterRequest: Int = 0) {
    val haptics = rememberChromoraHaptics()
    val focus = LocalFocusManager.current
    val ratingLocation = remember { BringIntoViewRequester() }
    val sortLocation = remember { BringIntoViewRequester() }
    LaunchedEffect(initialSection, filterRequest) {
        when (initialSection) {
            "Ratings" -> ratingLocation.bringIntoView()
            "Sort" -> sortLocation.bringIntoView()
        }
    }
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedSizes = filters.resolutions.split(',').filter(String::isNotBlank)
    val size = when {
        filters.minimum.isNotBlank() -> "≥ " + filters.minimum.replace('x', '×')
        selectedSizes.size == 1 -> selectedSizes.single().replace('x', '×')
        selectedSizes.size > 1 -> "${selectedSizes.size} sizes"
        else -> "Any size"
    }
    val ratios = filters.ratios.replace('x', ':').split(',').filter(String::isNotBlank)
    val ratio = if (ratios.size > 1) "${ratios.size} ratios" else ratios.firstOrNull() ?: "Any ratio"
    val shade = paletteFamilies.firstNotNullOfOrNull { family -> family.shades.find { it.value == filters.color } }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterHeading("Categories")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("General" to filters.general, "Anime" to filters.anime, "People" to filters.people).forEach { (label, selected) ->
                    FilterChip(selected = selected, onClick = {
                        focus.clearFocus()
                        haptics.selection()
                        onChange(when (label) {
                            "General" -> filters.copy(general = !selected)
                            "Anime" -> filters.copy(anime = !selected)
                            else -> filters.copy(people = !selected)
                        })
                    }, label = { Text(label) }, leadingIcon = if (selected) ({
                        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp))
                    }) else null)
                }
            }
        }
        Column(Modifier.bringIntoViewRequester(ratingLocation), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterHeading("Content rating")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RatingFilterChip(Purity.SFW, filters.sfw, true) { focus.clearFocus(); onChange(filters.copy(sfw = !filters.sfw)) }
                RatingFilterChip(Purity.SKETCHY, filters.sketchy, true) { focus.clearFocus(); onChange(filters.copy(sketchy = !filters.sketchy)) }
                RatingFilterChip(Purity.NSFW, filters.nsfw, allowNsfw) { focus.clearFocus(); onChange(filters.copy(nsfw = !filters.nsfw)) }
            }
            if (!allowNsfw) Text("NSFW requires a verified API key.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.bringIntoViewRequester(sortLocation), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterHeading("Sort by")
            SortFilterControls(filters, onChange, animate)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterHeading("Image filters")
            BoxWithConstraints {
                val availableWidth = maxWidth / LocalDensity.current.fontScale
                val columns = if (availableWidth >= 320.dp) 3 else 1
                val tilePadding = if (columns == 3 && availableWidth < 344.dp) 8.dp else 12.dp
                FlowRow(maxItemsInEachRow = columns, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val tiles = listOf(
                        ImageFilterTile("Resolution", size, R.drawable.ic_wallpaper, filters.minimum.isNotBlank() || selectedSizes.isNotEmpty()),
                        ImageFilterTile("Aspect ratio", ratio, R.drawable.ic_layout, ratios.isNotEmpty()),
                        ImageFilterTile("Color", shade?.name ?: "Any color", R.drawable.ic_palette, shade != null)
                    )
                    tiles.forEach { tile ->
                        ImageFilterButton(tile, Modifier.weight(1f).fillMaxRowHeight(), tilePadding,
                            onClear = {
                                focus.clearFocus()
                                haptics.selection()
                                onChange(when (tile.title) {
                                    "Resolution" -> filters.copy(minimum = "", resolutions = "")
                                    "Aspect ratio" -> filters.copy(ratios = "")
                                    else -> filters.copy(color = "")
                                })
                            },
                            onClick = {
                                focus.clearFocus()
                                haptics.click()
                                editor = tile.title
                            })
                    }
                }
            }
        }
    }
    editor?.let { title ->
        ModalBottomSheet(onDismissRequest = { editor = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { editor = null }) { Text("Done") }
            }
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (title) {
                    "Resolution" -> ResolutionFilters(filters, onChange)
                    "Aspect ratio" -> AspectRatioFilters(filters, onChange)
                    "Color" -> ColorPalette(filters.color, animate) { onChange(filters.copy(color = it)) }
                }
            }
        }
    }
}

@Composable
private fun FilterHeading(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

private data class ImageFilterTile(val title: String, val summary: String, val icon: Int, val active: Boolean)

@Composable
private fun ImageFilterButton(tile: ImageFilterTile, modifier: Modifier, horizontalPadding: androidx.compose.ui.unit.Dp, onClear: () -> Unit, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { stateDescription = if (tile.active) "Filter applied" else "No filter" },
        color = if (tile.active) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (tile.active) scheme.onPrimaryContainer else scheme.onSurface,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(painterResource(tile.icon), null, Modifier.size(20.dp),
                    tint = if (tile.active) scheme.onPrimaryContainer else scheme.primary)
            }
            Text(tile.title, style = MaterialTheme.typography.labelLarge)
            Text(tile.summary, style = MaterialTheme.typography.bodySmall,
                color = if (tile.active) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
            if (tile.active) {
                TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.onPrimaryContainer)) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", modifier = Modifier.semantics { contentDescription = "Clear ${tile.title}" })
                }
            }
        }
    }
}

@Composable
internal fun SortFilterControls(filters: Filters, onChange: (Filters) -> Unit, animate: Boolean) {
    val haptics = rememberChromoraHaptics()
    val sortOptions = listOf("date_added" to "Date added", "relevance" to "Relevance", "random" to "Random", "views" to "Views", "favorites" to "Favorites", "toplist" to "Toplist")
    val currentIndex = sortOptions.indexOfFirst { it.first == filters.sorting }.coerceAtLeast(0)
    val descending = filters.order == "desc"
    val orderLabel = when (filters.sorting) {
        "date_added" -> if (descending) "Newest first" else "Oldest first"
        "views", "favorites" -> if (descending) "Most first" else "Fewest first"
        else -> if (descending) "Descending" else "Ascending"
    }
    BoxWithConstraints {
        val columns = if (maxWidth / LocalDensity.current.fontScale >= 320.dp) 2 else 1
        FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = columns,
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionDial(options = sortOptions.map { it.second }, selectedIndex = currentIndex,
                onSelect = { onChange(filters.copy(sorting = sortOptions[it].first)) },
                animate = animate, description = "Sort by", tag = "sort_dial", modifier = Modifier.weight(1f),
                tonalButton = true)
            if (filters.sorting != "random") {
                FilledTonalButton(
                    onClick = {
                        haptics.selection()
                        onChange(filters.copy(order = if (descending) "asc" else "desc"))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(painterResource(if (descending) R.drawable.ic_sort_descending else R.drawable.ic_sort_ascending),
                        contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(orderLabel)
                }
            }
        }
    }
    if (filters.sorting == "toplist") {
        Text("Toplist period", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("1d", "3d", "1w", "1M", "3M", "6M", "1y").forEach { value ->
                FilterChip(selected = filters.topRange == value, onClick = { haptics.selection(); onChange(filters.copy(topRange = value)) }, label = { Text(value) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OptionDial(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, animate: Boolean,
    description: String, tag: String, modifier: Modifier = Modifier, familyColors: List<Color>? = null,
    centerFraction: Float = 1f / 3f, uniformLabels: Boolean = false, tonalButton: Boolean = false, forceSheet: Boolean = false) {
    val haptics = rememberChromoraHaptics()
    var expanded by rememberSaveable(tag) { mutableStateOf(false) }
    val current = selectedIndex.coerceIn(0, options.lastIndex)
    if (options.size <= 3 && !forceSheet) {
        Row(modifier.testTag(tag).selectableGroup().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { index, label ->
                val selected = index == current
                Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton) { haptics.selection(); onSelect(index) }
                    .semantics { contentDescription = "$description: $label" }.padding(horizontal = 4.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center) {
                    Text(label, maxLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    } else {
        val trigger = modifier.testTag(tag).semantics { contentDescription = "$description: ${options[current]}" }
        val openSheet = { haptics.click(); expanded = true }
        if (tonalButton) {
            FilledTonalButton(
                onClick = openSheet,
                modifier = trigger.heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(options[current], Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp).rotate(90f))
            }
        } else {
            OutlinedCard(onClick = openSheet, modifier = trigger) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(options[current], Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp).rotate(90f))
                }
            }
        }
        if (expanded) ModalBottomSheet(onDismissRequest = { expanded = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Text(description, Modifier.padding(horizontal = 24.dp, vertical = 12.dp), style = MaterialTheme.typography.titleLarge)
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()).selectableGroup().padding(horizontal = 16.dp)) {
                options.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(index == current, role = Role.RadioButton) {
                        haptics.selection(); onSelect(index); expanded = false
                    }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = index == current, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            TextButton(onClick = { expanded = false }, modifier = Modifier.align(Alignment.End).padding(end = 16.dp, bottom = 16.dp)) { Text("Cancel") }
        }
    }
}
@Composable
internal fun RatingFilterChip(purity: Purity, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val haptics = rememberChromoraHaptics()
    val rating = ratingColors(purity)
    FilterChip(selected = selected, enabled = enabled, onClick = { haptics.selection(); onClick() },
        label = { Text(when (purity) { Purity.SKETCHY -> "Sketchy"; Purity.UNKNOWN -> "Unknown"; else -> purity.name }) },
        leadingIcon = if (selected) ({
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp), tint = rating.foreground)
        }) else null,
        colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = rating.background, selectedLabelColor = rating.foreground))
}


private data class PaletteShade(val value: String, val name: String)
private data class PaletteFamily(val name: String, val shades: List<PaletteShade>)
private val paletteFamilies = listOf(
    PaletteFamily("Reds", listOf(PaletteShade("660000", "Deep red"), PaletteShade("990000", "Dark red"), PaletteShade("cc0000", "Red"), PaletteShade("cc3333", "Soft red"), PaletteShade("ea4c88", "Pink"))),
    PaletteFamily("Violets", listOf(PaletteShade("993399", "Purple"), PaletteShade("663399", "Deep violet"), PaletteShade("333399", "Indigo"))),
    PaletteFamily("Blues", listOf(PaletteShade("0066cc", "Blue"), PaletteShade("0099cc", "Ocean blue"), PaletteShade("66cccc", "Aqua"))),
    PaletteFamily("Greens", listOf(PaletteShade("77cc33", "Bright green"), PaletteShade("669900", "Leaf green"), PaletteShade("336600", "Forest green"), PaletteShade("666600", "Olive"), PaletteShade("999900", "Golden olive"))),
    PaletteFamily("Warm", listOf(PaletteShade("cccc33", "Lime yellow"), PaletteShade("ffff00", "Yellow"), PaletteShade("ffcc33", "Golden yellow"), PaletteShade("ff9900", "Amber"), PaletteShade("ff6600", "Orange"), PaletteShade("cc6633", "Burnt orange"), PaletteShade("996633", "Brown"), PaletteShade("663300", "Dark brown"))),
    PaletteFamily("Neutrals", listOf(PaletteShade("000000", "Black"), PaletteShade("424153", "Slate"), PaletteShade("999999", "Gray"), PaletteShade("cccccc", "Light gray"), PaletteShade("ffffff", "White")))
)

@Composable
internal fun ColorPalette(selectedColor: String, animate: Boolean, onSelect: (String) -> Unit) {
    val haptics = rememberChromoraHaptics()
    val selectedShade = paletteFamilies.flatMap { it.shades }.firstOrNull { it.value == selectedColor }
    var familyName by remember { mutableStateOf(paletteFamilies.firstOrNull { family -> family.shades.any { it.value == selectedColor } }?.name ?: paletteFamilies.first().name) }
    LaunchedEffect(selectedColor) {
        paletteFamilies.firstOrNull { family -> family.shades.any { it.value == selectedColor } }?.let { familyName = it.name }
    }
    val family = paletteFamilies.first { it.name == familyName }
    var wheelMode by rememberSaveable { mutableStateOf(false) }
    Text("Color", style = MaterialTheme.typography.titleSmall)
    Text("Choose a supported Wallhaven color", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(8.dp))
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(selectedShade?.let { Color(android.graphics.Color.parseColor("#${it.value}")) } ?: MaterialTheme.colorScheme.outlineVariant).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape), contentAlignment = Alignment.Center) {
                if (selectedShade == null) Text("◌", style = MaterialTheme.typography.titleLarge)
            }
            Column(Modifier.weight(1f)) {
                Text(selectedShade?.name ?: "Any color", style = MaterialTheme.typography.titleSmall)
                Text(if (selectedShade == null) "No color filter" else "Selected shade", style = MaterialTheme.typography.bodySmall)
            }
        if (selectedShade != null) TextButton(onClick = { haptics.selection(); onSelect("") }) { Text("Clear") }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !wheelMode, onClick = { haptics.selection(); wheelMode = false }, label = { Text("Color list") })
        FilterChip(selected = wheelMode, onClick = { haptics.selection(); wheelMode = true }, label = { Text("Custom wheel") })
    }
    if (wheelMode) {
        ColorWheel(selectedColor = selectedColor, onSelect = onSelect)
    } else {
    OptionDial(options = paletteFamilies.map { it.name }, selectedIndex = paletteFamilies.indexOfFirst { it.name == familyName },
        onSelect = { familyName = paletteFamilies[it].name }, animate = animate, description = "Color family", tag = "color_dial", modifier = Modifier.fillMaxWidth(),
        familyColors = paletteFamilies.map { Color(android.graphics.Color.parseColor("#${it.shades[it.shades.size / 2].value}")) })
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        family.shades.forEach { shade ->
            val swatch = Color(android.graphics.Color.parseColor("#${shade.value}"))
            val selected = selectedColor == shade.value
            Box(Modifier.size(48.dp).selectable(selected = selected, role = Role.RadioButton, onClick = { haptics.selection(); onSelect(shade.value) })
                .semantics { contentDescription = shade.name }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(swatch).border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape), contentAlignment = Alignment.Center) {
                    if (selected) Text("✓", color = if (swatch.luminance() > 0.45f) Color.Black else Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
    }
}

@Composable
private fun ColorWheel(selectedColor: String, onSelect: (String) -> Unit) {
    val initialHsv = remember {
        FloatArray(3).also { hsv ->
            if (selectedColor.isNotBlank()) android.graphics.Color.colorToHSV(android.graphics.Color.parseColor("#$selectedColor"), hsv)
            else { hsv[0] = 0f; hsv[1] = 1f; hsv[2] = 1f }
        }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }
    var hasPoint by remember { mutableStateOf(selectedColor.isNotBlank()) }
    LaunchedEffect(selectedColor) {
        if (selectedColor.isBlank()) {
            hasPoint = false
        } else {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(android.graphics.Color.parseColor("#$selectedColor"), hsv)
            hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]; hasPoint = true
        }
    }
    fun select(h: Float, s: Float, v: Float) {
        val rgb = Color.hsv(h, s, v).toArgb()
        onSelect(nearestPaletteColor((rgb shr 16) and 255, (rgb shr 8) and 255, rgb and 255))
    }
    fun pick(point: Offset, width: Float, height: Float) {
        val radius = minOf(width, height) / 2f
        if (radius <= 0f) return
        val dx = point.x - width / 2f
        val dy = point.y - height / 2f
        hue = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI + 360.0) % 360.0).toFloat()
        saturation = (sqrt(dx * dx + dy * dy) / radius).coerceIn(0f, 1f)
        hasPoint = true
        select(hue, saturation, brightness)
    }
    Text("Tap or drag on the wheel; the closest supported shade is selected.", style = MaterialTheme.typography.bodySmall)
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.sizeIn(maxWidth = 260.dp, maxHeight = 260.dp).fillMaxWidth().aspectRatio(1f)
            .semantics { role = Role.Image; contentDescription = "Color wheel, selected shade ${selectedColor.ifBlank { "Any" }}. Use the color list for individual accessible shades." }
            .pointerInput(Unit) { detectTapGestures { pick(it, size.width.toFloat(), size.height.toFloat()) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> pick(change.position, size.width.toFloat(), size.height.toFloat()); change.consume() } }) {
            val radius = size.minDimension / 2f
            drawCircle(brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)), radius = radius)
            drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center = center, radius = radius), radius = radius)
            if (brightness < 1f) drawCircle(color = Color.Black.copy(alpha = 1f - brightness), radius = radius)
            if (hasPoint) {
                val angle = hue * PI.toFloat() / 180f
                val marker = center + Offset(cos(angle) * radius * saturation, sin(angle) * radius * saturation)
                drawCircle(Color.Black, radius = 9.dp.toPx(), center = marker)
                drawCircle(Color.White, radius = 6.dp.toPx(), center = marker)
            }
        }
    }
    Text("Brightness", style = MaterialTheme.typography.bodyMedium)
    Slider(value = brightness, onValueChange = { value -> brightness = value; if (hasPoint) select(hue, saturation, value) },
        modifier = Modifier.semantics { contentDescription = "Color wheel brightness" })
}



