package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/** How much of a captured stone is left to see: enough to know where it stood. */
private const val CAPTURED_ALPHA = 0.28f

/** All stones of [board] - those at [captured] only faintly - and a mark on the one played last. */
internal fun DrawScope.drawStones(geometry: BoardGeometry, board: Board, lastMove: Point?, captured: Set<Point> = emptySet()) {
    for (stone in Stone.entries) {
        board.points(stone).forEach { point ->
            drawStone(geometry.centre(point), geometry.stoneRadius, stone, alpha = if (point in captured) CAPTURED_ALPHA else 1f)
        }
    }
    val marked = lastMove?.takeIf { board.isOnBoard(it) }
    val markedStone = marked?.let { board[it] }
    if (marked != null && markedStone != null) {
        drawCircle(
            color = BoardColors.LastMove,
            radius = geometry.stoneRadius * 0.5f,
            center = geometry.centre(marked),
            style = Stroke(width = geometry.stoneRadius * 0.16f),
        )
    }
}

/** One stone: a soft shadow, a round body with a highlight, and for White a thin edge. */
internal fun DrawScope.drawStone(centre: Offset, radius: Float, stone: Stone, alpha: Float = 1f) {
    drawCircle(Color.Black.copy(alpha = 0.22f * alpha), radius, centre + Offset(radius * 0.05f, radius * 0.1f))

    val light = centre - Offset(radius * 0.35f, radius * 0.4f)
    val body = if (stone == Stone.BLACK) {
        Brush.radialGradient(listOf(BoardColors.BlackStoneShine, BoardColors.BlackStone), light, radius * 1.1f)
    } else {
        Brush.radialGradient(listOf(BoardColors.WhiteStone, BoardColors.WhiteStoneShade), light, radius * 1.6f)
    }
    drawCircle(body, radius, centre, alpha)
    if (stone == Stone.WHITE) {
        drawCircle(BoardColors.WhiteStoneEdge, radius, centre, alpha * 0.7f, Stroke(width = radius * 0.05f))
    }
}
