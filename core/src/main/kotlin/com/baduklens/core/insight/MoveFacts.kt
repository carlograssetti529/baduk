package com.baduklens.core.insight

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome
import com.baduklens.core.rules.StoneGroup
import com.baduklens.core.rules.groupAt
import com.baduklens.core.rules.neighboursOf

/**
 * What a move does on the board the moment it is played. All of it follows from the rules alone,
 * so every entry is a fact and not an opinion of the engine.
 */
data class MoveFacts(
    /** The opponent's stones that the move takes off the board. */
    val captured: List<Point>,
    /** `true` if the capture started a ko: the opponent may not take back at once. */
    val startsKo: Boolean,
    /** The opponent's stones that the move leaves with a single liberty: they can be captured next. */
    val inAtari: List<Point>,
    /** The mover's stones that could be captured before the move and have more than one liberty after it. */
    val rescued: List<Point>,
    /** How many of the mover's groups the move joins into one: 0, or 2 and more. */
    val groupsJoined: Int,
    /** How many of the opponent's groups could have joined at this point: 0, or 2 and more. */
    val groupsKeptApart: Int,
    /** The liberties of the new stone's group. With 1 the opponent can capture it at once. */
    val liberties: Int,
)

/** Finds the [MoveFacts] of a move. */
object MoveFactsFinder {

    /** The facts about the side to move playing at [move]; `null` if the rules do not allow that move. */
    fun of(position: Position, move: Point): MoveFacts? {
        val played = GoRules.play(position, move) as? MoveOutcome.Played ?: return null
        val mover = position.toPlay
        val after = played.position.board

        // A group that touched the empty point had it as a liberty. So an own group with one liberty
        // was about to be captured there, and an opponent's group with one liberty left has just lost one.
        val ownBefore = groupsNextTo(position.board, move, mover)
        val theirsAfter = groupsNextTo(after, move, mover.opponent)
        val newGroup = groupAt(after, move)
        val isSafeNow = newGroup.liberties.size > 1
        return MoveFacts(
            captured = played.captured,
            startsKo = played.position.koPoint != null,
            inAtari = theirsAfter.filter { it.liberties.size == 1 }.flatMap { it.stones },
            rescued = if (isSafeNow) ownBefore.filter { it.liberties.size == 1 }.flatMap { it.stones } else emptyList(),
            groupsJoined = ownBefore.size.takeIf { it >= 2 } ?: 0,
            groupsKeptApart = theirsAfter.size.takeIf { it >= 2 } ?: 0,
            liberties = newGroup.liberties.size,
        )
    }

    /** The separate groups of [colour] that touch [point]. */
    private fun groupsNextTo(board: Board, point: Point, colour: Stone): List<StoneGroup> {
        val groups = ArrayList<StoneGroup>()
        for (neighbour in neighboursOf(board, point)) {
            if (board[neighbour] != colour) continue
            if (groups.any { neighbour in it.stones }) continue // the same group touches the point twice
            groups.add(groupAt(board, neighbour))
        }
        return groups
    }
}
