package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.notation.GtpCoordinates

/** The wooden board with its lines and star points. */
internal fun DrawScope.drawBoardSurface(geometry: BoardGeometry) {
    // The board is as large as its geometry says - larger than the picture when only a part is shown (BoardDiagram).
    drawRoundRect(
        brush = Brush.linearGradient(listOf(BoardColors.WoodLight, BoardColors.WoodDark), Offset.Zero, Offset(geometry.side, geometry.side)),
        size = Size(geometry.side, geometry.side),
        cornerRadius = CornerRadius(geometry.cell * 0.3f),
    )

    val first = geometry.x(0)
    val last = geometry.x(geometry.boardSize - 1)
    val thin = (geometry.cell * 0.035f).coerceAtLeast(1f)
    for (index in 0 until geometry.boardSize) {
        // The outer lines are a little stronger, as on a real board.
        val width = if (index == 0 || index == geometry.boardSize - 1) thin * 1.8f else thin
        val position = geometry.x(index)
        drawLine(BoardColors.Line, Offset(position, first), Offset(position, last), width)
        drawLine(BoardColors.Line, Offset(first, position), Offset(last, position), width)
    }
    StarPoints.of(geometry.boardSize).forEach { point ->
        drawCircle(BoardColors.Line, radius = geometry.cell * 0.11f, center = geometry.centre(point))
    }
}

/** The letters above and below the board and the numbers on both sides (A1 is bottom-left, there is no "I"). */
internal fun DrawScope.drawBoardLabels(geometry: BoardGeometry, measurer: TextMeasurer) {
    val height = geometry.cell * 0.42f
    val near = geometry.labelCentre
    val far = geometry.side - geometry.labelCentre
    for (index in 0 until geometry.boardSize) {
        val position = geometry.x(index)
        val letter = GtpCoordinates.columnLabel(index)
        val number = GtpCoordinates.rowLabel(index, geometry.boardSize)
        drawCentredText(measurer, letter, Offset(position, near), height, BoardColors.Label)
        drawCentredText(measurer, letter, Offset(position, far), height, BoardColors.Label)
        drawCentredText(measurer, number, Offset(near, position), height, BoardColors.Label)
        drawCentredText(measurer, number, Offset(far, position), height, BoardColors.Label)
    }
}
