package com.baduklens.vision.internal

/**
 * Slides a grid onto the lines of the picture.
 *
 * The recogniser sometimes puts its grid a line too far at one corner - in photos of a screen, of a
 * printed diagram, or when the board fills the whole photo. Every stone near that corner is then
 * read at the wrong point. Here the grid is moved for as long as it comes to lie better on the dark
 * lines ([LineFit]): by whole and half cells first, then by small steps, then by whole lines - and
 * all of that again until nothing helps any more. Then the search looks one line to each side, to
 * be sure that it has not stopped one line beside the board ([GridSearch] has the moves).
 */
internal object GridSlide {

    /** The result: [corners] after sliding, and the line fit [before] and [after] it. */
    class Result(val corners: DoubleArray, val before: Double, val after: Double)

    /** After this many rounds the search stops even if it is still getting better. It never needed more than three. */
    private const val MAX_ROUNDS = 6

    /** [start]: x0, y0, ... x3, y3 of the grid's corners in the picture [fit] looks at. */
    fun improve(fit: LineFit, start: DoubleArray, boardSize: Int): Result {
        val search = GridSearch(fit, start, boardSize)
        val before = search.best
        for (round in 0 until MAX_ROUNDS) {
            val atStartOfRound = search.best
            search.takeBestBigSteps()
            search.takeSmallSteps()
            search.takeBestWholeLineMove()
            // Nothing helped any more: before giving up, look one line to each side.
            if (search.best <= atStartOfRound * GridSearch.GAIN && !search.takeBestLineBeside()) break
        }
        return Result(search.corners, before, search.best)
    }
}
