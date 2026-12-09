package com.baduklens.app.feature.analysis

import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/** Finds the stones that a previewed line of play takes off the board, so that the board can draw them faintly. */
internal object CapturedStones {

    /**
     * The stones of [board] that are captured while [line] is played, stone by stone.
     * Numbered stones that are captured later in the line are not included: they stay in the
     * picture, as in a Go book. Stops quietly at a move the rules do not allow.
     */
    fun during(line: List<VariationStone>, board: Board): Set<Point> {
        val captured = LinkedHashSet<Point>()
        var current = board
        for (step in line) {
            val outcome = GoRules.play(Position(current, step.stone), step.point) as? MoveOutcome.Played ?: break
            outcome.captured.filterTo(captured) { board[it] != null }
            current = outcome.position.board
        }
        return captured
    }
}
