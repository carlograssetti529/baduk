package com.baduklens.core.model

/**
 * The stones on a board. Immutable: every change returns a new [Board].
 *
 * This class only stores stones. The rules of the game (captures, ko, ...) are in
 * `com.baduklens.core.rules.GoRules`.
 */
class Board private constructor(val size: Int, private val cells: ByteArray) {

    operator fun get(x: Int, y: Int): Stone? = if (isOnBoard(x, y)) decode(cells[y * size + x]) else null

    operator fun get(point: Point): Stone? = get(point.x, point.y)

    fun isOnBoard(x: Int, y: Int): Boolean = x in 0 until size && y in 0 until size

    fun isOnBoard(point: Point): Boolean = isOnBoard(point.x, point.y)

    /** A copy of this board with [stone] at [point]; `null` removes the stone. */
    fun with(point: Point, stone: Stone?): Board {
        require(isOnBoard(point)) { "$point is outside a $size x $size board" }
        val copy = cells.copyOf()
        copy[point.y * size + point.x] = encode(stone)
        return Board(size, copy)
    }

    /** A copy of this board without the stones at [points]. */
    fun without(points: Iterable<Point>): Board {
        val copy = cells.copyOf()
        for (point in points) if (isOnBoard(point)) copy[point.y * size + point.x] = EMPTY
        return Board(size, copy)
    }

    /** Every point that holds a [stone], row by row from the top-left. */
    fun points(stone: Stone): List<Point> {
        val wanted = encode(stone)
        return cells.indices.filter { cells[it] == wanted }.map { Point(it % size, it / size) }
    }

    val stoneCount: Int
        get() = cells.count { it != EMPTY }

    val isEmpty: Boolean
        get() = stoneCount == 0

    /** One string per row, top row first: '.' empty, 'B' black, 'W' white. The opposite of [fromRows]. */
    fun toRows(): List<String> = (0 until size).map { y ->
        String(CharArray(size) { x -> symbol(cells[y * size + x]) })
    }

    override fun equals(other: Any?): Boolean = other is Board && size == other.size && cells.contentEquals(other.cells)

    override fun hashCode(): Int = 31 * size + cells.contentHashCode()

    override fun toString(): String = toRows().joinToString("\n")

    companion object {
        const val MIN_SIZE = 2
        const val MAX_SIZE = 19

        /** The sizes the app offers. */
        val COMMON_SIZES: List<Int> = listOf(19, 13, 9)

        private const val EMPTY: Byte = 0
        private const val BLACK: Byte = 1
        private const val WHITE: Byte = 2

        fun empty(size: Int): Board {
            require(size in MIN_SIZE..MAX_SIZE) { "Board size must be $MIN_SIZE..$MAX_SIZE, was $size" }
            return Board(size, ByteArray(size * size))
        }

        /**
         * Builds a board from text rows, top row first. Black is 'B', 'X' or '#'; White is 'W' or 'O';
         * anything else is empty. Letters may be lower case. Every row must be as long as the number of rows.
         */
        fun fromRows(rows: List<String>): Board {
            val size = rows.size
            require(size in MIN_SIZE..MAX_SIZE) { "Board size must be $MIN_SIZE..$MAX_SIZE, was $size" }
            val cells = ByteArray(size * size)
            rows.forEachIndexed { y, row ->
                require(row.length == size) { "Row $y has ${row.length} points, expected $size" }
                row.forEachIndexed { x, symbol ->
                    cells[y * size + x] = when (symbol.uppercaseChar()) {
                        'B', 'X', '#' -> BLACK
                        'W', 'O' -> WHITE
                        else -> EMPTY
                    }
                }
            }
            return Board(size, cells)
        }

        private fun encode(stone: Stone?): Byte = when (stone) {
            Stone.BLACK -> BLACK
            Stone.WHITE -> WHITE
            null -> EMPTY
        }

        private fun decode(cell: Byte): Stone? = when (cell) {
            BLACK -> Stone.BLACK
            WHITE -> Stone.WHITE
            else -> null
        }

        private fun symbol(cell: Byte): Char = when (cell) {
            BLACK -> 'B'
            WHITE -> 'W'
            else -> '.'
        }
    }
}
