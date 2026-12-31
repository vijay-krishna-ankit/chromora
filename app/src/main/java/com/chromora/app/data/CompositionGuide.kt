package com.chromora.app.data

/** Stable names are stored in preferences; Off is always available in the setter. */
enum class CompositionGuide(val label: String) {
    THIRDS("Rule of thirds"), SQUARE("Square grid"), DIAGONAL("Diagonal + square"),
    GOLDEN("Golden ratio"), CENTER("Center cross"), FOUR_BY_FOUR("4 × 4 grid"),
    FIVE_BY_FIVE("5 × 5 grid"), DIAGONALS("Diagonal cross"), CIRCLES("Center circles"),
    SPIRAL("Golden spiral"), MARGINS("10% margins"), OFF("Off")
}

val allCompositionGuides: Set<String> = CompositionGuide.entries.filter { it != CompositionGuide.OFF }.map { it.name }.toSet()
