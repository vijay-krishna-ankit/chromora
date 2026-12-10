package com.chromora.app.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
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
    onLongClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val presentation = MediaPolicy.presentation(purity, allowed, options, viewer)
    SideEffect { onVisibilityChanged?.invoke(presentation == MediaPresentation.VISIBLE) }
    val interaction = if ((onOpen != null || onLongClick != null) && (allowed || purity == Purity.UNKNOWN))
        Modifier.combinedClickable(onClickLabel = "Open wallpaper", onClick = { onOpen?.invoke() },
            onLongClickLabel = if (onLongClick != null) "Add to Liked" else null, onLongClick = onLongClick) else Modifier
    val displayModifier = privacyDisplayRegion(purity != Purity.SFW && presentation != MediaPresentation.HIDDEN)
    Box(Modifier.fillMaxSize().then(displayModifier).then(interaction)) {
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
