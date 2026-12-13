package com.chromora.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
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
fun SearchPanel(model: ExploreViewModel, allowNsfw: Boolean, settingsModel: SettingsViewModel, onClose: () -> Unit, onResults: () -> Unit) {
    val haptics = rememberChromoraHaptics()
    val state by model.state.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    val historyError by model.historyError.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var showPresets by remember { mutableStateOf(false) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val mode = SearchMode.TEXT
    val hint = "Search wallpapers"
    var draft by remember(mode) { mutableStateOf(model.draft(mode)) }
    var filters by rememberSaveable(stateSaver = filtersSaver) { mutableStateOf(if (allowNsfw) state.filters else state.filters.withoutNsfw()) }
    LaunchedEffect(allowNsfw) { if (!allowNsfw) filters = filters.withoutNsfw() }
    var error by remember { mutableStateOf<String?>(null) }
    var defaultMessage by remember { mutableStateOf<String?>(null) }
    var savingDefaults by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    fun submit() {
        haptics.click()
        error = if (draft.isBlank()) model.applyFilters(filters) else model.search(mode, draft, filters)
        if (error == null) onResults()
    }
    fun resetAll() {
        haptics.selection()
        SearchMode.entries.forEach { model.saveDraft(it, "") }
        draft = ""
        filters = Filters()
        error = null
        defaultMessage = null
    }
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp, end = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Search & filters", style = MaterialTheme.typography.headlineSmall)
                Text("Find wallpapers, then refine the results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { haptics.click(); showPresets = true }) { Text("Presets") }
            TextButton(onClick = { haptics.click(); onClose() }) { Text("Close") }
        }
        HorizontalDivider()
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Search", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = draft, onValueChange = { draft = it; model.saveDraft(mode, it); error = null },
                            placeholder = { Text(hint) }, singleLine = true, shape = CircleShape, modifier = Modifier.fillMaxWidth(), isError = error != null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }))
                    if (history.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent searches", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { haptics.click(); confirmClear = true }) { Text("Clear") }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            history.forEach { entry ->
                                if (entry.mode == SearchMode.TEXT.name) {
                                    AssistChip(onClick = { haptics.selection(); draft = entry.input; model.saveDraft(SearchMode.TEXT, draft); error = model.search(SearchMode.TEXT, draft, filters); if (error == null) onResults() },
                                        label = { Text(entry.input, maxLines = 1) })
                                }
                            }
                        }
                    }
                    historyError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text("Refine results", style = MaterialTheme.typography.titleLarge)
                Text("Filters are combined with your search.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilterSections(filters, { filters = it; error = null; defaultMessage = null }, allowNsfw)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = { resetAll() }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(painterResource(R.drawable.ic_refresh), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset")
              }
              OutlinedButton(enabled = !savingDefaults, onClick = {
                haptics.click()
                val selected = if (allowNsfw) filters else filters.withoutNsfw()
                val validation = selected.validate()
                if (validation != null) defaultMessage = validation
                else {
                    savingDefaults = true
                    defaultMessage = null
                    settingsModel.saveSearchDefaults(selected) { success ->
                        savingDefaults = false
                        defaultMessage = if (!success) "Could not save defaults. Please try again."
                            else if (filters == selected) "Saved as Home defaults."
                            else "Previous selection saved as Home defaults."
                    }
                }
              }, modifier = Modifier.weight(1.4f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (savingDefaults) "Saving…" else "Set as Default")
              }
            }
            defaultMessage?.let { Text(it, color = if (it == "Saved as Home defaults." || it == "Previous selection saved as Home defaults.") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Text("Used when Home loads its saved defaults. Your search text is not included.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (draft.isBlank()) "Show wallpapers" else "Search wallpapers")
            }
            if (!keyboardVisible) Spacer(Modifier.height(80.dp))
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear search history?") },
        text = { Text("Your recent searches will be removed from this device.") },
        confirmButton = { TextButton(onClick = { haptics.click(); model.clearHistory(); confirmClear = false }) { Text("Clear history") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
    if (showPresets) FilterPresetDialog(settingsModel, filters, allowNsfw,
        onSelect = { filters = it; defaultMessage = null; showPresets = false }, onDismiss = { showPresets = false })
}

@Composable
fun FilterDialog(initial: Filters, onDismiss: () -> Unit, allowNsfw: Boolean, settingsModel: SettingsViewModel,
    onApply: (Filters) -> String?, title: String = "Filters", actionLabel: String = "Apply filters", description: String = "Choose what appears in your wallpaper feed.") {
    val haptics = rememberChromoraHaptics()
    var filters by rememberSaveable(stateSaver = filtersSaver) { mutableStateOf(if (allowNsfw) initial else initial.withoutNsfw()) }
    LaunchedEffect(allowNsfw) { if (!allowNsfw) filters = filters.withoutNsfw() }
    var error by remember { mutableStateOf<String?>(null) }
    var showPresets by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineSmall)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { haptics.click(); showPresets = true }) { Text("Presets") }
                    TextButton(onClick = { haptics.click(); onDismiss() }) { Text("Close") }
                }
                HorizontalDivider()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterSections(filters, { filters = it; error = null }, allowNsfw)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 4.dp)) }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { haptics.selection(); filters = Filters(); error = null }) { Text("Reset") }
                    Button(onClick = { haptics.click(); error = onApply(filters); if (error == null) onDismiss() }, modifier = Modifier.weight(1f)) { Text(actionLabel) }
                }
            }
        }
    }
    if (showPresets) FilterPresetDialog(settingsModel, filters, allowNsfw,
        onSelect = { filters = it; error = null; showPresets = false }, onDismiss = { showPresets = false })
}

@Composable
private fun FilterPresetDialog(settingsModel: SettingsViewModel, filters: Filters, allowNsfw: Boolean,
    onSelect: (Filters) -> Unit, onDismiss: () -> Unit) {
    val settings by settingsModel.settings.collectAsStateWithLifecycle()
    val message by settingsModel.message.collectAsStateWithLifecycle()
    var presetName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var deletePreset by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Filter presets") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Presets are saved on this device.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = presetName, onValueChange = { presetName = it.take(50) }, singleLine = true, shape = CircleShape, label = { Text("Preset name") })
                Button(enabled = presetName.isNotBlank(), onClick = {
                    val problem = filters.validate()
                    if (problem != null) error = problem else { settingsModel.saveFilterPreset(presetName, filters); presetName = ""; error = null }
                }) { Text("Save current choices") }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                settings.filterPresets.forEach { preset ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onSelect(if (allowNsfw) preset.filters else preset.filters.withoutNsfw()) }, modifier = Modifier.weight(1f)) { Text(preset.name, maxLines = 1) }
                        TextButton(onClick = { deletePreset = preset.name }) { Text("Delete") }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
    deletePreset?.let { name -> AlertDialog(onDismissRequest = { deletePreset = null }, title = { Text("Delete preset?") },
        text = { Text("Remove $name from this device?") },
        confirmButton = { TextButton(onClick = { settingsModel.deleteFilterPreset(name); deletePreset = null }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { deletePreset = null }) { Text("Cancel") } }) }
}

@Composable
private fun FilterSections(filters: Filters, onChange: (Filters) -> Unit, allowNsfw: Boolean) {
    val haptics = rememberChromoraHaptics()
    val selectedCategories = buildList {
        if (filters.general) add("General")
        if (filters.anime) add("Anime")
        if (filters.people) add("People")
    }
    val selectedRatings = buildList {
        if (filters.sfw) add("SFW")
        if (filters.sketchy) add("Sketchy")
        if (filters.nsfw) add("NSFW")
    }
    val sortName = listOf("date_added" to "Latest", "relevance" to "Relevance", "random" to "Random", "views" to "Views", "favorites" to "Favorites", "toplist" to "Toplist")
        .firstOrNull { it.first == filters.sorting }?.second ?: "Latest"
    val sizeSummary = when {
        filters.minimum.isNotBlank() -> "At least ${filters.minimum.replace('x', '×')}"
        filters.resolutions.isNotBlank() -> filters.resolutions.split(',').size.let { "$it exact size${if (it == 1) "" else "s"}" }
        else -> "Any size"
    }
    val ratios = filters.ratios.split(',').filter { it.isNotBlank() }.map { it.replace('x', ':') }
    val selectedShade = paletteFamilies.flatMap { it.shades }.firstOrNull { it.value == filters.color }
    var expanded by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterSectionCard("Categories", selectedCategories.joinToString().ifBlank { "Choose at least one" }, expanded == "Categories", { expanded = if (expanded == "Categories") "" else "Categories" }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("General" to filters.general, "Anime" to filters.anime, "People" to filters.people).forEach { (label, selected) ->
                    FilterChip(selected = selected, onClick = {
                        haptics.selection()
                        onChange(when (label) { "General" -> filters.copy(general = !selected); "Anime" -> filters.copy(anime = !selected); else -> filters.copy(people = !selected) })
                    }, label = { Text(label) })
                }
            }
        }
        FilterSectionCard("Content rating", selectedRatings.joinToString().ifBlank { "Choose at least one" }, expanded == "Ratings", { expanded = if (expanded == "Ratings") "" else "Ratings" }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RatingFilterChip(Purity.SFW, filters.sfw, true) { onChange(filters.copy(sfw = !filters.sfw)) }
                RatingFilterChip(Purity.SKETCHY, filters.sketchy, true) { onChange(filters.copy(sketchy = !filters.sketchy)) }
                RatingFilterChip(Purity.NSFW, filters.nsfw, allowNsfw) { onChange(filters.copy(nsfw = !filters.nsfw)) }
            }
            Text(if (allowNsfw) "Ratings control what Wallhaven returns. Thumbnail blur is set in Settings." else "NSFW needs a verified Wallhaven API key. Sketchy access is controlled by Wallhaven.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FilterSectionCard("Sort", "$sortName · ${if (filters.order == "desc") "Descending" else "Ascending"}", expanded == "Sort", { expanded = if (expanded == "Sort") "" else "Sort" }) {
            SortFilterControls(filters, onChange)
        }
        FilterSectionCard("Resolution & aspect ratio", listOf(sizeSummary, ratios.joinToString().ifBlank { "Any ratio" }).joinToString(" · "), expanded == "Size", { expanded = if (expanded == "Size") "" else "Size" }) {
            ResolutionAndRatioFilters(filters = filters, onChange = onChange)
        }
        FilterSectionCard("Color", selectedShade?.name ?: "Any color", expanded == "Color", { expanded = if (expanded == "Color") "" else "Color" }) {
            ColorPalette(selectedColor = filters.color, onSelect = { onChange(filters.copy(color = it)) })
        }
    }
}

@Composable
private fun FilterSectionCard(title: String, summary: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val haptics = rememberChromoraHaptics()
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth().semantics { role = Role.Button; stateDescription = if (expanded) "Expanded" else "Collapsed" }.clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse $title" else "Expand $title", onClick = { haptics.click(); onToggle() }).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@Composable
private fun SortFilterControls(filters: Filters, onChange: (Filters) -> Unit) {
    val haptics = rememberChromoraHaptics()
    val sortOptions = listOf("date_added" to "Latest", "relevance" to "Relevance", "random" to "Random", "views" to "Views", "favorites" to "Favorites", "toplist" to "Toplist")
    var sortExpanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            OutlinedButton(onClick = { haptics.click(); sortExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(sortOptions.firstOrNull { it.first == filters.sorting }?.second ?: "Latest", modifier = Modifier.weight(1f))
                Text("⌄")
            }
            DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                sortOptions.forEach { (value, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { haptics.selection(); onChange(filters.copy(sorting = value)); sortExpanded = false }) }
            }
        }
        FilledTonalButton(onClick = { haptics.selection(); onChange(filters.copy(order = if (filters.order == "desc") "asc" else "desc")) },
            modifier = Modifier.semantics { contentDescription = "Sort order: ${if (filters.order == "desc") "Descending" else "Ascending"}. Tap to change." }) {
            Text(if (filters.order == "desc") "↓ Descending" else "↑ Ascending")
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

@Composable
private fun RatingFilterChip(purity: Purity, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val haptics = rememberChromoraHaptics()
    val rating = ratingColors(purity)
    FilterChip(selected = selected, enabled = enabled, onClick = { haptics.selection(); onClick() },
        label = { Text(if (purity == Purity.SKETCHY) "Sketchy" else purity.name) },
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
private fun ColorPalette(selectedColor: String, onSelect: (String) -> Unit) {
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
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        paletteFamilies.forEach { group ->
            FilterChip(selected = group.name == familyName, onClick = { haptics.selection(); familyName = group.name }, label = { Text(group.name) })
        }
    }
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



