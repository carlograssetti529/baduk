package com.baduklens.vision.internal

/**
 * One search of [GridSlide]: the best grid found so far ([corners], with the line fit [best]) and
 * the three kinds of moves that can be tried on it.
 *
 * Steps are given in cells - the distance from one grid line to the next - so that the search
 * behaves the same for small and large pictures.
 */
internal class GridSearch(private val fit: LineFit, start: DoubleArray, private val boardSize: Int) {

    var corners: DoubleArray = start.copyOf()
        private set
    var best: Double = fit.score(corners)
        private set

    /**
     * Big steps: tries every step on every group of corners, takes the ONE that helps most, and
     * starts again - until none helps. (Taking the first step that helps a little leads the grid astray.)
     */
    fun takeBestBigSteps() {
        while (true) {
            val cell = Cell.of(corners, boardSize)
            var top = best
            var topCorners: DoubleArray? = null
            for (group in GROUPS) for (right in BIG_STEPS) for (down in BIG_STEPS) {
                if (right == 0.0 && down == 0.0) continue
                val trial = cell.moved(corners, group, right, down)
                val score = fit.score(trial)
                if (score > top) {
                    top = score
                    topCorners = trial
                }
            }
            if (topCorners == null || top <= best * GAIN) return
            best = top
            corners = topCorners
        }
    }

    /** Small steps, one size after the other: takes every step that helps, until none does. */
    fun takeSmallSteps() {
        for (size in SMALL_STEPS) {
            var improved = true
            while (improved) {
                improved = false
                val cell = Cell.of(corners, boardSize)
                for (group in GROUPS) for ((right, down) in listOf(size to 0.0, -size to 0.0, 0.0 to size, 0.0 to -size)) {
                    val trial = cell.moved(corners, group, right, down)
                    val score = fit.score(trial)
                    if (score > best * GAIN) {
                        best = score
                        corners = trial
                        improved = true
                    }
                }
            }
        }
    }

    /**
     * Whole lines: the same grid moved by one to [WHOLE_LINES] lines in any direction, worked out
     * through the grid's own perspective so that it stays on the lines. Takes the best one if it helps.
     */
    fun takeBestWholeLineMove() {
        var top = best
        var topCorners: DoubleArray? = null
        for (right in -WHOLE_LINES..WHOLE_LINES) for (down in -WHOLE_LINES..WHOLE_LINES) {
            if (right == 0 && down == 0) continue
            val trial = movedByLines(right, down)
            val score = fit.score(trial)
            if (score > top) {
                top = score
                topCorners = trial
            }
        }
        if (topCorners != null && top > best * GAIN) {
            best = top
            corners = topCorners
        }
    }

    /**
     * The line beside: the grid moved by ONE line up, down, left and right - and each of these four
     * set right with small steps BEFORE it is compared. A grid that sits one line beside the board
     * has a slightly wrong shape as well, so the plain move of [takeBestWholeLineMove] does not land
     * on the lines and looks worse than it is. Takes the best of the four if it helps; says whether it did.
     */
    fun takeBestLineBeside(): Boolean {
        var top: GridSearch? = null
        for ((right, down) in LINES_BESIDE) {
            val beside = GridSearch(fit, movedByLines(right, down), boardSize)
            beside.takeSmallSteps()
            if (beside.best > (top?.best ?: (best * GAIN))) top = beside
        }
        if (top == null) return false
        best = top.best
        corners = top.corners
        return true
    }

    /** The grid moved by whole lines: [right] lines to the right and [down] lines down (negative: left, up). */
    private fun movedByLines(right: Int, down: Int): DoubleArray {
        val shape = GridShape(corners, boardSize)
        val last = (boardSize - 1).toDouble()
        val left = right.toDouble()
        val up = down.toDouble()
        return doubleArrayOf(
            shape.x(left, up), shape.y(left, up),
            shape.x(left + last, up), shape.y(left + last, up),
            shape.x(left + last, up + last), shape.y(left + last, up + last),
            shape.x(left, up + last), shape.y(left, up + last),
        )
    }

    companion object {
        /** A move must make the fit better by at least this factor; smaller gains are noise. */
        const val GAIN = 1.0005

        /**
         * The big steps, in cells: far enough to find the right line again, with halves for boards
         * seen at an angle. Tried to the right/left and down/up in every combination; 0.0 = no step.
         */
        private val BIG_STEPS = doubleArrayOf(0.0, -2.0, -1.5, -1.0, -0.5, 0.5, 1.0, 1.5, 2.0)

        /** The small steps, in cells. */
        private val SMALL_STEPS = doubleArrayOf(0.25, 0.12, 0.06)

        /** Whole-line moves are tried up to this many lines. */
        private const val WHOLE_LINES = 3

        /** The four moves of [takeBestLineBeside]: lines to the right, lines down. */
        private val LINES_BESIDE = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

        /** What is moved together: each corner alone, each side (two corners), the whole grid. */
        private val GROUPS = listOf(
            intArrayOf(0), intArrayOf(1), intArrayOf(2), intArrayOf(3),
            intArrayOf(0, 1), intArrayOf(1, 2), intArrayOf(2, 3), intArrayOf(3, 0),
            intArrayOf(0, 1, 2, 3),
        )
    }
}

/** One cell of a grid in pixels: the step to the next line on the [rightX], [rightY] and the next line [downX], [downY] below. */
private class Cell(val rightX: Double, val rightY: Double, val downX: Double, val downY: Double) {

    /** [corners] with the corners of [group] moved by [right] cells to the right and [down] cells down. */
    fun moved(corners: DoubleArray, group: IntArray, right: Double, down: Double): DoubleArray {
        val result = corners.copyOf()
        for (corner in group) {
            result[2 * corner] += right * rightX + down * downX
            result[2 * corner + 1] += right * rightY + down * downY
        }
        return result
    }

    companion object {
        /** The size of a cell, measured across the whole grid with corners [c] (x0, y0, ... x3, y3). */
        fun of(c: DoubleArray, boardSize: Int): Cell {
            val cells = (boardSize - 1) * 2.0 // two sides are averaged
            return Cell(
                rightX = (c[2] - c[0] + c[4] - c[6]) / cells,
                rightY = (c[3] - c[1] + c[5] - c[7]) / cells,
                downX = (c[6] - c[0] + c[4] - c[2]) / cells,
                downY = (c[7] - c[1] + c[5] - c[3]) / cells,
            )
        }
    }
}
