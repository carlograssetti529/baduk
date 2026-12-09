package com.baduklens.core.rules

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point

/**
 * Stones of one colour that are connected along the lines of the board, and the group's liberties:
 * the empty points next to it. A group without liberties is captured.
 */
internal class StoneGroup(val stones: Set<Point>, val liberties: Set<Point>)

/** The up to four points next to [point] that are on the board. */
internal fun neighboursOf(board: Board, point: Point): List<Point> =
    listOf(
        Point(point.x, point.y - 1),
        Point(point.x - 1, point.y),
        Point(point.x + 1, point.y),
        Point(point.x, point.y + 1),
    ).filter { board.isOnBoard(it) }

/**
 * Finds the group that the stone at [start] belongs to.
 *
 * This is a flood fill: starting from one stone, keep walking to neighbouring stones of the same
 * colour until no new stone turns up. Every empty point met on the way is a liberty.
 */
internal fun groupAt(board: Board, start: Point): StoneGroup {
    val colour = requireNotNull(board[start]) { "There is no stone at $start" }
    val stones = linkedSetOf(start)
    val liberties = LinkedHashSet<Point>()
    val toVisit = ArrayDeque(listOf(start))
    while (toVisit.isNotEmpty()) {
        for (neighbour in neighboursOf(board, toVisit.removeLast())) {
            val stone = board[neighbour]
            if (stone == null) {
                liberties.add(neighbour)
            } else if (stone == colour && stones.add(neighbour)) {
                toVisit.add(neighbour)
            }
        }
    }
    return StoneGroup(stones, liberties)
}
