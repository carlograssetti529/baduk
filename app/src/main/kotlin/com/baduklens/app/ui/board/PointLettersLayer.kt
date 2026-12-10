package com.baduklens.app.ui.board

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point

/**
 * Letters on empty points, the way Go books name the points a text talks about: "a", "b" ...
 * A point with a stone on it gets no letter.
 */
internal fun DrawScope.drawPointLetters(geometry: BoardGeometry, board: Board, letters: Map<Point, String>, measurer: TextMeasurer) {
    letters.forEach { (point, letter) ->
        if (!board.isOnBoard(point) || board[point] != null) return@forEach
        val centre = geometry.centre(point)
        // A patch in the colour of the wood hides the crossing lines, so that the letter is easy to read.
        drawCircle(BoardColors.LetterPatch, geometry.cell * 0.36f, centre)
        drawCentredText(measurer, letter, centre, geometry.cell * 0.6f, BoardColors.Letter, FontWeight.Bold)
    }
}
