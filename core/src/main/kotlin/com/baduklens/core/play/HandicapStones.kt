package com.baduklens.core.play

import com.baduklens.core.model.Point

/**
 * Where handicap stones stand: on the marked points of the board ("star points"), in the order
 * players have used for centuries - two opposite corners first, the centre for an odd number.
 */
object HandicapStones {

    /** The points of [count] handicap stones on a board of [size] lines. Fewer than two stones are none. */
    fun of(size: Int, count: Int): List<Point> {
        if (count < 2) return emptyList()
        val near = if (size >= 13) 3 else 2
        val far = size - 1 - near
        val middle = size / 2

        val topRight = Point(far, near)
        val bottomLeft = Point(near, far)
        val bottomRight = Point(far, far)
        val topLeft = Point(near, near)
        val left = Point(near, middle)
        val right = Point(far, middle)
        val top = Point(middle, near)
        val bottom = Point(middle, far)
        val centre = Point(middle, middle)

        val corners = listOf(topRight, bottomLeft, bottomRight, topLeft)
        return when (count) {
            2, 3, 4 -> corners.take(count)
            5 -> corners + centre
            6 -> corners + left + right
            7 -> corners + left + right + centre
            8 -> corners + left + right + top + bottom
            else -> corners + left + right + top + bottom + centre
        }
    }
}
