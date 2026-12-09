package com.baduklens.app.ui.board

import com.baduklens.core.model.Point

/**
 * A square part of the board, for a picture that shows only where the action is:
 * [lines] lines wide and high, with its top-left point at column [left] and row [top].
 */
data class BoardWindow(val left: Int, val top: Int, val lines: Int) {

    operator fun contains(point: Point): Boolean =
        point.x in left until left + lines && point.y in top until top + lines

    companion object {
        /** A smaller window shows too little of the surroundings to be understood. */
        const val MIN_LINES = 9

        /** Lines of board kept free around the points. */
        private const val BORDER = 2

        /** A window that would stop this close to an edge of the board is widened: the edge matters in Go. */
        private const val EDGE_PULL = 2

        fun whole(boardSize: Int) = BoardWindow(0, 0, boardSize)

        /** The smallest sensible window that shows all of [points]; the whole board if they are far apart. */
        fun around(points: Collection<Point>, boardSize: Int): BoardWindow {
            if (points.isEmpty()) return whole(boardSize)
            val minX = points.minOf { it.x }
            val maxX = points.maxOf { it.x }
            val minY = points.minOf { it.y }
            val maxY = points.maxOf { it.y }

            var lines = maxOf(maxX - minX, maxY - minY) + 1 + 2 * BORDER
            lines = maxOf(lines, MIN_LINES)
            while (lines < boardSize) {
                val left = startOf(minX, maxX, lines, boardSize)
                val top = startOf(minY, maxY, lines, boardSize)
                if (!stopsShortOfEdge(left, lines, boardSize) && !stopsShortOfEdge(top, lines, boardSize)) {
                    return BoardWindow(left, top, lines)
                }
                lines++
            }
            return whole(boardSize)
        }

        /** Where a window of [lines] lines starts so that [min]..[max] sit in its middle without it leaving the board. */
        private fun startOf(min: Int, max: Int, lines: Int, boardSize: Int): Int =
            ((min + max + 1 - lines) / 2).coerceIn(0, boardSize - lines)

        private fun stopsShortOfEdge(start: Int, lines: Int, boardSize: Int): Boolean =
            start in 1..EDGE_PULL || boardSize - (start + lines) in 1..EDGE_PULL
    }
}
