package com.chromora.app

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Small, system-respecting haptics for deliberate UI actions. */
internal class ChromoraHaptics(private val view: View) {
    fun click() { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
    fun selection() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun longPress() { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
}

@Composable
internal fun rememberChromoraHaptics(): ChromoraHaptics {
    val view = LocalView.current
    return remember(view) { ChromoraHaptics(view) }
}
