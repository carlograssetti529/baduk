package com.baduklens.app.ui.board

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point

/** A triangle on every stone at [points]: the way Go books mark "the stones the text is about". */
internal fun DrawScope.drawStoneMarks(geometry: BoardGeometry, board: Board, points: Set<Point>) {
    val radius = geometry.stoneRadius * 0.62f
    val halfWidth = radius * 0.866f // a triangle with three equal sides
    points.forEach { point ->
        if (board[point] == null) return@forEach
        val centre = geometry.centre(point)
        val triangle = Path().apply {
            moveTo(centre.x, centre.y - radius)
            lineTo(centre.x + halfWidth, centre.y + radius / 2f)
            lineTo(centre.x - halfWidth, centre.y + radius / 2f)
            close()
        }
        drawPath(triangle, BoardColors.StoneMark, style = Stroke(width = geometry.cell * 0.09f, join = StrokeJoin.Round))
    }
}
