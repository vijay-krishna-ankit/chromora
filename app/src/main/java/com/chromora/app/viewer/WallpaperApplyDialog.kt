package com.chromora.app.viewer

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.PI

internal fun wallpaperCrop(imageWidth: Int, imageHeight: Int, targetWidth: Int, targetHeight: Int, x: Float, y: Float, zoom: Float = 1f): Rect {
    require(imageWidth > 0 && imageHeight > 0 && targetWidth > 0 && targetHeight > 0)
    val baseScale = max(targetWidth.toDouble() / imageWidth, targetHeight.toDouble() / imageHeight) * zoom.coerceIn(1f, 4f)
    val width = (targetWidth / baseScale).roundToInt().coerceIn(1, imageWidth)
    val height = (targetHeight / baseScale).roundToInt().coerceIn(1, imageHeight)
    val left = ((imageWidth - width) * ((x.coerceIn(-1f, 1f) + 1f) / 2f)).roundToInt()
    val top = ((imageHeight - height) * ((y.coerceIn(-1f, 1f) + 1f) / 2f)).roundToInt()
    return Rect(left, top, left + width, top + height)
}

internal fun orientationSwapsDimensions(orientation: Int): Boolean = orientation in 5..8

/** Map the visible, EXIF-oriented rectangle back to the encoded image coordinates. */
internal fun orientedCropToRaw(crop: Rect, width: Int, height: Int, orientation: Int): Rect {
    fun point(x: Int, y: Int): Pair<Int, Int> = when (orientation) {
        2 -> width - x to y
        3 -> width - x to height - y
        4 -> x to height - y
        5 -> y to x
        6 -> y to height - x
        7 -> width - y to height - x
        8 -> width - y to x
        else -> x to y
    }
    val points = listOf(point(crop.left, crop.top), point(crop.right, crop.top), point(crop.left, crop.bottom), point(crop.right, crop.bottom))
    return Rect(points.minOf { it.first }, points.minOf { it.second }, points.maxOf { it.first }, points.maxOf { it.second })
}

internal fun orientBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
    val values = when (orientation) {
        2 -> floatArrayOf(-1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        3 -> floatArrayOf(-1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 1f)
        4 -> floatArrayOf(1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 1f)
        5 -> floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        6 -> floatArrayOf(0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        7 -> floatArrayOf(0f, -1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
        8 -> floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { setValues(values) }, true)
}

/** Render an oriented source region with the same transform used by the preview. */
internal fun renderFramedRegion(bitmap: Bitmap, region: Rect, frame: WallpaperFraming,
    width: Int, height: Int, rotation: Float): Bitmap {
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    try {
        val canvas = AndroidCanvas(output)
        canvas.drawColor(android.graphics.Color.BLACK)
        canvas.translate(width / 2f, height / 2f)
        canvas.rotate(rotation)
        canvas.scale(frame.scale, frame.scale)
        canvas.translate(-frame.centerX, -frame.centerY)
        canvas.drawBitmap(bitmap, null, RectF(region), Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))
        return output
    } catch (error: Exception) { output.recycle(); throw error }
}

private data class ImageInfo(val rawWidth: Int, val rawHeight: Int, val orientation: Int) {
    val width get() = if (orientationSwapsDimensions(orientation)) rawHeight else rawWidth
    val height get() = if (orientationSwapsDimensions(orientation)) rawWidth else rawHeight
}

private enum class CompositionGuide(val label: String) {
    THIRDS("Rule of thirds"), SQUARE("Square grid"), DIAGONAL("Diagonal + square"),
    GOLDEN("Golden ratio"), CENTER("Center cross"), FOUR_BY_FOUR("4 × 4 grid"),
    FIVE_BY_FIVE("5 × 5 grid"), DIAGONALS("Diagonal cross"), CIRCLES("Center circles"), SPIRAL("Golden spiral"),
    MARGINS("10% margins"), OFF("Off")
}

@Composable
fun WallpaperApplyDialog(uri: Uri, sensitive: Boolean, onClose: () -> Unit, onApplied: () -> Unit, enableRotation: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { WallpaperManager.getInstance(context) }
    val displayBounds = remember { context.getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds }
    val screenWidth = displayBounds.width().coerceAtLeast(1)
    val screenHeight = displayBounds.height().coerceAtLeast(1)
    var info by remember(uri) { mutableStateOf<ImageInfo?>(null) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var positionX by remember(uri) { mutableFloatStateOf(0f) }
    var positionY by remember(uri) { mutableFloatStateOf(0f) }
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var rotation by remember(uri) { mutableFloatStateOf(0f) }
    val previewRequest = remember(context, uri) { ImageRequest.Builder(context).data(uri).size(4096).build() }
    val previewPainter = rememberAsyncImagePainter(previewRequest)
    var home by remember { mutableStateOf(true) }
    var lock by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var guide by remember { mutableStateOf(CompositionGuide.THIRDS) }
    var guideMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(uri) {
        info = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                (context.contentResolver.openInputStream(uri) ?: error("Image unavailable")).use { BitmapFactory.decodeStream(it, null, options) }
                require(options.outWidth > 0 && options.outHeight > 0)
                val orientation = runCatching { (context.contentResolver.openInputStream(uri) ?: error("Image unavailable")).use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
                } }.getOrDefault(ExifInterface.ORIENTATION_UNDEFINED)
                ImageInfo(options.outWidth, options.outHeight, orientation)
            }.getOrNull()
        }
        if (info == null) error = "Could not read the wallpaper image."
    }
    Dialog(onDismissRequest = { if (!busy) onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false,
        securePolicy = if (sensitive) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit)) {
        Surface(Modifier.fillMaxWidth().fillMaxHeight(0.94f).padding(12.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Wallpaper preview", style = MaterialTheme.typography.titleLarge)
                    TextButton(enabled = !busy, onClick = onClose) { Text("Close") }
                }
                Text(if (enableRotation) "Pinch to zoom, twist to rotate, and drag to position." else "Pinch or use the slider to zoom; drag to position.", style = MaterialTheme.typography.bodySmall)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    val ratio = screenWidth.toFloat() / screenHeight
                    val previewWidth = minOf(maxWidth, maxHeight * ratio)
                    Box(Modifier.width(previewWidth).aspectRatio(ratio).testTag("wallpaper-apply-viewport").clipToBounds()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.background(Color.Black)
                        .onSizeChanged { viewport = it }
                        .pointerInput(uri, info, viewport, busy, enableRotation) {
                            detectTransformGestures { _, pan, zoomChange, rotationChange ->
                                if (!busy) {
                                    val image = info
                                    val updatedZoom = (zoom * zoomChange).coerceIn(1f, 4f)
                                    zoom = updatedZoom
                                    if (enableRotation) rotation = ((rotation + rotationChange + 540f) % 360f) - 180f
                                    if (image != null && viewport.width > 0 && viewport.height > 0) {
                                        val frame = wallpaperFraming(image.width, image.height, viewport.width, viewport.height, rotation, updatedZoom, positionX, positionY)
                                        val angle = Math.toRadians(rotation.toDouble())
                                        val c = cos(angle).toFloat(); val s = sin(angle).toFloat()
                                        val localX = c * pan.x + s * pan.y
                                        val localY = -s * pan.x + c * pan.y
                                        if (frame.panX > 0.001f) positionX = (positionX - localX / (frame.scale * frame.panX)).coerceIn(-1f, 1f)
                                        if (frame.panY > 0.001f) positionY = (positionY - localY / (frame.scale * frame.panY)).coerceIn(-1f, 1f)
                                    }
                                }
                            }
                        }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.matchParentSize().semantics { contentDescription = "Wallpaper positioning preview" }) {
                            val image = info
                            if (image != null && size.width > 0f && size.height > 0f) {
                                val frame = wallpaperFraming(image.width, image.height, size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1), rotation, zoom, positionX, positionY)
                                withTransform({
                                    translate(size.width / 2f, size.height / 2f)
                                    rotate(rotation, Offset.Zero)
                                    scale(frame.scale, frame.scale, Offset.Zero)
                                    translate(-frame.centerX, -frame.centerY)
                                }) { with(previewPainter) { draw(Size(image.width.toFloat(), image.height.toFloat())) } }
                            }
                        }
                        Canvas(Modifier.matchParentSize()) {
                            val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                            // Difference blending adapts to the local image, including mixed light/dark areas.
                            val gridColor = Color.White.copy(alpha = 0.9f)
                            val fractions = when (guide) {
                                CompositionGuide.THIRDS -> listOf(1f / 3f, 2f / 3f)
                                CompositionGuide.GOLDEN, CompositionGuide.SPIRAL -> listOf(0.381966f, 0.618034f)
                                CompositionGuide.CENTER -> listOf(0.5f)
                                CompositionGuide.FOUR_BY_FOUR -> (1..3).map { it / 4f }
                                CompositionGuide.FIVE_BY_FIVE -> (1..4).map { it / 5f }
                                else -> emptyList()
                            }
                            for (fraction in fractions) {
                                drawLine(gridColor, Offset(size.width * fraction, 0f), Offset(size.width * fraction, size.height),
                                    strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashes, blendMode = BlendMode.Difference)
                                drawLine(gridColor, Offset(0f, size.height * fraction), Offset(size.width, size.height * fraction),
                                    strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashes, blendMode = BlendMode.Difference)
                            }
                            if (guide == CompositionGuide.SQUARE || guide == CompositionGuide.DIAGONAL) {
                                val spacing = size.width / 4f
                                for (i in 1..3) drawLine(gridColor, Offset(spacing * i, 0f), Offset(spacing * i, size.height),
                                    strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashes, blendMode = BlendMode.Difference)
                                var y = spacing
                                while (y < size.height) {
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y),
                                        strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashes, blendMode = BlendMode.Difference)
                                    y += spacing
                                }
                            }
                            if (guide == CompositionGuide.DIAGONAL || guide == CompositionGuide.DIAGONALS) {
                                drawLine(gridColor, Offset.Zero, Offset(size.width, size.height), strokeWidth = 1.dp.toPx(), pathEffect = dashes, blendMode = BlendMode.Difference)
                                drawLine(gridColor, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 1.dp.toPx(), pathEffect = dashes, blendMode = BlendMode.Difference)
                            }
                            if (guide == CompositionGuide.CIRCLES) {
                                for (fraction in listOf(0.2f, 0.35f, 0.5f)) {
                                    drawCircle(gridColor, radius = size.minDimension * fraction, center = center,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx(), pathEffect = dashes), blendMode = BlendMode.Difference)
                                }
                            }
                            if (guide == CompositionGuide.SPIRAL) {
                                // A logarithmic golden spiral grows by φ every quarter turn.
                                val spiral = Path()
                                val growth = ln((1.0 + kotlin.math.sqrt(5.0)) / 2.0) / (PI / 2.0)
                                for (step in 0..360) {
                                    val angle = step * 8.0 * PI / 360.0
                                    val radius = size.minDimension * 0.014 * exp(growth * angle)
                                    val x = center.x + (radius * cos(angle)).toFloat()
                                    val y = center.y + (radius * sin(angle)).toFloat()
                                    if (step == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
                                }
                                drawPath(spiral, gridColor,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.Difference)
                            }
                            if (guide == CompositionGuide.MARGINS) {
                                drawRect(gridColor, topLeft = Offset(size.width * 0.1f, size.height * 0.1f),
                                    size = Size(size.width * 0.8f, size.height * 0.8f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx(), pathEffect = dashes), blendMode = BlendMode.Difference)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Composition guide", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Box {
                        TextButton(onClick = { guideMenuOpen = true }, enabled = !busy) { Text("${guide.label} ▾") }
                        DropdownMenu(expanded = guideMenuOpen, onDismissRequest = { guideMenuOpen = false }) {
                            CompositionGuide.entries.forEach { option ->
                                DropdownMenuItem(text = { Text(option.label) }, onClick = { guide = option; guideMenuOpen = false })
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Zoom", style = MaterialTheme.typography.labelMedium)
                    Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..4f, enabled = !busy && info != null, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                if (enableRotation) Text("Rotation: ${rotation.roundToInt()}° · two-finger twist", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = home, onClick = { home = !home }, enabled = !busy, label = { Text("Home") })
                    FilterChip(selected = lock, onClick = { lock = !lock }, enabled = !busy, label = { Text("Lock") })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Button(enabled = info != null && (home || lock) && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    val image = info ?: return@Button
                    val frame = wallpaperFraming(image.width, image.height, screenWidth, screenHeight, rotation, zoom, positionX, positionY)
                    val crop = framingRegion(frame, image.width, image.height, screenWidth, screenHeight, rotation)
                    val rawCrop = orientedCropToRaw(crop, image.rawWidth, image.rawHeight, image.orientation)
                    val flags = (if (home) WallpaperManager.FLAG_SYSTEM else 0) or (if (lock) WallpaperManager.FLAG_LOCK else 0)
                    busy = true; error = null
                    scope.launch {
                        val success = withContext(Dispatchers.IO) { runCatching {
                            var sample = 1
                            while (frame.scale * (sample * 2) <= 1f && sample < 128) sample *= 2
                            val options = BitmapFactory.Options().apply { inSampleSize = sample }
                            val decoded = (context.contentResolver.openInputStream(uri) ?: error("Image unavailable")).use { input ->
                                val decoder = BitmapRegionDecoder.newInstance(input, false) ?: error("Unsupported image")
                                try { decoder.decodeRegion(rawCrop, options) ?: error("Could not decode image") } finally { decoder.recycle() }
                            }
                            var oriented: Bitmap? = null
                            var framed: Bitmap? = null
                            try {
                                oriented = orientBitmap(decoded, image.orientation)
                                framed = renderFramedRegion(oriented, crop, frame, screenWidth, screenHeight, rotation)
                                check(manager.setBitmap(framed, null, false, flags) > 0)
                            } finally { framed?.recycle(); if (oriented != null && oriented !== decoded) oriented.recycle(); decoded.recycle() }
                        }.isSuccess }
                        busy = false
                        if (success) { onApplied(); onClose() } else error = "Could not set wallpaper. Please try again."
                    }
                }) { Text(if (busy) "Applying…" else "Set wallpaper") }
                Text("Your launcher may adjust how the wallpaper is displayed.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
