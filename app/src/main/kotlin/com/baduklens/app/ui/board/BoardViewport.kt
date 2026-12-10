package com.baduklens.app.ui.board

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point

/**
 * How a board is fitted into a square picture [side] pixels wide: the whole board, or - with a
 * [window] - only a part of it, drawn larger. One place decides it for the drawing and for the taps.
 *
 * With a window the whole board is still drawn, only larger and moved so that the window fills the
 * picture. Whoever draws it has to cut off what is outside the picture (`Modifier.clip`).
 */
internal class BoardViewport(boardSize: Int, side: Float, showCoordinates: Boolean, private val window: BoardWindow?) {

    /** The letters and numbers around the board are drawn only when all of it is shown. */
    val showCoordinates: Boolean = showCoordinates && window == null

    /** Where things are on the (possibly enlarged) board. */
    val geometry: BoardGeometry =
        if (window == null) BoardGeometry(boardSize, side, showCoordinates) else BoardGeometry.zoomedTo(boardSize, window.lines, side)

    /** How far the board is moved to the left and up, so that the window starts at the picture's corner. */
    val left: Float = (window?.left ?: 0) * geometry.cell
    val top: Float = (window?.top ?: 0) * geometry.cell

    /** The point at a touch on the picture; `null` outside the grid and outside the part that is shown. */
    fun pointAt(x: Float, y: Float): Point? =
        geometry.pointAt(x + left, y + top)?.takeIf { window == null || it in window }
}

/** Draws the board, or the part of it that [viewport] shows, with all its layers. */
internal fun DrawScope.drawBoard(viewport: BoardViewport, board: Board, decorations: BoardDecorations, measurer: TextMeasurer) {
    translate(left = -viewport.left, top = -viewport.top) {
        drawBoard(viewport.geometry, board, decorations.copy(showCoordinates = viewport.showCoordinates), measurer)
    }
}
