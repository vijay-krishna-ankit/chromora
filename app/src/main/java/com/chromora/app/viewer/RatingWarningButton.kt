package com.chromora.app.viewer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.chromora.app.R
import com.chromora.app.data.Purity

@Composable
internal fun RatingWarningButton(purity: Purity, animate: Boolean, onClick: () -> Unit) {
    val unknown = purity == Purity.UNKNOWN
    val scale = if (unknown && animate) {
        val transition = rememberInfiniteTransition(label = "rating warning")
        val pulse by transition.animateFloat(0.85f, 1.12f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "rating pulse")
        pulse
    } else 1f
    IconButton(onClick = onClick) {
        Icon(painterResource(if (unknown) R.drawable.ic_error else R.drawable.ic_content_rating),
            contentDescription = if (unknown) "Review image rating" else "Change image rating",
            tint = if (unknown) Color(0xFFFFCA4B) else Color(0xFFBFC1CA),
            modifier = Modifier.size(23.dp).graphicsLayer { scaleX = scale; scaleY = scale })
    }
}
