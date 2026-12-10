package com.baduklens.core.play

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.sgf.pointFromSgf
import com.baduklens.core.sgf.sgfTextOf

/**
 * How points and moves are written in the saved game and in the saved mistakes: a point as SGF
 * writes it ("pd": two small letters, column and row from the top-left), a pass as "pass", and
 * "nothing" as "-".
 */
internal object PlayText {
    const val PASS = "pass"
    const val NONE = "-"

    /** A move: a point, or "pass". */
    fun move(point: Point?): String = point?.let(::sgfTextOf) ?: PASS

    /** A point that may be missing: a point, or "-". */
    fun maybe(point: Point?): String = point?.let(::sgfTextOf) ?: NONE

    /** Points one after the other without anything between them; "-" for none. */
    fun points(points: List<Point>): String = if (points.isEmpty()) NONE else points.joinToString("", transform = ::sgfTextOf)

    /** The point written as [text], if it is a point of a board of [size] lines. */
    fun point(text: String, size: Int): Point? = pointFromSgf(text)?.takeIf { it.x in 0 until size && it.y in 0 until size }

    /** The points written by [points]; `null` if the text is not a list of points of the board. */
    fun points(text: String, size: Int): List<Point>? {
        if (text == NONE) return emptyList()
        if (text.length % 2 != 0) return null
        return text.chunked(2).map { point(it, size) ?: return null }
    }

    /** A board with the stones of the two lists; `null` if a list cannot be read or the two overlap. */
    fun board(size: Int, black: String, white: String): Board? {
        if (size !in Board.MIN_SIZE..Board.MAX_SIZE) return null
        val blacks = points(black, size) ?: return null
        val whites = points(white, size) ?: return null
        if (blacks.any { it in whites }) return null
        val withBlack = blacks.fold(Board.empty(size)) { board, point -> board.with(point, Stone.BLACK) }
        return whites.fold(withBlack) { board, point -> board.with(point, Stone.WHITE) }
    }
}
