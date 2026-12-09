package com.baduklens.vision.internal

/**
 * Says how well a grid lies on the dark lines of a picture.
 *
 * Every piece of grid line between two neighbouring points is looked at in three places. At each
 * place the picture should be darker ON the line than a little to either side of it. The score is
 * the sum of these differences. A grid that sits beside the real lines - or that reaches past the
 * edge of the board, where there are no lines - scores less.
 */
internal class LineFit(private val picture: GreyPicture, private val boardSize: Int) {

    /** At how many places a grid is compared with the picture. The best possible score is [CAP] times this. */
    val places: Int = 2 * boardSize * (boardSize - 1) * ALONG.size

    /** [corners]: x0, y0, ... x3, y3 of the grid's corners in the picture. Bigger is better. */
    fun score(corners: DoubleArray): Double {
        var sum = 0.0
        eachPlace(GridShape(corners, boardSize)) { _, _, darker -> sum += darker }
        return sum
    }

    /**
     * The same measure line by line: for each of the grid's lines - the rows from the top, then the
     * columns from the left - how much darker than the wood the picture is at each place of that line.
     */
    fun lines(corners: DoubleArray): List<DoubleArray> {
        val lines = List(2 * boardSize) { DoubleArray((boardSize - 1) * ALONG.size) }
        eachPlace(GridShape(corners, boardSize)) { line, place, darker -> lines[line][place] = darker }
        return lines
    }

    /** Calls [use] for every place of the grid: the number of its line (see [lines]), its number on that line, the measure. */
    private inline fun eachPlace(shape: GridShape, use: (line: Int, place: Int, darker: Double) -> Unit) {
        for (line in 0 until boardSize) {
            for (piece in 0 until boardSize - 1) {
                for ((step, along) in ALONG.withIndex()) {
                    val at = piece + along
                    val place = piece * ALONG.size + step
                    use(line, place, darkerOnLine(shape, column = at, row = line.toDouble(), acrossColumn = 0.0, acrossRow = ACROSS))
                    use(boardSize + line, place, darkerOnLine(shape, column = line.toDouble(), row = at, acrossColumn = ACROSS, acrossRow = 0.0))
                }
            }
        }
    }

    /** How much darker the picture is at a place on a grid line than a little to both sides of the line. */
    private fun darkerOnLine(shape: GridShape, column: Double, row: Double, acrossColumn: Double, acrossRow: Double): Double {
        val on = picture.at(shape.x(column, row), shape.y(column, row))
        val oneSide = picture.at(shape.x(column + acrossColumn, row + acrossRow), shape.y(column + acrossColumn, row + acrossRow))
        val otherSide = picture.at(shape.x(column - acrossColumn, row - acrossRow), shape.y(column - acrossColumn, row - acrossRow))
        return (minOf(oneSide, otherSide) - on).coerceIn(0.0, CAP)
    }

    companion object {
        /** One very dark spot must not outweigh many ordinary pieces of line. In steps of brightness (0..255). */
        const val CAP = 40.0

        /** Where a piece of line is looked at: fractions of the way from one point to the next. */
        private val ALONG = doubleArrayOf(0.35, 0.5, 0.65)

        /** The wood to compare with lies this far beside the line, in cells. */
        private const val ACROSS = 0.22
    }
}
