package com.chromora.app.privacy

import android.os.Build
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import kotlin.math.ceil
import kotlin.math.floor

// Samsung has not published these methods. Keep this separate from the image concealment policy:
// successful reflection does not prove that the display actually applied the requested protection.
private class PrivacyDisplayController(private val view: View) {
    private val regions = mutableMapOf<Any, Rect>()
    private val methods = runCatching {
        Triple(View::class.java.getMethod("semSetPrivacyDisplayView"),
            View::class.java.getMethod("semSetPrivacyDisplayViewPosition", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType),
            View::class.java.getMethod("semDisablePrivacyDisplayView"))
    }.getOrNull()
    private var active = false

    fun update(key: Any, rect: Rect) {
        if (rect.width <= 0 || rect.height <= 0) regions.remove(key) else regions[key] = rect
        applyRegions()
    }

    fun remove(key: Any) { regions.remove(key); applyRegions() }
    fun close() { regions.clear(); disable() }

    private fun disable() {
        if (active) runCatching { methods?.third?.invoke(view) }
        active = false
    }

    private fun applyRegions() {
        val api = methods ?: return
        val area = enclosingPrivacyRegion(regions.values) ?: run { disable(); return }
        if (!view.isAttachedToWindow || view.width == 0 || view.height == 0) { disable(); return }
        val origin = IntArray(2).also { view.getLocationInWindow(it) }
        runCatching {
            if (!active) { api.first.invoke(view); active = true }
            api.second.invoke(view, floor(area.left - origin[0]).toInt(), floor(area.top - origin[1]).toInt(),
                ceil(area.right - origin[0]).toInt(), ceil(area.bottom - origin[1]).toInt())
        }.onFailure { disable() }
    }
}

internal fun enclosingPrivacyRegion(regions: Collection<Rect>): Rect? = regions.reduceOrNull { a, b ->
    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
}

private val LocalPrivacyDisplay = staticCompositionLocalOf<PrivacyDisplayController?> { null }

@Composable
fun PrivacyDisplayProvider(enabled: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    val supported = enabled && Build.VERSION.SDK_INT >= 36 && Build.MANUFACTURER.equals("samsung", true) &&
        Build.MODEL.startsWith("SM-S948", ignoreCase = true)
    val controller = remember(view, supported) { if (supported) PrivacyDisplayController(view) else null }
    DisposableEffect(controller) { onDispose { controller?.close() } }
    CompositionLocalProvider(LocalPrivacyDisplay provides controller, content = content)
}

@Composable
internal fun privacyDisplayRegion(protect: Boolean): Modifier {
    val controller = LocalPrivacyDisplay.current
    val key = remember { Any() }
    DisposableEffect(controller, protect) { onDispose { controller?.remove(key) } }
    return if (protect && controller != null) Modifier.onGloballyPositioned {
        controller.update(key, it.boundsInWindow())
    } else Modifier
}
