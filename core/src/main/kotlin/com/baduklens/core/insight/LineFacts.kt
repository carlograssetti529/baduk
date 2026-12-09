package com.baduklens.core.insight

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/** What happens to stones while a line of play (for example the engine's expected continuation) is played out. */
data class LineFacts(
    /** How many moves of the line could be played. The line is cut short at a move the rules do not allow. */
    val movesPlayed: Int,
    /** How many stones the side that makes the first move of the line captures. */
    val capturedByFirst: Int,
    /** How many stones the other side captures. */
    val capturedBySecond: Int,
)

/** Finds the [LineFacts] of a line of play. */
object LineFactsFinder {

    /** Plays [line] from [start]; the side to move in [start] makes the first move, `null` is a pass. */
    fun of(start: Position, line: List<Point?>): LineFacts {
        var position = start
        val captured = IntArray(2) // [0] by the first player, [1] by the second
        var played = 0
        for (move in line) {
            if (move == null) {
                position = GoRules.pass(position)
            } else {
                val outcome = GoRules.play(position, move) as? MoveOutcome.Played ?: break
                captured[played % 2] += outcome.captured.size
                position = outcome.position
            }
            played++
        }
        return LineFacts(played, captured[0], captured[1])
    }
}
