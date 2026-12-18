package com.chromora.app

import android.app.ActivityManager
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/** Records only the UI already drawn by Compose, after its content-protection gate. */
@Stable
internal class DockBackdrop(val source: GraphicsLayer) {
    var sourcePosition by mutableStateOf(Offset.Zero)
    var revision by mutableIntStateOf(0)
        private set
    private var nextRevision = 0
    fun notifySourceDrawn() { revision = ++nextRevision }
}

@Composable
internal fun rememberDockBackdrop(enabled: Boolean = true): DockBackdrop? {
    if (!enabled) return null
    val context = LocalContext.current
    val activityManager = remember(context) { context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager }
    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var powerSave by remember(powerManager) { mutableStateOf(powerManager.isPowerSaveMode) }
    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { powerSave = powerManager.isPowerSaveMode }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    val supported = !activityManager.isLowRamDevice && !powerSave
    val layer = rememberGraphicsLayer()
    return remember(layer, supported) { if (supported) DockBackdrop(layer) else null }
}

internal fun Modifier.dockBackdropSource(backdrop: DockBackdrop?): Modifier {
    if (backdrop == null) return this
    return this.onGloballyPositioned { backdrop.sourcePosition = it.positionOnScreen() }
        .drawWithContent {
            backdrop.source.record { this@drawWithContent.drawContent() }
            backdrop.notifySourceDrawn()
            drawLayer(backdrop.source)
        }
}

@Composable
internal fun LiquidDockBackdrop(backdrop: DockBackdrop?, fallback: Color, modifier: Modifier = Modifier, frost: Int = 0, refraction: Int = 50, observeSourceChanges: Boolean = false) {
    if (backdrop == null) return
    val layer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    var effectSize by remember { mutableStateOf(IntSize.Zero) }
    val blur = remember(density, frost) { val radius = 10f * density * frost.coerceIn(0, 100) / 100f; if (radius > 0f) runCatching { AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) }.getOrNull() else null }
    val shader = remember { if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(LIQUID_SHADER) }.getOrNull() else null }
    val effect = remember(effectSize, density, blur, shader, refraction) { liquidDockEffect(effectSize, density, blur, shader, refraction) }
    Box(modifier.onGloballyPositioned {
        position = it.positionOnScreen()
        effectSize = it.size
    }.drawWithContent {
        if (observeSourceChanges) backdrop.revision
        val relative = position - backdrop.sourcePosition
        layer.record(size = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))) {
            drawRect(fallback)
            translate(-relative.x, -relative.y) { drawLayer(backdrop.source) }
        }
        layer.renderEffect = effect
        drawLayer(layer)
        drawContent()
    })
}

private fun liquidDockEffect(size: IntSize, density: Float, blur: AndroidRenderEffect?, shader: RuntimeShader?, refraction: Int): androidx.compose.ui.graphics.RenderEffect? {
    if (size.width <= 0 || size.height <= 0) return null
    return runCatching {
        if (Build.VERSION.SDK_INT >= 33 && shader != null && refraction > 0) {
            shader.setFloatUniform("resolution", size.width.toFloat(), size.height.toFloat())
            shader.setFloatUniform("strength", 48f * density * refraction.coerceIn(0, 100) / 100f)
            val refraction = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
            (if (blur != null) AndroidRenderEffect.createChainEffect(refraction, blur) else refraction).asComposeRenderEffect()
        } else blur?.asComposeRenderEffect()
    }.getOrElse { blur?.asComposeRenderEffect() }
}

internal const val LIQUID_SHADER = """
    uniform shader content;
    uniform float2 resolution;
    uniform float strength;
    half4 main(float2 position) {
        float2 uv = position / resolution;
        float2 delta = uv - float2(0.5, 0.5);
        float edge = smoothstep(0.30, 0.5, max(abs(delta.x), abs(delta.y)));
        float2 samplePoint = clamp(position - delta * edge * strength, float2(0.0), resolution - float2(1.0));
        return content.eval(samplePoint);
    }
"""
