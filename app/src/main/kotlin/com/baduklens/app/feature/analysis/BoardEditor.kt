package com.baduklens.app.feature.analysis

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone

/** Placing and removing stones by hand, without the rules of the game (no captures, no ko). */
internal object BoardEditor {

    /**
     * What [position] looks like after a tap on [point] with [tool]:
     * the colour tools put a stone down - or take it away again if that very stone is already there.
     */
    fun apply(position: Position, point: Point, tool: EditTool): Position {
        val wanted = when (tool) {
            EditTool.BLACK -> Stone.BLACK
            EditTool.WHITE -> Stone.WHITE
            EditTool.ERASE -> null
        }
        val stone = wanted.takeIf { it != position.board[point] }
        return Position(position.board.with(point, stone), position.toPlay)
    }
}
