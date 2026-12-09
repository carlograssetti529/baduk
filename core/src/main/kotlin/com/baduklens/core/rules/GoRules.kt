package com.baduklens.core.rules

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone

/** Why a move cannot be played. */
enum class IllegalMove {
    OFF_BOARD,
    OCCUPIED,
    /** The stone would have no liberties and would capture nothing. */
    SUICIDE,
    /** The move would immediately retake a ko. */
    KO,
}

/** What happened when a move was tried. */
sealed interface MoveOutcome {
    /** The move was played. [position] is the new position (the other player is to move). */
    data class Played(val position: Position, val captured: List<Point>) : MoveOutcome

    data class Rejected(val reason: IllegalMove) : MoveOutcome
}

/**
 * The rules of Go needed to play moves on the board: captures, no suicide, simple ko.
 * (Scoring is left to the engine.)
 *
 * CONTRACT - the signatures below are fixed; other modules are written against them.
 */
object GoRules {

    /** Plays a stone of the side to move at [point]. */
    fun play(position: Position, point: Point): MoveOutcome {
        val board = position.board
        if (!board.isOnBoard(point)) return MoveOutcome.Rejected(IllegalMove.OFF_BOARD)
        if (board[point] != null) return MoveOutcome.Rejected(IllegalMove.OCCUPIED)
        if (point == position.koPoint) return MoveOutcome.Rejected(IllegalMove.KO)

        val mover = position.toPlay
        val withStone = board.with(point, mover)
        val captured = capturedBy(withStone, point, mover)
        val afterCapture = withStone.without(captured)
        val ownGroup = groupAt(afterCapture, point)
        if (ownGroup.liberties.isEmpty()) return MoveOutcome.Rejected(IllegalMove.SUICIDE)

        val newPosition = Position(afterCapture, mover.opponent, koPointAfter(ownGroup, captured))
        return MoveOutcome.Played(newPosition, captured)
    }

    /** The side to move passes: same stones, other player to move, no ko. */
    fun pass(position: Position): Position = Position(position.board, position.toPlay.opponent, koPoint = null)

    /** `true` if [play] would accept [point]. */
    fun isLegal(position: Position, point: Point): Boolean = play(position, point) is MoveOutcome.Played

    /**
     * The opponent's stones that the stone just played at [played] captures. Only groups next to
     * that stone can have lost their last liberty, so only those are looked at.
     */
    private fun capturedBy(board: Board, played: Point, mover: Stone): List<Point> {
        val captured = LinkedHashSet<Point>()
        for (neighbour in neighboursOf(board, played)) {
            if (board[neighbour] != mover.opponent) continue
            if (neighbour in captured) continue // the same group touches the new stone from two sides
            val group = groupAt(board, neighbour)
            if (group.liberties.isEmpty()) captured.addAll(group.stones)
        }
        return captured.toList()
    }

    /**
     * The point the opponent may not play next because of the ko rule, or `null`.
     *
     * It is a ko when the move took exactly one stone and the stone that took it stands alone with
     * exactly one liberty. That liberty is the point of the captured stone: playing there at once
     * would take the single stone back and repeat the position.
     */
    private fun koPointAfter(playedGroup: StoneGroup, captured: List<Point>): Point? {
        val isKo = captured.size == 1 && playedGroup.stones.size == 1 && playedGroup.liberties.size == 1
        return if (isKo) captured.single() else null
    }
}
