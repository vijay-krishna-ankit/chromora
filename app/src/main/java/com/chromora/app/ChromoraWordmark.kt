package com.chromora.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt

internal data class WordmarkAsset(val drawable: Int, val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Bounds exclude transparent padding in the generated artwork; the source image is unchanged. */
internal fun chromoraWordmarkAsset(icon: Int): WordmarkAsset = when (icon) {
    1 -> WordmarkAsset(R.drawable.chromora_wordmark_1, 40, 200, 2160, 508)
    2 -> WordmarkAsset(R.drawable.chromora_wordmark_2, 92, 232, 2124, 524)
    3 -> WordmarkAsset(R.drawable.chromora_wordmark_3, 112, 116, 2076, 624)
    7 -> WordmarkAsset(R.drawable.chromora_wordmark_7, 44, 164, 2156, 576)
    8 -> WordmarkAsset(R.drawable.chromora_wordmark_8, 20, 212, 2140, 552)
    10 -> WordmarkAsset(R.drawable.chromora_wordmark_10, 40, 208, 2132, 520)
    11 -> WordmarkAsset(R.drawable.chromora_wordmark_11, 36, 184, 2156, 504)
    else -> WordmarkAsset(R.drawable.chromora_wordmark_0, 40, 216, 2140, 520)
}

@Composable
internal fun ChromoraWordmark(icon: Int, modifier: Modifier = Modifier) {
    if (icon == 13 || icon == 14) {
        ThemedArtTitle(icon, MaterialTheme.colorScheme.background.luminance() < 0.28f, modifier)
        return
    }
    if (icon in 12..14) {
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.28f
        val colors = when (icon) {
            12 -> if (dark) listOf(Color(0xFFFFDEA0), Color(0xFFFFA2C7)) else listOf(Color(0xFF6D183F), Color(0xFF826015))
            13 -> if (dark) listOf(Color(0xFFF9E8C5), Color(0xFFD9B866)) else listOf(Color(0xFF18335B), Color(0xFF845E20))
            else -> if (dark) listOf(Color(0xFFFFA2B1), Color(0xFFFFDC80), Color(0xFF9EEDE1), Color(0xFFC6B0FF)) else listOf(Color(0xFF9D2449), Color(0xFF916400), Color(0xFF006B75), Color(0xFF59369C))
        }
        Text("Chromora", modifier = modifier.semantics { contentDescription = "CHROMORA" }, maxLines = 1,
            style = TextStyle(brush = Brush.horizontalGradient(colors), fontSize = 25.sp,
                fontFamily = if (icon == 14) FontFamily.SansSerif else FontFamily.Serif,
                fontStyle = if (icon == 13) FontStyle.Italic else FontStyle.Normal,
                fontWeight = if (icon == 14) FontWeight.SemiBold else FontWeight.Medium))
        return
    }
    val asset = remember(icon) { chromoraWordmarkAsset(icon) }
    val resources = LocalContext.current.resources
    val bitmap = remember(resources, asset.drawable) { ImageBitmap.imageResource(resources, asset.drawable) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.28f
    // Lighten the artwork in dark mode without flattening its icon-specific hues or details.
    val colorFilter = remember(dark) {
        if (!dark) null else ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            0.65f, 0f, 0f, 0f, 120f,
            0f, 0.65f, 0f, 0f, 120f,
            0f, 0f, 0.65f, 0f, 120f,
            0f, 0f, 0f, 1f, 0f
        )))
    }
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    Canvas(modifier.width(140.dp * scale).height(30.dp * scale).semantics { contentDescription = "CHROMORA" }) {
        val sourceWidth = asset.right - asset.left
        val sourceHeight = asset.bottom - asset.top
        val fit = minOf(size.width / sourceWidth, size.height / sourceHeight)
        val drawWidth = (sourceWidth * fit).roundToInt().coerceAtLeast(1)
        val drawHeight = (sourceHeight * fit).roundToInt().coerceAtLeast(1)
        drawImage(bitmap, srcOffset = IntOffset(asset.left, asset.top), srcSize = IntSize(sourceWidth, sourceHeight),
            dstOffset = IntOffset(0, ((size.height - drawHeight) / 2).roundToInt()), dstSize = IntSize(drawWidth, drawHeight), colorFilter = colorFilter)
    }
}

/** Ink uses repaired gold seams; Crystal uses a clean cut-gem accent and a cool metallic title. */
@Composable
internal fun ThemedArtTitle(icon: Int, dark: Boolean, modifier: Modifier = Modifier, fontSize: TextUnit = 25.sp) {
    val ink = icon == 13
    val textColors = if (ink) {
        if (dark) listOf(Color(0xFFFFEDCE), Color(0xFFE2BB6C)) else listOf(Color(0xFF112A4C), Color(0xFF32537A))
    } else {
        if (dark) listOf(Color.White, Color(0xFFBED9FA), Color(0xFFE1D0FF)) else listOf(Color(0xFF152B4C), Color(0xFF3A3D70), Color(0xFF324A6C))
    }
    Text("Chromora", modifier = modifier
        .semantics { contentDescription = "CHROMORA" }
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (ink) {
                val seam = Path().apply {
                    moveTo(w * .03f, h * .88f); lineTo(w * .21f, h * .90f)
                    lineTo(w * .28f, h * .81f); lineTo(w * .40f, h * .91f)
                    lineTo(w * .53f, h * .86f); lineTo(w * .66f, h * .94f)
                    lineTo(w * .78f, h * .85f); lineTo(w * .97f, h * .89f)
                    moveTo(w * .28f, h * .81f); lineTo(w * .31f, h * .69f)
                    moveTo(w * .66f, h * .94f); lineTo(w * .69f, h * .76f)
                }
                drawPath(seam, if (dark) Color(0xFFFFD879) else Color(0xFFB67A1D), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))
            } else {
                val facets = listOf(Color(0xFFE45A8D), Color(0xFFE3B449), Color(0xFF38AFA8), Color(0xFF6C83E8), Color(0xFFAD6DCA))
                facets.forEachIndexed { index, color ->
                    val x = w * (.27f + index * .105f)
                    val triangle = Path().apply { moveTo(x, h * .93f); lineTo(x + w * .045f, h * .80f); lineTo(x + w * .09f, h * .93f); close() }
                    drawPath(triangle, color)
                }
            }
        }, maxLines = 1,
        style = TextStyle(brush = Brush.horizontalGradient(textColors), fontSize = fontSize,
            fontFamily = if (ink) FontFamily.Serif else FontFamily.SansSerif,
            fontStyle = if (ink) FontStyle.Italic else FontStyle.Normal,
            fontWeight = if (ink) FontWeight.Medium else FontWeight.Bold,
            letterSpacing = if (ink) 0.sp else (-.5).sp))
}
