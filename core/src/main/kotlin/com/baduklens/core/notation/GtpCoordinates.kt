package com.baduklens.core.notation

import com.baduklens.core.model.Point

/**
 * Go coordinates as text, the way engines and players write them: a column letter and a row number,
 * for example "Q16". Columns run A, B, C ... from the left and skip the letter I. Rows are numbered
 * from the BOTTOM, so on a 19x19 board the top-left point is "A19".
 *
 * CONTRACT - the signatures below are fixed; other modules are written against them.
 */
object GtpCoordinates {
    const val PASS = "pass"

    /** The column letters from left to right. There is no "I", so that it cannot be mistaken for "J" or "1". */
    private const val COLUMN_LETTERS = "ABCDEFGHJKLMNOPQRSTUVWXYZ"

    /** "Q16" for a point, "pass" for `null`. */
    fun format(point: Point?, boardSize: Int): String {
        if (point == null) return PASS
        require(point.x in 0 until boardSize && point.y in 0 until boardSize) {
            "$point is outside a $boardSize x $boardSize board"
        }
        return columnLabel(point.x) + rowLabel(point.y, boardSize)
    }

    /**
     * The point for text such as "Q16" or "q16"; `null` for "pass".
     * @throws IllegalArgumentException if the text is not a coordinate on a board of [boardSize].
     */
    fun parse(text: String, boardSize: Int): Point? {
        val coordinate = text.trim()
        if (coordinate.equals(PASS, ignoreCase = true)) return null

        val x = COLUMN_LETTERS.indexOf(coordinate.firstOrNull()?.uppercaseChar() ?: ' ')
        val rowDigits = coordinate.drop(1)
        val row = if (rowDigits.all { it in '0'..'9' }) rowDigits.toIntOrNull() else null
        require(x in 0 until boardSize && row != null && row in 1..boardSize) {
            "\"$text\" is not a point on a $boardSize x $boardSize board"
        }
        return Point(x, boardSize - row)
    }

    /** The letter printed above column [x]: "A" for 0, "H" for 7, "J" for 8 (there is no "I"). */
    fun columnLabel(x: Int): String {
        require(x in COLUMN_LETTERS.indices) { "There is no column letter for column $x" }
        return COLUMN_LETTERS[x].toString()
    }

    /** The number printed beside row [y] (counted from the top): "19" for y = 0 on a 19x19 board. */
    fun rowLabel(y: Int, boardSize: Int): String {
        require(y in 0 until boardSize) { "Row $y is outside a $boardSize x $boardSize board" }
        return (boardSize - y).toString()
    }
}
