package com.baduklens.core.insight

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import kotlin.math.abs

/**
 * What changes for a player between two forecasts of the engine: the one where the player moves
 * first in an area, and the one where the opponent does. Only clear changes are listed: points
 * that are expected to be the player's in the first case, and not in the second.
 */
data class OwnershipShift(
    /** The player's stones that are expected to live if the player moves first, and more likely die otherwise. */
    val saved: List<Point>,
    /** The opponent's stones that are expected to die if the player moves first, and more likely live otherwise. */
    val killed: List<Point>,
    /** The empty points that are expected to become the player's if the player moves first, and not otherwise. */
    val gained: List<Point>,
) {
    /** Every point of the three lists. */
    val points: List<Point> get() = saved + killed + gained

    /**
     * The part of the change that belongs to the surroundings of [centre]: the changed points at most
     * [reach] lines away from it, and everything that hangs together with them (a large group or a
     * large area is kept whole). Changed points somewhere else on the board are dropped.
     */
    fun around(centre: Point, reach: Int): OwnershipShift {
        val all = points.toSet()
        val kept = HashSet<Point>()
        val toVisit = ArrayDeque(all.filter { maxOf(abs(it.x - centre.x), abs(it.y - centre.y)) <= reach })
        while (toVisit.isNotEmpty()) {
            val point = toVisit.removeLast()
            if (!kept.add(point)) continue
            for ((dx, dy) in NEIGHBOURS) {
                val next = Point(point.x + dx, point.y + dy)
                if (next in all && next !in kept) toVisit.add(next)
            }
        }
        return OwnershipShift(saved.filter { it in kept }, killed.filter { it in kept }, gained.filter { it in kept })
    }

    private companion object {
        val NEIGHBOURS = listOf(0 to -1, -1 to 0, 1 to 0, 0 to 1)
    }
}

/** Compares two ownership forecasts (see `AnalysisResult.ownership` for their form). */
object OwnershipShifts {

    /**
     * From this value on, a point counts as "expected to be the player's". The scale runs from
     * -1 (surely the opponent's) over 0 (open) to +1 (surely the player's).
     */
    const val EXPECTED = 0.5f

    /** Up to this value a point is more likely the opponent's than the player's, or at best open. */
    const val NOT_EXPECTED = 0f

    /**
     * @param ifPlayerFirst the forecast after [player]'s move.
     * @param ifOpponentFirst the forecast if the opponent moves there first.
     * @return `null` if a forecast is not for this [board].
     */
    fun between(board: Board, player: Stone, ifPlayerFirst: List<Float>, ifOpponentFirst: List<Float>): OwnershipShift? {
        val count = board.size * board.size
        if (ifPlayerFirst.size != count || ifOpponentFirst.size != count) return null
        // Forecasts are written from Black's side; turn them so that +1 means "the player's".
        val side = if (player == Stone.BLACK) 1f else -1f

        val saved = ArrayList<Point>()
        val killed = ArrayList<Point>()
        val gained = ArrayList<Point>()
        for (index in 0 until count) {
            val mine = ifPlayerFirst[index] * side
            val otherwise = ifOpponentFirst[index] * side
            if (mine < EXPECTED || otherwise > NOT_EXPECTED) continue
            val point = Point(index % board.size, index / board.size)
            when (board[point]) {
                player -> saved.add(point)
                null -> gained.add(point)
                else -> killed.add(point)
            }
        }
        return OwnershipShift(saved, killed, gained)
    }
}
