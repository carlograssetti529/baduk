package com.baduklens.vision.internal

/**
 * Finds the biggest "block" of a page: the rows and columns that hold the board, without the text,
 * the buttons and whatever else stands around it.
 *
 * A row of cells is busy if a few of its cells are ([PaperCells]). The board is the longest run of
 * busy rows - a line of text is a short run, and the empty paper between two things ends every run.
 * The same is done with the columns inside those rows, then again with the rows inside those
 * columns, until nothing changes any more.
 */
internal object BusyBlock {

    /** A row or column is busy from this many busy cells on; one or two can be a speck of dirt. */
    private const val A_FEW_CELLS = 3

    /** After this many rounds the search stops. It never needed more than three. */
    private const val MAX_ROUNDS = 5

    /** The block, in cells ([Area.right] and [Area.bottom] are just outside it); `null` if nothing is drawn on the paper. */
    fun largest(cells: PaperCells): Area? {
        var block = Area(0, 0, cells.columns, cells.rows)
        repeat(MAX_ROUNDS) {
            val rows = longestRun(block.top, block.bottom) { row ->
                (block.left until block.right).count { cells.isBusy(it, row) } >= A_FEW_CELLS
            } ?: return null
            val columns = longestRun(block.left, block.right) { column ->
                rows.count { cells.isBusy(column, it) } >= A_FEW_CELLS
            } ?: return null
            val smaller = Area(columns.first, rows.first, columns.last + 1, rows.last + 1)
            if (smaller == block) return block
            block = smaller
        }
        return block
    }

    /** The longest run of numbers from [from] up to, not including, [until] for which [isBusy] holds; the first one if two are equally long. */
    private inline fun longestRun(from: Int, until: Int, isBusy: (Int) -> Boolean): IntRange? {
        var longest: IntRange? = null
        var start = -1
        for (index in from..until) {
            val busy = index < until && isBusy(index)
            if (busy && start < 0) start = index
            if (!busy && start >= 0) {
                if (longest == null || index - start > longest.last - longest.first + 1) longest = start until index
                start = -1
            }
        }
        return longest
    }
}
