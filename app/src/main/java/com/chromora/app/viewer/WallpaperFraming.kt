package com.chromora.app.viewer

import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

internal data class WallpaperFraming(val scale: Float, val centerX: Float, val centerY: Float, val panX: Float, val panY: Float)

/** Image-space framing shared by preview and final rendering. The rotated image covers the entire screen. */
internal fun wallpaperFraming(imageWidth: Int, imageHeight: Int, viewWidth: Int, viewHeight: Int,
    rotation: Float, zoom: Float, x: Float, y: Float): WallpaperFraming {
    require(imageWidth > 0 && imageHeight > 0 && viewWidth > 0 && viewHeight > 0)
    val radians = Math.toRadians(rotation.toDouble())
    val c = abs(cos(radians)).toFloat()
    val s = abs(sin(radians)).toFloat()
    val projectedWidth = c * viewWidth + s * viewHeight
    val projectedHeight = s * viewWidth + c * viewHeight
    val scale = max(projectedWidth / imageWidth, projectedHeight / imageHeight) * zoom.coerceIn(1f, 4f)
    val panX = (imageWidth / 2f - projectedWidth / (2f * scale)).coerceAtLeast(0f)
    val panY = (imageHeight / 2f - projectedHeight / (2f * scale)).coerceAtLeast(0f)
    return WallpaperFraming(scale, imageWidth / 2f + x.coerceIn(-1f, 1f) * panX,
        imageHeight / 2f + y.coerceIn(-1f, 1f) * panY, panX, panY)
}

internal fun framingRegion(frame: WallpaperFraming, imageWidth: Int, imageHeight: Int,
    viewWidth: Int, viewHeight: Int, rotation: Float): Rect {
    val radians = Math.toRadians(rotation.toDouble())
    val c = cos(radians).toFloat()
    val s = sin(radians).toFloat()
    val points = listOf(-viewWidth / 2f to -viewHeight / 2f, viewWidth / 2f to -viewHeight / 2f,
        -viewWidth / 2f to viewHeight / 2f, viewWidth / 2f to viewHeight / 2f).map { (x, y) ->
        frame.centerX + (c * x + s * y) / frame.scale to frame.centerY + (-s * x + c * y) / frame.scale
    }
    return Rect(floor(points.minOf { it.first }.toDouble()).toInt().coerceIn(0, imageWidth - 1),
        floor(points.minOf { it.second }.toDouble()).toInt().coerceIn(0, imageHeight - 1),
        ceil(points.maxOf { it.first }.toDouble()).toInt().coerceIn(1, imageWidth),
        ceil(points.maxOf { it.second }.toDouble()).toInt().coerceIn(1, imageHeight))
}
