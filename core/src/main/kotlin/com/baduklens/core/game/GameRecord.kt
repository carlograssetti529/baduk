package com.baduklens.core.game

import com.baduklens.core.analysis.PositionHistory
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/**
 * A starting position and the moves played from it - what the app shows on the board.
 * Moves can be played and taken back, and the engine can be told how the position came about.
 *
 * Immutable: every change returns a new record.
 */
class GameRecord private constructor(
    /** The position before the first move, for example a board read from a photo. */
    val start: Position,
    /** The moves played since [start], in order. `null` is a pass. */
    val moves: List<Point?>,
    /** The position after all [moves]. */
    val current: Position,
) {
    /** The point of the most recent move; `null` at the start and after a pass. */
    val lastMove: Point?
        get() = moves.lastOrNull()

    val canUndo: Boolean
        get() = moves.isNotEmpty()

    /** Plays a stone for the side to move. Returns `null` if the rules do not allow it. */
    fun play(point: Point): GameRecord? =
        when (val outcome = GoRules.play(current, point)) {
            is MoveOutcome.Played -> GameRecord(start, moves + point, outcome.position)
            is MoveOutcome.Rejected -> null
        }

    /** The side to move passes. */
    fun pass(): GameRecord = GameRecord(start, moves + null, GoRules.pass(current))

    /** Takes back the last move. Does nothing at the start. */
    fun undo(): GameRecord = if (canUndo) replay(start, moves.dropLast(1)) else this

    /** How [current] came about, in the form the engine wants. */
    fun history(): PositionHistory = PositionHistory(start, moves)

    override fun equals(other: Any?): Boolean =
        other is GameRecord && start == other.start && moves == other.moves

    override fun hashCode(): Int = 31 * start.hashCode() + moves.hashCode()

    override fun toString(): String = "GameRecord(${moves.size} moves from $start)"

    companion object {
        /** A record with no moves yet. */
        fun startingFrom(position: Position): GameRecord = GameRecord(position, emptyList(), position)

        /**
         * Plays [moves] one after another from [start].
         * @throws IllegalArgumentException if one of the moves is not allowed.
         */
        fun replay(start: Position, moves: List<Point?>): GameRecord =
            moves.fold(startingFrom(start)) { record, move ->
                if (move == null) record.pass()
                else requireNotNull(record.play(move)) { "Move $move is not allowed after ${record.moves.size} moves" }
            }
    }
}
