package com.baduklens.vision.internal

/**
 * Measures how clearly the grid lines of a [FlatBoard] can be seen at each point.
 *
 * At an empty point two lines cross. A stone hides them. So "the lines are plain to see here" is
 * proof that a point is empty - whatever colour the wood seems to have there. [LineCheck] uses it.
 *
 * The lines are looked at on the four "arms" of the cross: the pieces of the lines that lead away
 * from the point, close enough to it to lie under a stone if there is one.
 */
internal object GridLines {

    /** An arm starts this many pixels away from the point (nearer, the crossing line gets in the way) ... */
    private const val NEAR = 4

    /** ... and ends here: still well inside a stone, which is about 15 pixels in radius. */
    private const val FAR = 11

    /** A line may lie up to this many pixels beside its place: no grid fits a photo exactly. */
    private const val SLACK = 2

    /** The wood to compare the line with: this many pixels to either side of it, also still under a stone. */
    private val BESIDE = intArrayOf(-6, -5, 5, 6)

    /**
     * How clearly the lines show at every point, as `[row][column]`: how much darker a line is than
     * the wood beside it, as a share of the wood's brightness (0.0 = nothing to see, 0.3 = a clear
     * dark line). The number is that of the arm that shows LEAST: a stone that lies a little beside
     * its point still hides the line on one side at least.
     */
    fun visibility(board: FlatBoard): List<DoubleArray> {
        val last = board.boardSize - 1
        return List(board.boardSize) { row ->
            DoubleArray(board.boardSize) { column ->
                val x = FlatBoard.PAD + column * FlatBoard.SPACING
                val y = FlatBoard.PAD + row * FlatBoard.SPACING
                // At the edge of the board no line leads outwards, so there are fewer arms.
                var least = Double.MAX_VALUE
                if (column > 0) least = minOf(least, arm(board, x, y, dx = -1, dy = 0))
                if (column < last) least = minOf(least, arm(board, x, y, dx = 1, dy = 0))
                if (row > 0) least = minOf(least, arm(board, x, y, dx = 0, dy = -1))
                if (row < last) least = minOf(least, arm(board, x, y, dx = 0, dy = 1))
                least
            }
        }
    }

    /** How clearly the line shows on the arm that leaves ([x], [y]) in the direction ([dx], [dy]). */
    private fun arm(board: FlatBoard, x: Int, y: Int, dx: Int, dy: Int): Double {
        var line = Double.MAX_VALUE
        for (shift in -SLACK..SLACK) line = minOf(line, brightnessAlong(board, x, y, dx, dy, shift))
        val beside = BESIDE.sumOf { brightnessAlong(board, x, y, dx, dy, it) } / BESIDE.size
        return (beside - line) / maxOf(beside, 1.0)
    }

    /** The mean brightness of the pixels of an arm that is moved [shift] pixels sideways. */
    private fun brightnessAlong(board: FlatBoard, x: Int, y: Int, dx: Int, dy: Int, shift: Int): Double {
        var sum = 0
        for (step in NEAR..FAR) sum += board.brightness(x + dx * step + dy * shift, y + dy * step + dx * shift)
        return sum.toDouble() / (FAR - NEAR + 1)
    }
}
