package com.chromora.app.privacy

import androidx.compose.ui.graphics.Color
import com.chromora.app.data.Purity

data class RatingColors(val background: Color, val foreground: Color, val outline: Color)
fun ratingColors(purity: Purity): RatingColors = when (purity) {
    Purity.SFW -> RatingColors(Color(0xFF143F2A), Color(0xFFC4F4D0), Color(0xFF58C980))
    Purity.SKETCHY -> RatingColors(Color(0xFF503500), Color(0xFFFFDEA0), Color(0xFFFFCA4B))
    Purity.NSFW -> RatingColors(Color(0xFF5B1D28), Color(0xFFFFD9DB), Color(0xFFFF6874))
    Purity.UNKNOWN -> RatingColors(Color(0xFF393942), Color(0xFFE4E1E9), Color(0xFFB9B6C1))
}
