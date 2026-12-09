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

    /** Of the bigger grid's lines at least this share must be seen in the picture. On a real small board a third of them lies on bare wood or on the table. */
    private const val MOST_LINES = 0.85

    /** A line counts as seen if at least this share of its places shows it - stones hide the rest. */
    private const val PART_OF_A_LINE = 0.25

    /** A place shows a line if it is at least this dark, compared with a clear piece of line in the same picture. */
    private const val CLEARLY = 0.4

    /** "A clear piece of line": 4 of 5 places of the found grid are paler than it (stones, worn lines). */
    private const val CLEAR_PIECE = 0.8

    /** A bigger grid may reach this far out of the picture, in pixels - no further, its stones could not be read. */
    private const val OUTSIDE = 2.0

    /** What was decided: the grid to go on with, and whether it is a bigger one than the recogniser's. */
    class Decision(val corners: List<Double>, val boardSize: Int, val wasGrown: Boolean)

    /** [corners]: x0, y0, ... x3, y3 of the recogniser's grid in [image]; [boardSize] the size it reported. */
    fun check(image: BgrImage, corners: List<Double>, boardSize: Int): Decision {
        val unchanged = Decision(corners, boardSize, wasGrown = false)
        val biggerSizes = Board.COMMON_SIZES.filter { it > boardSize } // the biggest first
        if (biggerSizes.isEmpty()) return unchanged

        val picture = GreyPicture.blurredFrom(image)
        val foundFit = LineFit(picture, boardSize)
        val found = GridSlide.improve(foundFit, corners.toDoubleArray(), boardSize).corners
        val clearLine = clearPieceOf(foundFit.lines(found))
        if (clearLine < GridRepair.MIN_LINE_CONTRAST) return unchanged // no lines are seen: nothing to compare with
        if (linesNextTo(found, boardSize, picture, clearLine) == 0) return unchanged // the lines end here: the usual case, and quick

        for (size in biggerSizes) {
            val fit = LineFit(picture, size)
            val start = bestPlaceAround(GridShape(found, boardSize), boardSize, fit, size, picture) ?: continue
            val whole = GridSlide.improve(fit, start, size).corners
            val seen = fit.lines(whole).count { isSeen(it, clearLine) }
            if (seen >= MOST_LINES * 2 * size) return Decision(whole.toList(), size, wasGrown = true)
        }
        return unchanged
    }

    /**
     * How many of the four places for a next line - one cell above, below, left and right of the
     * [found] grid - have a line. A part of a bigger board has two or more such neighbours (stones
     * may hide one), a whole board has none.
     */
    private fun linesNextTo(found: DoubleArray, boardSize: Int, picture: GreyPicture, clearLine: Double): Int {
        val last = boardSize.toDouble() // the grid with one more line on every side: its lines are numbered 0..boardSize + 1
        val around = GridShape(found, boardSize).cornersOfPart(left = -1.0, top = -1.0, right = last, bottom = last) ?: return 0
        val lines = LineFit(picture, boardSize + 2).lines(around)
        val outermost = listOf(lines.first(), lines[boardSize + 1], lines[boardSize + 2], lines.last())
        return outermost.count { isSeen(it, clearLine) }
    }

    /** How much darker than the wood a clear piece of line is, in the grid whose [lines] these are. */
    private fun clearPieceOf(lines: List<DoubleArray>): Double {
        val places = lines.flatMap { it.asList() }.sorted()
        return places[(places.size * CLEAR_PIECE).toInt().coerceAtMost(places.size - 1)]
    }

    /** Whether enough of [line] shows in the picture; [clearLine] is what [clearPieceOf] measured. */
    private fun isSeen(line: DoubleArray, clearLine: Double): Boolean =
        line.count { it >= CLEARLY * clearLine } >= PART_OF_A_LINE * line.size

    /**
     * The corners of the grid of [size] lines that contains the [found] grid and lies best on the
     * lines; `null` if no such grid fits into the picture.
     */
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

    private fun isInside(corners: DoubleArray, picture: GreyPicture): Boolean =
        (0 until 4).all {
            corners[2 * it] in -OUTSIDE..picture.width - 1 + OUTSIDE &&
                corners[2 * it + 1] in -OUTSIDE..picture.height - 1 + OUTSIDE
        }
}
