package com.chromora.app.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomThemeDialog(saved: List<ThemePoint>, legacy: List<Int>, legacyHue: Int, initialStyle: CustomThemeStyle,
    appearance: String = "System",
    motionEnabled: Boolean = false,
    onApply: (List<ThemePoint>, CustomThemeStyle, String, (Boolean) -> Unit) -> Unit, onDismiss: () -> Unit) {
    var points by remember { mutableStateOf(customPointsForMode(saved.ifEmpty { legacyThemePoints(legacy, legacyHue) }, appearance).map {
        if (it.wheelAngle == null) it.copy(wheelAngle = closestRingAngle(it)) else it
    }) }
    var style by remember { mutableStateOf(initialStyle) }
    var draftAppearance by remember { mutableStateOf(appearance) }
    var selected by remember { mutableIntStateOf(0) }
    var advanced by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    val harmony = harmonyForCount(style.harmony, points.size)
    val active = selected.coerceIn(points.indices)
    val systemDark = isSystemInDarkTheme()
    val dark = when (draftAppearance) { "Light" -> false; "Dark", "AMOLED" -> true; else -> systemDark }
    val colorPoints = remember(points.map { Triple(it.hue, it.saturation, it.value) }) { themeColorPoints(points) }
    val backgroundPoints = remember(colorPoints.firstOrNull()) { colorPoints.take(1) }
    val draftScheme = remember(colorPoints, legacyHue, draftAppearance, dark) {
        customPreviewScheme(colorPoints, legacyHue, draftAppearance, dark)
    }
    val roles = if (draftAppearance == "AMOLED") listOf("Accent") else listOf("Background", "Buttons", "Accent")
    val stateDescriptionText = remember(colorPoints, draftAppearance, dark) { colorPoints.mapIndexed { index, point ->
        "${roles[index]} ${String.format(java.util.Locale.ROOT, "#%06X", point.color().toArgb() and 0xFFFFFF)}"
    }.joinToString(", ") + ", ${if (draftAppearance == "AMOLED") "AMOLED" else if (dark) "Dark" else "Light"}"
    }
    fun update(point: ThemePoint, index: Int) {
        points = if (harmony == "Floating") points.toMutableList().also { it[index] = point } else ringHarmonyPoints(point, points.size, harmony)
    }
    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
      MaterialTheme(colorScheme = draftScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).widthIn(max = 560.dp).fillMaxHeight(0.92f),
            shape = RoundedCornerShape(28.dp), color = Color.Transparent, contentColor = draftScheme.onBackground, tonalElevation = 0.dp) {
          Box(Modifier.fillMaxSize().testTag("custom-theme-popup").semantics { stateDescription = stateDescriptionText }.background(draftScheme.background)) {
            if (draftAppearance != "AMOLED") ThemeGradientBackground(backgroundPoints, draftScheme.background, style, Modifier.matchParentSize(), motionEnabled)
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Custom theme", style = MaterialTheme.typography.headlineSmall)
                        Text("Theme palette wheel", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(Modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            ModeButton("Light mode", "☀", !dark) { draftAppearance = "Light" }
                            ModeButton("Dark mode", "☾", dark && draftAppearance != "AMOLED") { draftAppearance = "Dark" }
                            ModeButton("AMOLED background", "◉", draftAppearance == "AMOLED") {
                                draftAppearance = "AMOLED"; points = customPointsForMode(points, draftAppearance); selected = 0; style = style.copy(harmony = "Auto")
                            }
                        }
                    }
                }
                HorizontalDivider()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HarmonyWheel(points, harmony, active, onSelect = { selected = it }, onChange = { point, index -> update(point, index) })
                    Text("Colors", style = MaterialTheme.typography.titleSmall)
                    Text(if (draftAppearance == "AMOLED") "AMOLED uses a black background and one color for buttons and accents."
                        else "The first color tints the background, the second colors buttons, and the third adds an accent. Missing colors are derived automatically.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Single", "Double", "3-point").forEachIndexed { index, label ->
                            FilterChip(selected = points.size == index + 1, enabled = draftAppearance != "AMOLED" || index == 0, onClick = {
                                val count = index + 1
                                val mode = harmonyForCount(style.harmony, count)
                                points = if (mode == "Floating") (points + ringHarmonyPoints(points.first(), count, if (count == 2) "Complementary" else "Split complementary").drop(points.size)).take(count)
                                    else ringHarmonyPoints(points.first(), count, mode)
                                selected = 0; style = style.copy(harmony = mode)
                            }, label = { Text(label) })
                        }
                    }
                    if (points.size > 1) {
                        Text("Harmony", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary)
                        val modes = if (points.size == 2) listOf("Complementary", "Single analogous", "Floating") else listOf("Split complementary", "Analogous", "Triadic", "Floating")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            modes.forEach { mode -> FilterChip(selected = harmony == mode, onClick = {
                                style = style.copy(harmony = mode)
                                if (mode != "Floating") points = ringHarmonyPoints(points.first(), points.size, mode)
                                selected = 0
                            }, label = { Text(mode) }) }
                        }
                    }
                    HorizontalDivider()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        points.forEachIndexed { index, point ->
                            val hex = remember(point.hue, point.saturation, point.value) {
                                String.format(java.util.Locale.ROOT, "#%06X", point.color().toArgb() and 0xFFFFFF)
                            }
                            Row(Modifier.clip(RoundedCornerShape(12.dp)).border(if (index == active) 1.dp else 0.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(12.dp)).clickable { selected = if (harmony == "Floating") index else 0 }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(point.color()))
                                Spacer(Modifier.width(7.dp))
                                Column {
                                    Text(if (draftAppearance == "AMOLED") "Accent" else listOf("Background", "Buttons", "Accent")[index], style = MaterialTheme.typography.labelMedium)
                                    Text(hex, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { advanced = !advanced }) { Text(if (advanced) "Hide color and surface controls" else "Color and surface controls") }
                    if (advanced) {
                        if (harmony == "Floating") Text("Editing color ${active + 1}", style = MaterialTheme.typography.labelLarge)
                        val point = points[active]
                        DraftSlider("Hue", point.hue, 359) { hue ->
                            val changed = point.copy(hue = hue)
                            update(changed.copy(wheelAngle = closestRingAngle(changed)), active)
                        }
                        DraftSlider("Saturation", point.saturation, 100) { update(point.copy(saturation = it), active) }
                        DraftSlider("Brightness", point.value, 100) { update(point.copy(value = it), active) }
                        Text("Surface", style = MaterialTheme.typography.titleSmall)
                        DraftSlider("Gradient opacity", style.opacity, 100) { style = style.copy(opacity = it) }
                        Text("Texture", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            themeTextures.forEach { texture -> FilterChip(selected = style.texture == texture, onClick = {
                                style = style.copy(texture = texture, textureAmount = if (texture != "None" && style.textureAmount == 0) 50 else style.textureAmount)
                            }, label = { Text(texture) }) }
                        }
                        if (style.texture != "None") DraftSlider("Texture strength", style.textureAmount, 100) { style = style.copy(textureAmount = it) }
                        Text("Opacity controls the app's color layer; the Android window stays opaque.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (saveError) Text("Could not save this theme. Try again.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(enabled = !saving, onClick = {
                        saving = true; saveError = false
                        onApply(points, style, draftAppearance) { success -> saving = false; if (success) onDismiss() else saveError = true }
                    }) { Text(if (saving) "Applying…" else "Apply theme") }
                }
            }
          }
        }
      }
    }
}

@Composable
private fun ModeButton(label: String, symbol: String, selected: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(38.dp).clip(CircleShape)
        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
        .semantics { contentDescription = label; stateDescription = if (selected) "Selected" else "Not selected" }) {
        Text(symbol, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun DraftSlider(label: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    Text("$label: $value${if (max == 359) "°" else "%"}", style = MaterialTheme.typography.labelMedium)
    Slider(value = value.toFloat(), onValueChange = { onChange(it.roundToInt()) }, valueRange = 0f..max.toFloat())
}

@Composable
internal fun HarmonyWheel(points: List<ThemePoint>, harmony: String, selected: Int,
    onSelect: (Int) -> Unit, onChange: (ThemePoint, Int) -> Unit) {
    val guide = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val density = LocalDensity.current
    val dashes = remember(density) { with(density) { PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) } }
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentPoints by rememberUpdatedState(points)
    val currentSelected by rememberUpdatedState(selected)
    fun hueAt(position: Offset, width: Int, height: Int): Int {
        val angle = atan2(position.y - height / 2f, position.x - width / 2f) * 180f / PI.toFloat()
        return ((angle + 450f) % 360f).roundToInt() % 360
    }
    fun radialPosition(position: Offset, width: Int, height: Int, maxRadius: Float): Int {
        val dx = position.x - width / 2f; val dy = position.y - height / 2f
        return (sqrt(dx * dx + dy * dy) / maxRadius.coerceAtLeast(1f) * 100).roundToInt().coerceIn(0, 100)
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, 320.dp)
      Box(Modifier.size(side).clip(CircleShape)) {
        HarmonyWheelFace(guide, surface, Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize().testTag("custom-color-wheel")
            .pointerInput(harmony, points.size) {
                detectTapGestures { pos ->
                    val hue = hueAt(pos, size.width, size.height)
                    val index = if (harmony == "Floating") currentSelected.coerceIn(currentPoints.indices) else 0
                    val outer = minOf(size.width, size.height) * 0.46f
                    val radius = if (harmony == "Floating") radialPosition(pos, size.width, size.height, outer * 0.73f + 2.dp.toPx()) else 100
                    currentOnChange(ringPoint(currentPoints[index], hue, radius), index)
                }
            }
            .pointerInput(harmony, points.size) {
                var dragIndex = 0
                var hueOffset = 0
                detectDragGestures(onDragStart = { start ->
                    val outer = minOf(size.width, size.height) * 0.46f
                    val maxRadius = outer * 0.73f + 2.dp.toPx()
                    val nearest = currentPoints.indices.minBy { index ->
                        val point = currentPoints[index]
                        val angle = ((point.wheelAngle ?: point.hue) - 90) * PI.toFloat() / 180f
                        val radius = maxRadius * (if (harmony == "Floating") point.wheelRadius ?: 100 else 100) / 100f
                        val dx = start.x - (size.width / 2f + cos(angle) * radius)
                        val dy = start.y - (size.height / 2f + sin(angle) * radius)
                        dx * dx + dy * dy
                    }
                    dragIndex = if (harmony == "Floating") nearest else 0
                    currentOnSelect(dragIndex)
                    hueOffset = if (harmony == "Floating") 0 else ((currentPoints[nearest].wheelAngle ?: currentPoints[nearest].hue) - (currentPoints.first().wheelAngle ?: currentPoints.first().hue) + 360) % 360
                }) { change, _ ->
                    val hue = (hueAt(change.position, size.width, size.height) - hueOffset + 360) % 360
                    val outer = minOf(size.width, size.height) * 0.46f
                    val radius = if (harmony == "Floating") radialPosition(change.position, size.width, size.height, outer * 0.73f + 2.dp.toPx()) else 100
                    currentOnChange(ringPoint(currentPoints[dragIndex], hue, radius), dragIndex)
                    change.consume()
                }
            }) {
            val center = Offset(size.width / 2, size.height / 2)
            val outer = size.minDimension * 0.46f
            points.forEachIndexed { index, point ->
                val a = ((point.wheelAngle ?: point.hue) - 90) * PI.toFloat() / 180f
                val markerRadius = (outer * 0.73f + 2.dp.toPx()) * (if (harmony == "Floating") point.wheelRadius ?: 100 else 100) / 100f
                val marker = center + Offset(cos(a), sin(a)) * markerRadius
                if (harmony != "Floating") drawLine(guide, center, marker, 1.5.dp.toPx(), pathEffect = dashes)
                drawCircle(Color.Black.copy(alpha = 0.25f), 13.dp.toPx(), marker + Offset(0f, 2.dp.toPx()))
                drawCircle(point.color(), 12.dp.toPx(), marker)
                drawCircle(Color.White, 11.dp.toPx(), marker, style = Stroke(if (index == selected) 3.dp.toPx() else 2.dp.toPx()))
            }
        }
      }
    }
    Text(if (harmony == "Floating") "Drag points independently to choose colors." else "Drag a point around the ring to choose a color.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Kept separate from moving handles so its display list stays reusable during a drag. */
@Composable
private fun HarmonyWheelFace(guide: Color, surface: Color, modifier: Modifier = Modifier) {
    val ringColors = remember { harmonyRingRgb.map { Color(0xff000000L or it.toLong()) } }
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val outer = size.minDimension * 0.46f
        val ringWidth = outer * 0.27f
        val ringRadius = outer - ringWidth / 2
        drawCircle(surface.copy(alpha = 0.35f), outer, center)
        ringColors.forEachIndexed { index, color ->
            drawArc(color, startAngle = index * 30f - 105f, sweepAngle = 30.1f, useCenter = false,
                topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                size = androidx.compose.ui.geometry.Size(ringRadius * 2, ringRadius * 2), style = Stroke(ringWidth))
        }
        val guideRadius = outer * 0.68f
        drawCircle(guide.copy(alpha = 0.8f), guideRadius, center, style = Stroke(1.dp.toPx()))
        drawCircle(guide.copy(alpha = 0.55f), outer * 0.45f, center, style = Stroke(1.dp.toPx()))
        repeat(12) { i ->
            val a = (i * 30 - 90) * PI.toFloat() / 180f
            val direction = Offset(cos(a), sin(a))
            drawLine(guide, center + direction * (guideRadius - 9.dp.toPx()), center + direction * guideRadius, 1.dp.toPx())
        }
    }
}
