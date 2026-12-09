package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import com.baduklens.core.model.Point
import kotlin.math.roundToInt

/**
 * Where things are on a drawn board. All lengths are in pixels of a square drawing area
 * [side] pixels wide; (0, 0) is its top-left corner.
 */
internal class BoardGeometry(val boardSize: Int, val side: Float, showCoordinates: Boolean) {

    /** The space between the board's edge and its outer lines, measured in cells. */
    private val marginCells = if (showCoordinates) MARGIN_WITH_LABELS else MARGIN_PLAIN

    /** The distance between two neighbouring lines. */
    val cell: Float = side / (boardSize - 1 + 2 * marginCells)

    /** The distance from the edge of the drawing area to the first line. */
    val margin: Float = cell * marginCells

    val stoneRadius: Float = cell * STONE_RADIUS

    /** The middle of the label strip outside the grid, measured from the edge of the drawing area. */
    val labelCentre: Float = margin - cell * LABEL_DISTANCE

    fun x(column: Int): Float = margin + column * cell

    fun y(row: Int): Float = margin + row * cell

    fun centre(point: Point): Offset = Offset(x(point.x), y(point.y))

    /** The point of the board nearest to a touch at ([x], [y]); `null` if the touch is outside the grid. */
    fun pointAt(x: Float, y: Float): Point? {
        val column = ((x - margin) / cell).roundToInt()
        val row = ((y - margin) / cell).roundToInt()
        return if (column in 0 until boardSize && row in 0 until boardSize) Point(column, row) else null
    }

    companion object {
        private const val MARGIN_WITH_LABELS = 1.2f
        private const val MARGIN_PLAIN = 0.75f
        private const val STONE_RADIUS = 0.48f
        private const val LABEL_DISTANCE = 0.78f

        /**
         * A whole board, drawn so large that [lines] of its lines (and the usual margin around them)
         * fill a picture [pictureSide] pixels wide. Used to show a part of the board (BoardDiagram).
         */
        fun zoomedTo(boardSize: Int, lines: Int, pictureSide: Float): BoardGeometry {
            val cell = pictureSide / (lines - 1 + 2 * MARGIN_PLAIN)
            return BoardGeometry(boardSize, cell * (boardSize - 1 + 2 * MARGIN_PLAIN), showCoordinates = false)
        }
    }
}
