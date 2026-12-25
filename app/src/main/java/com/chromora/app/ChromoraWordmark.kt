package com.chromora.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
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
