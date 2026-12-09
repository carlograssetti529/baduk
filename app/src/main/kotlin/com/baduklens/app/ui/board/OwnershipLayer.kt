package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import kotlin.math.abs

/** Below this certainty a point is left unshaded: it could still go either way. */
private const val MIN_CERTAINTY = 0.15f

/** A stone counts as "probably dead" when the other side owns its point this surely. */
private const val DEAD_STONE_CERTAINTY = 0.5f

/**
 * Territory shading under the stones: a dark square where Black is expected to end up owning
 * the point, a light one for White. The surer the engine is, the stronger the square.
 */
internal fun DrawScope.drawOwnership(geometry: BoardGeometry, board: Board, ownership: List<Float>) {
    forEachOwnedPoint(board, ownership) { point, value ->
        if (board[point] == null && abs(value) >= MIN_CERTAINTY) {
            drawSquare(geometry, point, sizeInCells = 0.56f, forBlack = value > 0, alpha = abs(value) * 0.55f)
        }
    }
}

/** A small square of the owner's colour on every stone that is probably dead. Drawn over the stones. */
internal fun DrawScope.drawDeadStoneMarks(geometry: BoardGeometry, board: Board, ownership: List<Float>) {
    forEachOwnedPoint(board, ownership) { point, value ->
        val stone = board[point] ?: return@forEachOwnedPoint
        val ownedByOther = if (stone == Stone.BLACK) value <= -DEAD_STONE_CERTAINTY else value >= DEAD_STONE_CERTAINTY
        if (ownedByOther) drawSquare(geometry, point, sizeInCells = 0.3f, forBlack = value > 0, alpha = 0.9f)
    }
}

private inline fun forEachOwnedPoint(board: Board, ownership: List<Float>, action: (Point, Float) -> Unit) {
    if (ownership.size != board.size * board.size) return // not for this board
    for (y in 0 until board.size) {
        for (x in 0 until board.size) action(Point(x, y), ownership[y * board.size + x])
    }
}

private fun DrawScope.drawSquare(geometry: BoardGeometry, point: Point, sizeInCells: Float, forBlack: Boolean, alpha: Float) {
    val side = geometry.cell * sizeInCells
    val centre = geometry.centre(point)
    drawRect(
        color = if (forBlack) BoardColors.BlackArea else BoardColors.WhiteArea,
        topLeft = Offset(centre.x - side / 2f, centre.y - side / 2f),
        size = Size(side, side),
        alpha = alpha.coerceIn(0f, 1f),
    )
}
