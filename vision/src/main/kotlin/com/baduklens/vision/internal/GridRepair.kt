package com.baduklens.vision.internal

import kotlin.math.hypot

/**
 * Checks the grid the recogniser found against the lines in the picture, and replaces it if a grid
 * slid onto the lines ([GridSlide]) fits them better - by enough to be sure.
 *
 * "By enough" matters: on a real board with thin lines and many stones a slightly nudged grid often
 * fits a little better by chance, and then the recogniser's own grid - which also looks at the
 * stones - is the one to trust. The numbers behind the limits are in vision/README.md.
 */
internal object GridRepair {

    /** A grid that was only nudged replaces the recogniser's if it lies on the lines at least this many times as well. */
    private const val CLEARLY_BETTER = 1.10

    /** From this far on - in cells, for the corner that moved most - the slid grid is "another grid", not a nudge. */
    private const val ANOTHER_GRID = 0.5

    /**
     * Another grid needs less: a grid that sits one whole line beside the board loses only that one
     * line, 2 to 6 percent of the fit. (A nudge gains up to 5 percent by chance; a whole line never did.)
     */
    private const val BETTER_FOR_ANOTHER_GRID = 1.02

    /**
     * Either way lines must really be seen under the new grid: on average they must be this much
     * darker than the wood beside them (steps of brightness, 0..255). Real photos have 3 or more,
     * a clear diagram 25.
     */
    private const val MIN_LINE_CONTRAST = 2.0

    /** What was decided: the [corners] to go on with, and whether they are new. */
    class Decision(val corners: List<Double>, val wasRepaired: Boolean, val fitBefore: Double, val fitAfter: Double)

    /** [corners]: x0, y0, ... x3, y3 of the recogniser's grid in [image]. */
    fun check(image: BgrImage, corners: List<Double>, boardSize: Int): Decision {
        val start = corners.toDoubleArray()
        val fit = LineFit(GreyPicture.blurredFrom(image), boardSize)
        val slid = GridSlide.improve(fit, start, boardSize)

        val linesAreSeen = slid.after >= MIN_LINE_CONTRAST * fit.places
        val isAnotherGrid = farthestMove(start, slid.corners, boardSize) >= ANOTHER_GRID
        val needed = if (isAnotherGrid) BETTER_FOR_ANOTHER_GRID else CLEARLY_BETTER
        val isBetter = linesAreSeen && slid.after >= needed * slid.before
        return Decision(if (isBetter) slid.corners.toList() else corners, isBetter, slid.before, slid.after)
    }

    /** For grids that must stay as they are - the ones whose corners the user placed by hand. */
    fun keep(corners: List<Double>): Decision = Decision(corners, wasRepaired = false, fitBefore = 0.0, fitAfter = 0.0)

    /** How far the corner that moved most went, in cells (a cell = the distance between two neighbouring lines). */
    private fun farthestMove(from: DoubleArray, to: DoubleArray, boardSize: Int): Double {
        val farthest = (0 until 4).maxOf { hypot(to[2 * it] - from[2 * it], to[2 * it + 1] - from[2 * it + 1]) }
        val topSide = hypot(from[2] - from[0], from[3] - from[1])
        val leftSide = hypot(from[6] - from[0], from[7] - from[1])
        val cell = (topSide + leftSide) / 2 / (boardSize - 1)
        return if (cell > 0.0) farthest / cell else 0.0
    }
}
