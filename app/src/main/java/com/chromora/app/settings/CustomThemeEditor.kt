package com.chromora.app.settings

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal fun ThemePoint.color() = Color.hsv(hue.toFloat(), saturation / 100f, value / 100f)

@Composable
internal fun ThemeGradientBackground(points: List<ThemePoint>, base: Color, style: CustomThemeStyle, modifier: Modifier = Modifier) {
    Canvas(modifier.drawWithCache {
        val dark = base.luminance() < 0.5f
        val brushes = fixedThemePoints(customBackgroundPoints(points)).map { point ->
            val center = Offset(size.width * point.x / 100f, size.height * point.y / 100f)
            val color = lerp(base, point.color(), if (dark) 0.27f else 0.20f)
            Brush.radialGradient(listOf(color.copy(alpha = style.opacity / 100f), Color.Transparent), center, maxOf(size.width, size.height) * 0.8f)
        }
        val texture = Path()
        if (style.texture != "None" && style.textureAmount > 0) {
            val cell = 22.dp.toPx()
            for (row in 0..(size.height / cell).toInt()) for (column in 0..(size.width / cell).toInt()) {
                val hash = (row * 73 + column * 131 + row * column * 17) and 255
                val x = column * cell + cell * ((hash % 11) / 11f)
                val y = row * cell + cell * ((hash % 7) / 7f)
                when (style.texture) {
                    "Grain", "Sand" -> {
                        val radius = if (style.texture == "Grain") 0.8.dp.toPx() else (1 + hash % 3).dp.toPx()
                        texture.addOval(Rect(x - radius, y - radius, x + radius, y + radius))
                    }
                    "Denim", "Tweed" -> {
                        val length = 9.dp.toPx()
                        texture.moveTo(x, y); texture.lineTo(x + length, y + length)
                        if (style.texture == "Tweed") { texture.moveTo(x + length, y); texture.lineTo(x, y + length) }
                    }
                }
            }
        }
        val ink = (if (dark) Color.White else Color.Black).copy(alpha = style.textureAmount / 100f * 0.075f)
        val textureStroke = Stroke(1.dp.toPx())
        onDrawBehind {
            drawRect(base)
            brushes.forEach { drawRect(brush = it) }
            if (style.texture == "Denim" || style.texture == "Tweed") drawPath(texture, ink, style = textureStroke)
            else drawPath(texture, ink)
        }
    }) {}
}

