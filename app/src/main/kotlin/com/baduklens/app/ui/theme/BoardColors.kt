package com.baduklens.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** The colours of the drawn Go board. A wooden board looks the same in the light and the dark theme. */
internal object BoardColors {
    val WoodLight = Color(0xFFF1CB89)
    val WoodDark = Color(0xFFD7A257)
    val Line = Color(0xFF3B2A14)
    val Label = Color(0xFF5C431F)

    val BlackStone = Color(0xFF14181A)
    val BlackStoneShine = Color(0xFF5B6468)
    val WhiteStone = Color(0xFFFDFDFB)
    val WhiteStoneShade = Color(0xFFD5D2C8)
    val WhiteStoneEdge = Color(0xFF8E8A7E)

    /** The mark on the stone that was played last. */
    val LastMove = Vermilion

    /** The triangle on a stone the text beside the board talks about (see `ui/board/StoneMarksLayer.kt`). */
    val StoneMark = Vermilion

    /** A letter on an empty point (see `ui/board/PointLettersLayer.kt`), and the patch of wood under it. */
    val Letter = Color(0xFF2B1D0C)
    val LetterPatch = Color(0xFFE5B870)

    /** The ring around a point the user should look at (see `ui/board/AttentionLayer.kt`), and its dark rim. */
    val Attention = Color(0xFFFF7A1A)
    val AttentionEdge = Color(0xCC2A1200)

    /** Territory shading. */
    val BlackArea = Color(0xFF14181A)
    val WhiteArea = Color(0xFFFFFFFF)

    /** Text on a suggestion mark. */
    val SuggestionText = Color(0xFF0B1413)

    /**
     * The colour of a suggested move: jade for a move as good as the best (1.0),
     * amber for a clearly weaker one (0.5), vermilion for a poor one (0.0).
     */
    fun suggestion(quality: Float): Color {
        val q = quality.coerceIn(0f, 1f)
        return if (q >= 0.5f) lerp(Amber, Jade, (q - 0.5f) * 2f) else lerp(Vermilion, Amber, q * 2f)
    }
}
