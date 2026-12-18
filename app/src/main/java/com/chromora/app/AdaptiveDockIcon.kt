package com.chromora.app

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/** Samples only the already-protected Compose layer; no screen pixels are read back. */
@Composable
internal fun AdaptiveDockIcon(icon: Int, description: String?, fallback: Color, backdrop: DockBackdrop?, observeSourceChanges: Boolean = false) {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { 22.dp.roundToPx().coerceAtLeast(1) }
    val effect = remember(context, icon, pixels, backdrop) {
        if (Build.VERSION.SDK_INT < 33 || backdrop == null) null else runCatching {
            val drawable = requireNotNull(ContextCompat.getDrawable(context, icon)).mutate()
            val mask = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, pixels, pixels)
            drawable.draw(Canvas(mask))
            val shader = RuntimeShader(ADAPTIVE_ICON_SHADER)
            shader.setFloatUniform("extent", pixels.toFloat())
            shader.setInputShader("mask", BitmapShader(mask, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }.getOrNull()
    }
    if (effect == null || backdrop == null) {
        Icon(painterResource(icon), contentDescription = description, tint = fallback, modifier = Modifier.size(22.dp))
        return
    }
    val layer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.size(22.dp).then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
        .onGloballyPositioned { position = it.positionOnScreen() }
        .drawWithContent {
            if (observeSourceChanges) backdrop.revision
            val relative = position - backdrop.sourcePosition
            layer.record(size = IntSize(pixels, pixels)) {
                drawRect(Color.Black)
                translate(-relative.x, -relative.y) { drawLayer(backdrop.source) }
            }
            layer.renderEffect = effect
            drawLayer(layer)
        })
}

internal const val ADAPTIVE_ICON_SHADER = """
    uniform shader content;
    uniform shader mask;
    uniform float extent;
    half4 main(float2 p) {
        half3 a = content.eval(float2(extent * 0.2, extent * 0.2)).rgb;
        half3 b = content.eval(float2(extent * 0.5, extent * 0.2)).rgb;
        half3 c = content.eval(float2(extent * 0.8, extent * 0.2)).rgb;
        half3 d = content.eval(float2(extent * 0.2, extent * 0.5)).rgb;
        half3 e = content.eval(float2(extent * 0.5, extent * 0.5)).rgb;
        half3 f = content.eval(float2(extent * 0.8, extent * 0.5)).rgb;
        half3 g = content.eval(float2(extent * 0.2, extent * 0.8)).rgb;
        half3 h = content.eval(float2(extent * 0.5, extent * 0.8)).rgb;
        half3 i = content.eval(float2(extent * 0.8, extent * 0.8)).rgb;
        half lightness = dot((a+b+c+d+e+f+g+h+i) / 9.0, half3(0.2126, 0.7152, 0.0722));
        half alpha = mask.eval(p).a;
        half3 color = lightness > 0.50 ? half3(0.19, 0.20, 0.23) : half3(1.0);
        return half4(color * alpha, alpha);
    }
"""
