package com.baduklens.core.sgf

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.stoneFromLetter
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/**
 * Puts the stones and moves of an SGF file on a board, one node after the other.
 *
 * It understands AB / AW (add black / white stones), AE (take stones away), B / W (a move) and
 * PL (the player to move). Everything else in a node is ignored.
 */
internal class SgfReplay(boardSize: Int) {
    private var position = Position.empty(boardSize)
    private var lastMover: Stone? = null
    private var playerNamedByFile: Stone? = null

    /** Applies one node: first the stones it sets up, then its move. */
    fun apply(node: SgfNode) {
        setUpStones(node)
        val namedPlayer = node.value("PL")?.let { stoneFromLetter(it) }
        if (namedPlayer != null) playerNamedByFile = namedPlayer
        node.values("B").forEach { playMove(Stone.BLACK, it) }
        node.values("W").forEach { playMove(Stone.WHITE, it) }
    }

    /**
     * The position after all nodes applied so far. The player to move is the opponent of whoever
     * moved last. If nobody moved it is the player the file names with PL, and Black otherwise.
     */
    fun result(): Position {
        val toPlay = lastMover?.opponent ?: playerNamedByFile ?: Stone.BLACK
        return position.copy(toPlay = toPlay)
    }

    private fun setUpStones(node: SgfNode) {
        var board = position.board
        board = withStones(board, node.values("AE"), null)
        board = withStones(board, node.values("AB"), Stone.BLACK)
        board = withStones(board, node.values("AW"), Stone.WHITE)
        // A ko ban only holds right after the capture; stones set up by hand end it.
        if (board != position.board) position = position.copy(board = board, koPoint = null)
    }

    /** [board] with [stone] (`null` = no stone) on all points named by [values]. Points outside the board are skipped. */
    private fun withStones(board: Board, values: List<String>, stone: Stone?): Board {
        var result = board
        for (point in values.flatMap { pointsFromSgf(it) }) {
            if (result.isOnBoard(point)) result = result.with(point, stone)
        }
        return result
    }

    private fun playMove(colour: Stone, value: String) {
        // The file names the colour of every move. When one side moves twice in a row
        // (handicap stones written as moves, for example) a ko ban no longer applies.
        val turn = if (position.toPlay == colour) position else position.copy(toPlay = colour, koPoint = null)
        // An empty value is a pass. So is a point outside the board: old files write a pass as "tt",
        // which lies just outside a 19x19 board.
        val point = pointFromSgf(value)?.takeIf { turn.board.isOnBoard(it) }
        position = if (point == null) GoRules.pass(turn) else playOrPlace(turn, point)
        lastMover = colour
    }

    /**
     * Plays [point] by the rules. Real files contain moves that the rules reject; such a move must
     * not stop the reading, so its stone is put on the board all the same.
     */
    private fun playOrPlace(turn: Position, point: Point): Position {
        val byTheRules = GoRules.play(turn, point)
        if (byTheRules is MoveOutcome.Played) return byTheRules.position

        // A forbidden ko capture still captures a stone: play it without the ko ban.
        val withoutKoBan = GoRules.play(turn.copy(koPoint = null), point)
        if (withoutKoBan is MoveOutcome.Played) return withoutKoBan.position

        // An occupied point or a suicide: the stone simply goes on the board and nothing is captured.
        return Position(turn.board.with(point, turn.toPlay), turn.toPlay.opponent)
    }
}
