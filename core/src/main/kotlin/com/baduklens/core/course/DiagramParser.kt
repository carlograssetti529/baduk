package com.baduklens.core.course

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import java.util.TreeMap

/**
 * Reads the rows of a board picture, written the way Go players write diagrams in plain text:
 *
 *     .        an empty point (a comma works too)
 *     X  O     a black stone, a white stone
 *     B  W     a black / white stone with a mark: the stones the text is about
 *     a-z      a letter on an empty point
 *     1-9      moves in the order they are played; move 1 belongs to the side to move
 *     *        an empty point with a ring around it
 *
 * Blanks between the symbols are ignored, so the rows can be written like a real board.
 */
internal object DiagramParser {

    /**
     * @param shown the part of the board the rows show; `null` if they show all of it.
     * @param fail is called with what is wrong with the rows; it throws.
     */
    fun read(rows: List<String>, boardSize: Int, shown: ShownPart?, toPlay: Stone, fail: (String) -> Nothing): Diagram {
        val part = shown ?: ShownPart(0, 0, boardSize)
        if (rows.size != part.lines) fail("the board needs ${part.lines} rows, but ${rows.size} are written")

        var board = Board.empty(boardSize)
        val marked = LinkedHashSet<Point>()
        val letters = LinkedHashMap<Point, Char>()
        val numbers = TreeMap<Int, Point>()
        val ringed = LinkedHashSet<Point>()
        rows.forEachIndexed { row, text ->
            val symbols = text.filterNot { it == ' ' || it == '\t' }
            if (symbols.length != part.lines) fail("row ${row + 1} of the board has ${symbols.length} points, expected ${part.lines}")
            symbols.forEachIndexed { column, symbol ->
                val point = Point(part.left + column, part.top + row)
                when (symbol) {
                    '.', ',' -> Unit
                    'X' -> board = board.with(point, Stone.BLACK)
                    'O' -> board = board.with(point, Stone.WHITE)
                    'B' -> {
                        board = board.with(point, Stone.BLACK)
                        marked.add(point)
                    }
                    'W' -> {
                        board = board.with(point, Stone.WHITE)
                        marked.add(point)
                    }
                    '*' -> ringed.add(point)
                    in 'a'..'z' -> {
                        if (letters.containsValue(symbol)) fail("the letter \"$symbol\" is on the board twice")
                        letters[point] = symbol
                    }
                    in '1'..'9' -> {
                        if (numbers.put(symbol - '0', point) != null) fail("the number $symbol is on the board twice")
                    }
                    else -> fail("row ${row + 1} of the board: \"$symbol\" is not a symbol of a board picture")
                }
            }
        }
        val missing = (1..numbers.size).firstOrNull { it !in numbers }
        if (missing != null) fail("the moves on the board are numbered ${numbers.keys.joinToString()}: $missing is missing")
        return Diagram(Position(board, toPlay), marked, letters, numbers.values.toList(), ringed, shown)
    }
}
