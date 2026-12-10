package com.baduklens.core.play

import com.baduklens.core.model.Stone
import kotlin.math.abs
import kotlin.math.floor

/** How a teaching game came to its end. */
sealed interface GameEnding {
    /** Both players passed, one after the other: the game is counted. */
    data object Counted : GameEnding

    data class Resigned(val by: Stone) : GameEnding
}

/**
 * Who won a teaching game.
 *
 * @param winner `null` for a draw.
 * @param margin by how many points; `null` after a resignation.
 */
data class GameResult(val winner: Stone?, val margin: Double?) {

    companion object {
        /**
         * The result of a game that is counted. The engine names Black's lead as a number such as
         * 3.2; a real score is the komi away from a whole number of points, and this is the real
         * score nearest to what the engine says.
         */
        fun counted(blackLead: Double, komi: Double): GameResult {
            val black = floor(blackLead + komi + 0.5) - komi
            val winner = when {
                black > 0 -> Stone.BLACK
                black < 0 -> Stone.WHITE
                else -> null
            }
            return GameResult(winner, abs(black))
        }
    }
}
