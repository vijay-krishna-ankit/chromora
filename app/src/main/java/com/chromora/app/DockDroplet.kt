package com.chromora.app

import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import com.chromora.app.settings.colorContrast

/** The selected icon is drawn separately over this clipped, opaque surface. */
@Composable
internal fun DockDropletSurface(color: Color, content: Color, motionX: Float, motionY: Float,
    modifier: Modifier = Modifier, useRuntimeShader: Boolean = true) {
    val light = remember(color, content) { contrastSafeMix(color, Color.White, content) }
    val dark = remember(color, content) { contrastSafeMix(color, Color.Black, content) }
    val shader = remember(useRuntimeShader) {
        if (useRuntimeShader && Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(DROPLET_SHADER) }.getOrNull() else null
    }
    val paint = remember { Paint() }
    Canvas(modifier) {
        val rendered = if (Build.VERSION.SDK_INT >= 33 && shader != null) runCatching {
            fun uniformColor(name: String, value: Color) {
                val rgb = value.convert(ColorSpaces.Srgb)
                shader.setFloatUniform(name, rgb.red, rgb.green, rgb.blue)
            }
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("motion", motionX, motionY)
            uniformColor("baseColor", color)
            uniformColor("lightColor", light)
            uniformColor("darkColor", dark)
            paint.shader = shader
            drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
        }.isSuccess else false
        if (!rendered) {
            // Concentric lighting gives the API 31/32 fallback a rounded body too.
            drawRect(brush = Brush.radialGradient(
                0f to light, 0.42f to color, 1f to dark,
                center = Offset(size.width * 0.34f, size.height * 0.27f),
                radius = maxOf(size.width, size.height) * 0.86f
            ))
            val center = Offset(size.width * (0.25f + motionX * 0.30f), size.height * (0.065f + motionY * 0.06f))
            drawOval(color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(center.x - size.height * 0.11f, center.y),
                size = androidx.compose.ui.geometry.Size(size.height * 0.22f, size.height * 0.055f))
        }
    }
}

private fun contrastSafeMix(base: Color, destination: Color, content: Color): Color =
    listOf(0.32f, 0.24f, 0.16f, 0.08f, 0f)
        .map { lerp(base, destination, it) }
        .firstOrNull { colorContrast(it, content) >= 4.5f } ?: base

// A rounded capsule is treated as a hemisphere in cross-section. Surface normals
// determine its shading; the irregular light reflection is kept above the icon.
internal const val DROPLET_SHADER = """
    uniform float2 resolution;
    uniform float2 motion;
    uniform half3 baseColor;
    uniform half3 lightColor;
    uniform half3 darkColor;
    half4 main(float2 p) {
        float radius = resolution.y * 0.5;
        float2 q = (p - resolution * 0.5) / radius;
        float halfBody = max((resolution.x - resolution.y) / (2.0 * radius), 0.0);
        q.x -= clamp(q.x, -halfBody, halfBody);
        float d = min(length(q), 0.999);
        float z = sqrt(max(1.0 - d * d, 0.001));
        float3 normal = normalize(float3(q.x + (motion.x - 0.5) * z * 0.20, -q.y + (motion.y - 0.5) * z * 0.16, z));
        float3 lightDir = normalize(float3(-0.65 + motion.x * 0.95, 0.48 + motion.y * 0.50, 1.0));
        float diffuse = max(dot(normal, lightDir), 0.0);
        float rim = smoothstep(0.28, 1.0, d);
        half3 color = mix(baseColor, darkColor, half(rim * 0.7));
        color = mix(color, lightColor, half(max(diffuse - 0.65, 0.0) * rim * 1.4));
        float2 uv = p / resolution;
        float3 reflected = normalize(lightDir + float3(0.0, 0.0, 1.0));
        float glintX = (q.x - (motion.x - 0.5) * 0.65) * 4.5;
        float glintY = (uv.y - (0.09 + motion.y * 0.045)) * 19.0;
        float gleam = exp(-(glintX * glintX + glintY * glintY))
            * (0.55 + 0.45 * max(dot(normal, reflected), 0.0))
            * (1.0 - smoothstep(0.16, 0.23, uv.y));
        float rimLight = exp(-pow((d - 0.90) * 14.0, 2.0)) * (1.0 - smoothstep(0.0, 0.22, uv.y));
        color = mix(color, half3(1.0), half(clamp(gleam * 0.78 + rimLight * 0.20, 0.0, 0.85)));
        return half4(color, 1.0);
    }
"""
