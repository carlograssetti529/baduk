package com.baduklens.vision.internal

/**
 * Tells which lines of a grid can be seen in a picture.
 *
 * A line counts as seen if a part of it - [PART_OF_A_LINE] of its places - is clearly darker than
 * the wood beside it. A part must be enough, because stones hide much of a line. "Clearly" is
 * measured against [clearLine]: how dark a clear piece of line is in this picture ([clearPieceOf]).
 */
internal class SeenLines(private val picture: GreyPicture, private val clearLine: Double) {

    /** How many lines of the grid with [corners] (x0, y0, ... x3, y3) are seen. */
    fun count(corners: DoubleArray, boardSize: Int): Int = LineFit(picture, boardSize).lines(corners).count(::isSeen)

    /**
     * How many of the four lines that would come next OUTSIDE the grid - one cell beyond each of its
     * sides - are seen. More than none means: the lines go on, this is not the whole board.
     */
    fun countNextTo(corners: DoubleArray, boardSize: Int): Int {
        val last = boardSize.toDouble()
        val around = GridShape(corners, boardSize).cornersOfPart(left = -1.0, top = -1.0, right = last, bottom = last) ?: return 0
        val lines = LineFit(picture, boardSize + 2).lines(around)
        val outermost = listOf(lines.first(), lines[boardSize + 1], lines[boardSize + 2], lines.last())
        return outermost.count(::isSeen)
    }

    /**
     * How many lines are seen halfway BETWEEN the lines of the grid. On a true grid there are none;
     * many of them mean that the board has twice as many lines as the grid.
     */
    fun countBetween(corners: DoubleArray, boardSize: Int): Int {
        val twiceAsFine = 2 * boardSize - 1
        val lines = LineFit(picture, twiceAsFine).lines(corners)
        return lines.indices.count { (it % twiceAsFine) % 2 == 1 && isSeen(lines[it]) }
    }

    fun isSeen(line: DoubleArray): Boolean = line.count { it >= CLEARLY * clearLine } >= PART_OF_A_LINE * line.size

    companion object {
        /** A line is seen if this share of its places shows it. */
        private const val PART_OF_A_LINE = 0.25

        /** A place shows a line if it is this dark, compared with a clear piece of line. */
        private const val CLEARLY = 0.4

        /** A "clear piece": 4 of 5 places of the grid are paler. */
        private const val CLEAR_PIECE = 0.8

        /**
         * How dark a clear piece of line is, measured on the [lines] of a grid that lies on the lines
         * of the picture ([LineFit.lines]). Many places of such a grid are hidden by stones, so this is
         * not the middle value but one near the top.
         */
        fun clearPieceOf(lines: List<DoubleArray>): Double {
            val places = lines.flatMap { it.asList() }.sorted()
            return places[(places.size * CLEAR_PIECE).toInt().coerceAtMost(places.size - 1)]
        }
    }
}
