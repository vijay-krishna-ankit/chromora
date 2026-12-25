package com.chromora.app.viewer

import kotlin.math.min
import com.chromora.app.data.Wallpaper

/** Use actual local dimensions when available; never discard known metadata for missing bounds. */
internal fun withLocalDimensions(wallpaper: Wallpaper, width: Int, height: Int): Wallpaper =
    if (width > 0 && height > 0) wallpaper.copy(width = width, height = height) else wallpaper
data class PanLimits(val x: Float, val y: Float)

/** Match the maximum displayed image scale in both viewer fit modes. */
fun viewerMaxZoom(viewWidth: Int, viewHeight: Int, imageWidth: Int, imageHeight: Int, fitHeight: Boolean): Float {
    if (fitHeight || viewWidth <= 0 || viewHeight <= 0 || imageWidth <= 0 || imageHeight <= 0) return 16f
    val widthScale = viewWidth.toFloat() / imageWidth
    val heightScale = viewHeight.toFloat() / imageHeight
    return 16f * heightScale / min(widthScale, heightScale)
}

/** Returns the adjacent page only after a quarter of the viewport has been dragged. */
fun swipeTarget(offset: Float, width: Int, index: Int, count: Int): Int? {
    if (width <= 0 || index !in 0 until count || kotlin.math.abs(offset) < width * 0.25f) return null
    val target = if (offset < 0f) index + 1 else index - 1
    return target.takeIf { it in 0 until count }
}

/** Panning bounds after fitting the image and applying zoom. */
fun panLimits(viewWidth: Int, viewHeight: Int, imageWidth: Int, imageHeight: Int, fitHeight: Boolean, zoom: Float): PanLimits {
    if (viewWidth <= 0 || viewHeight <= 0 || imageWidth <= 0 || imageHeight <= 0) return PanLimits(0f, 0f)
    val widthScale = viewWidth.toFloat() / imageWidth
    val heightScale = viewHeight.toFloat() / imageHeight
    val scale = (if (fitHeight) heightScale else min(widthScale, heightScale)) * zoom.coerceAtLeast(1f)
    return PanLimits(((imageWidth * scale - viewWidth) / 2f).coerceAtLeast(0f), ((imageHeight * scale - viewHeight) / 2f).coerceAtLeast(0f))
}

fun horizontalPanLimit(viewWidth: Int, viewHeight: Int, imageWidth: Int, imageHeight: Int): Float =
    panLimits(viewWidth, viewHeight, imageWidth, imageHeight, fitHeight = true, zoom = 1f).x

fun heightFitRatio(viewWidth: Int, viewHeight: Int, imageWidth: Int, imageHeight: Int): Float {
    if (viewWidth <= 0 || viewHeight <= 0 || imageWidth <= 0 || imageHeight <= 0) return 1f
    val heightScale = viewHeight.toFloat() / imageHeight
    return heightScale / min(viewWidth.toFloat() / imageWidth, heightScale)
}

/** Keep the image point under the gesture centroid fixed, within the pan bounds. */
fun anchoredPan(pan: Float, centroid: Float, center: Float, movement: Float, scaleChange: Float, limit: Float): Float =
    (pan * scaleChange + (centroid - center) * (1f - scaleChange) + movement).coerceIn(-limit, limit)

/** Move the tapped image point toward the viewport center, stopping at the image edges. */
internal fun centeredTapPan(pan: Float, tap: Float, center: Float, scaleChange: Float, limit: Float): Float =
    ((pan - (tap - center)) * scaleChange).coerceIn(-limit, limit)
