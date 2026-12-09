package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import kotlin.math.abs

/** What counts as "this part of the board" in an explanation. */
internal object LocalArea {

    /** Points at most this many lines away from a move belong to its surroundings. */
    const val REACH = 4

    /** The most stones of a line of play a small picture can show clearly. */
    private const val MAX_STONES = 8

    /** How many lines apart two points are; a diagonal step counts as one. */
    fun distance(a: Point, b: Point): Int = maxOf(abs(a.x - b.x), abs(a.y - b.y))

    /** Every point of the board at most [REACH] lines away from [move]. */
    fun around(move: Point, boardSize: Int): List<Point> {
        val columns = (move.x - REACH).coerceAtLeast(0)..(move.x + REACH).coerceAtMost(boardSize - 1)
        val rows = (move.y - REACH).coerceAtLeast(0)..(move.y + REACH).coerceAtMost(boardSize - 1)
        return rows.flatMap { y -> columns.map { x -> Point(x, y) } }
    }

    /**
     * The start of [line] as numbered stones, as far as one picture can show it. It ends before
     * a pass, before a move that leaves the surroundings of the stones shown so far, and before
     * a move on a point that is in use (possible after a capture - one picture cannot show that).
     */
    fun startOf(line: List<Point?>, first: Stone, board: Board): List<VariationStone> {
        val shown = ArrayList<VariationStone>()
        for ((index, move) in line.withIndex()) {
            if (move == null || shown.size == MAX_STONES) break
            if (board[move] != null || shown.any { it.point == move }) break
            if (shown.isNotEmpty() && shown.none { distance(it.point, move) <= REACH }) break
            shown.add(VariationStone(move, if (index % 2 == 0) first else first.opponent, number = index + 1))
        }
        return shown
    }
}
