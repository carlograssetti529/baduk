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
        val shape = GridShape(corners, boardSize)
        var sum = 0.0
        for (line in 0 until boardSize) {
            for (piece in 0 until boardSize - 1) {
                for (along in ALONG) {
                    val place = piece + along
                    sum += darkerOnLine(shape, column = place, row = line.toDouble(), acrossColumn = 0.0, acrossRow = ACROSS)
                    sum += darkerOnLine(shape, column = line.toDouble(), row = place, acrossColumn = ACROSS, acrossRow = 0.0)
                }
            }
        }
        return sum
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
