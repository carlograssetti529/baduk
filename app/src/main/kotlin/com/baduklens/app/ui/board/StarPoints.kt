package com.baduklens.app.ui.board

import com.baduklens.core.model.Point

/** The marked points ("hoshi") of a board: the dots that help the eye find its way. */
internal object StarPoints {

    fun of(boardSize: Int): List<Point> {
        if (boardSize < 7) return emptyList()
        val near = if (boardSize >= 13) 3 else 2
        val far = boardSize - 1 - near
        val corners = listOf(Point(near, near), Point(far, near), Point(near, far), Point(far, far))
        if (boardSize % 2 == 0) return corners

        val middle = boardSize / 2
        val centre = Point(middle, middle)
        // Large boards also mark the middle of each side.
        val sides = if (boardSize >= 15) {
            listOf(Point(middle, near), Point(near, middle), Point(far, middle), Point(middle, far))
        } else {
            emptyList()
        }
        return corners + centre + sides
    }
}
