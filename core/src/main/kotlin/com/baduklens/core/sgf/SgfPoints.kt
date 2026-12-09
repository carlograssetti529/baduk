package com.baduklens.core.sgf

import com.baduklens.core.model.Point

// SGF writes a point as two lower-case letters: the column, then the row. "a" is the left column
// and the top row, so "aa" is the top-left corner and Point(x, y) is written ('a' + x)('a' + y).

/** [point] as SGF text, for example "pd" for Point(15, 3). */
internal fun sgfTextOf(point: Point): String = "${'a' + point.x}${'a' + point.y}"

/**
 * The point for SGF text such as "pd"; `null` if the text is not two lower-case letters.
 * The result can lie outside the board ("tt" on a 19x19 board) - the caller checks that.
 */
internal fun pointFromSgf(text: String): Point? {
    val isTwoLetters = text.length == 2 && text.all { it in 'a'..'z' }
    return if (isTwoLetters) Point(text[0] - 'a', text[1] - 'a') else null
}

/**
 * The points of one value of a stone list (AB, AW, AE): a single point such as "pd", or a rectangle
 * such as "aa:cc", written as its top-left and bottom-right corners. Unreadable text gives no points.
 */
internal fun pointsFromSgf(value: String): List<Point> {
    val corners = value.split(':').map { pointFromSgf(it.trim()) }
    val topLeft = corners.first() ?: return emptyList()
    val bottomRight = corners.last() ?: return emptyList()
    return (topLeft.y..bottomRight.y).flatMap { y ->
        (topLeft.x..bottomRight.x).map { x -> Point(x, y) }
    }
}
