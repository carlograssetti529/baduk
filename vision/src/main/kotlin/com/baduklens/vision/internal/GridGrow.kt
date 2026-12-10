package com.baduklens.vision.internal

import com.baduklens.core.model.Board

/**
 * Checks whether the grid the recogniser found is only a PART of the board.
 *
 * On a 19 x 19 board the recogniser sometimes sees only 13 x 13 of the lines - for example in a very
 * bright photo of a screen - and reports a small board, with success. But on a real small board the
 * lines END at the edge of the grid. So if the lines of the picture go on beyond the grid, at the
 * same distances, the board is bigger.
 *
 * Every way of laying a bigger grid over the found one is tried (a 13 x 13 grid can sit in 49 places
 * of a 19 x 19 board). The best of them is slid onto the lines ([GridSlide]); then its lines are
 * counted: on a board of that size nearly all of them are seen in the picture, on a real small
 * board a third is missing. The numbers behind the limits are in vision/README.md.
 */
internal object GridGrow {

    /** The bigger grid is taken if this share of its lines is seen. */
    const val MOST_LINES = 0.85

    /** Pixels a bigger grid may reach out of the picture. */
    private const val OUTSIDE = 2.0

    /** What was decided: the grid to go on with, and whether it is a bigger one than the recogniser's. */
    class Decision(val corners: List<Double>, val boardSize: Int, val wasGrown: Boolean)

    /** [corners]: x0, y0, ... x3, y3 of the recogniser's grid in [image]. */
    fun check(image: BgrImage, corners: List<Double>, boardSize: Int): Decision {
        val unchanged = Decision(corners, boardSize, wasGrown = false)
        val biggerSizes = Board.COMMON_SIZES.filter { it > boardSize } // the biggest first
        if (biggerSizes.isEmpty()) return unchanged

        val picture = GreyPicture.blurredFrom(image)
        val foundFit = LineFit(picture, boardSize)
        val found = GridSlide.improve(foundFit, corners.toDoubleArray(), boardSize).corners
        val clearLine = SeenLines.clearPieceOf(foundFit.lines(found))
        if (clearLine < GridRepair.MIN_LINE_CONTRAST) return unchanged // no lines are seen
        val seen = SeenLines(picture, clearLine)
        if (seen.countNextTo(found, boardSize) == 0) return unchanged // the lines end here: the usual case, and quick

        for (size in biggerSizes) {
            val fit = LineFit(picture, size)
            val start = bestPlaceAround(GridShape(found, boardSize), boardSize, fit, size, picture) ?: continue
            val whole = GridSlide.improve(fit, start, size).corners
            if (seen.count(whole, size) >= MOST_LINES * 2 * size) return Decision(whole.toList(), size, wasGrown = true)
        }
        return unchanged
    }

    /** Of all the ways to lay a grid of [size] lines around the found one, the one that fits the lines best. */
    private fun bestPlaceAround(found: GridShape, foundSize: Int, fit: LineFit, size: Int, picture: GreyPicture): DoubleArray? {
        val extra = size - foundSize
        var best: DoubleArray? = null
        var bestScore = 0.0
        for (linesOnLeft in 0..extra) for (linesOnTop in 0..extra) {
            val left = -linesOnLeft.toDouble()
            val top = -linesOnTop.toDouble()
            val candidate = found.cornersOfPart(left, top, right = left + size - 1, bottom = top + size - 1) ?: continue
            if (!isInside(candidate, picture)) continue
            val score = fit.score(candidate)
            if (score > bestScore) {
                best = candidate
                bestScore = score
            }
        }
        return best
    }

    /** Whether the grid with [corners] lies inside [picture] - give or take [OUTSIDE] pixels. */
    fun isInside(corners: DoubleArray, picture: GreyPicture): Boolean =
        (0 until 4).all {
            corners[2 * it] in -OUTSIDE..picture.width - 1 + OUTSIDE &&
                corners[2 * it + 1] in -OUTSIDE..picture.height - 1 + OUTSIDE
        }
}
