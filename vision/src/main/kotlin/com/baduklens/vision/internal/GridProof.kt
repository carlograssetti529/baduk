package com.baduklens.vision.internal

import com.baduklens.core.model.Board

/**
 * Decides whether a grid can be believed that the recogniser itself gave up on.
 *
 * The recogniser fits a grid and then drops it in two cases: when it is not sure of the board size,
 * and when stones seem to lie on lines beyond the grid. Often that grid is the right one all the
 * same - or it sits a line beside the board, which [GridRepair] puts right. So the app looks at the
 * lines of the picture itself and believes the grid only if all of this holds:
 *  - it lies inside the picture,
 *  - nearly all of its lines are seen ([SeenLines]),
 *  - hardly any line is seen halfway between them - the board would have twice as many lines,
 *  - for a grid of less than 19 lines: no line is seen one cell outside it - the board would be bigger.
 *
 * (A grid one line BESIDE the board is not a matter for this check: [GridSlide] has compared it
 * with its neighbours.) The numbers behind the limits are in vision/README.md.
 */
internal object GridProof {

    /** Of the lines that could lie halfway between the grid's lines, at most this share may be seen. */
    private const val FEW = 0.25

    /** [corners]: x0, y0, ... x3, y3 of the grid in [image], after [GridRepair]. */
    fun holds(image: BgrImage, corners: List<Double>, boardSize: Int): Boolean {
        val picture = GreyPicture.blurredFrom(image)
        val grid = corners.toDoubleArray()
        if (!GridGrow.isInside(grid, picture)) return false

        val lines = LineFit(picture, boardSize).lines(grid)
        val clearLine = SeenLines.clearPieceOf(lines)
        if (clearLine < GridRepair.MIN_LINE_CONTRAST) return false // no lines are seen at all
        val seen = SeenLines(picture, clearLine)
        return lines.count(seen::isSeen) >= GridGrow.MOST_LINES * lines.size &&
            seen.countBetween(grid, boardSize) <= FEW * 2 * (boardSize - 1) &&
            (boardSize >= Board.MAX_SIZE || seen.countNextTo(grid, boardSize) == 0)
    }
}
