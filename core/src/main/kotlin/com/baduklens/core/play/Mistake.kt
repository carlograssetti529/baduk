package com.baduklens.core.play

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position

/**
 * A move of the learner in one of their own games that lost points, with the moves the engine
 * plays instead. The game's review shows it, and the daily training asks it again as an exercise:
 * "where is the better move?"
 */
data class Mistake(
    /** The game it is from: [TeachingGame.id]. */
    val gameId: Long,
    /** The number of the learner's move in that game, counted from 1. */
    val moveNumber: Int,
    /** The board before the move; the learner is to play. */
    val position: Position,
    /** The opponent's move just before; `null` at the start of the game and after a pass. */
    val lastMove: Point?,
    /** Where the learner played; `null` if they passed. */
    val played: Point?,
    /** About how many points the move lost. */
    val lost: Double,
    /** The engine's moves, its first choice first. Every one of them is a right answer. */
    val better: List<Point>,
) {
    /** The name the mistake is known by: small letters, digits and "-". The training remembers it under this name. */
    val id: String
        get() = gameId.toString(ID_RADIX) + "-" + moveNumber

    private companion object {
        const val ID_RADIX = 36
    }
}
