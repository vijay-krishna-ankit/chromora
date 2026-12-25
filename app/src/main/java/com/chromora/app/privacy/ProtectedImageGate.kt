package com.chromora.app.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chromora.app.data.MediaPolicy
import com.chromora.app.data.MediaPresentation
import com.chromora.app.data.PrivacyOptions
import com.chromora.app.data.Purity

/** Decides whether an image may be composed, and applies blur before drawing a protected thumbnail. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun ProtectedImageGate(purity: Purity, allowed: Boolean, options: PrivacyOptions, viewer: Boolean,
    onOpen: (() -> Unit)? = null, onVisibilityChanged: ((Boolean) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null, motionEnabled: Boolean = false, localFile: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val presentation = MediaPolicy.presentation(purity, allowed, options, viewer, localFile)
    SideEffect { onVisibilityChanged?.invoke(presentation == MediaPresentation.VISIBLE) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (motionEnabled && pressed) 0.97f else 1f,
        if (motionEnabled) spring(dampingRatio = 0.8f, stiffness = 800f) else tween(0), label = "wallpaper press")
    val interaction = if ((onOpen != null || onLongClick != null) && (allowed || purity == Purity.UNKNOWN))
        Modifier.combinedClickable(interactionSource = interactionSource, indication = null, onClickLabel = "Open wallpaper", onClick = { onOpen?.invoke() },
            onLongClickLabel = if (onLongClick != null) "Add to Liked" else null, onLongClick = onLongClick) else Modifier
    Box(Modifier.fillMaxSize().then(interaction).graphicsLayer { scaleX = scale; scaleY = scale }) {
        when (presentation) {
            MediaPresentation.HIDDEN -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = if (purity == Purity.UNKNOWN) "Unknown rating, image hidden" else "Excluded by content filters" }
                .padding(12.dp), contentAlignment = Alignment.Center) {
                Text(if (purity == Purity.UNKNOWN) "Rating unknown · hidden" else "Excluded by filters", style = MaterialTheme.typography.labelMedium)
            }
            MediaPresentation.VISIBLE -> content()
            MediaPresentation.BLURRED -> {
                Box(Modifier.fillMaxSize().blur(40.dp)) { content() }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }
        }
    }
}
