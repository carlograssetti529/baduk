package com.baduklens.core.model

/**
 * A board plus whose turn it is.
 *
 * [koPoint] is the one point where the player to move may NOT play because of the ko rule
 * (it would retake a single stone that has just captured a single stone). It is `null` when there is
 * no ko, and also for positions read from a photo, where the move before is unknown.
 */
data class Position(
    val board: Board,
    val toPlay: Stone = Stone.BLACK,
    val koPoint: Point? = null,
) {
    val size: Int
        get() = board.size

    companion object {
        fun empty(size: Int = 19): Position = Position(Board.empty(size))
    }
}
