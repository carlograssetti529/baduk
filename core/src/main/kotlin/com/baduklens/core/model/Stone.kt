package com.baduklens.core.model

/** The colour of a stone, or of the player whose turn it is. */
enum class Stone {
    BLACK,
    WHITE;

    val opponent: Stone
        get() = if (this == BLACK) WHITE else BLACK
}
