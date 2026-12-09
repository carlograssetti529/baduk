package com.baduklens.vision

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point

/** A place in a photo, in pixels: [x] to the right, [y] down, (0, 0) is the top-left pixel. */
data class ImagePoint(val x: Float, val y: Float)

/**
 * Where the board's grid is in the photo: its four OUTER GRID-LINE INTERSECTIONS
 * (the corner points where stones can be played - not the wooden edge of the board).
 */
data class BoardCorners(
    val topLeft: ImagePoint,
    val topRight: ImagePoint,
    val bottomRight: ImagePoint,
    val bottomLeft: ImagePoint,
) {
    /** Top-left, top-right, bottom-right, bottom-left. */
    fun toList(): List<ImagePoint> = listOf(topLeft, topRight, bottomRight, bottomLeft)

    companion object {
        /** The opposite of [toList]; needs exactly four points in the same order. */
        fun fromList(points: List<ImagePoint>): BoardCorners {
            require(points.size == 4) { "Four corners are needed, got ${points.size}" }
            return BoardCorners(points[0], points[1], points[2], points[3])
        }
    }
}

/** What the recogniser made of a photo. */
sealed interface RecognitionResult {

    /**
     * A board was read. Row 0 of [board] is the top row as seen in the photo.
     *
     * [confidence] is how clear the LEAST clear point of the board was, from 0.0 to 1.0. It is low for
     * many correctly read boards (one stone in a shadow is enough), so do not show it as a score.
     * [needsCheck] is the thing to act on: `true` when the reading is doubtful - ask the user to look
     * over the stones. [unsure] are the points that were close calls; show them to the user. It can
     * be empty although [needsCheck] is `true` (for example when a pale photo had to be repaired first).
     */
    data class Found(
        val board: Board,
        val corners: BoardCorners,
        val confidence: Double,
        val needsCheck: Boolean,
        val unsure: List<Point> = emptyList(),
    ) : RecognitionResult

    /**
     * No board could be read. [reason] is a short technical text for logs (for example "no_grid").
     * [corners] is the recogniser's best guess of the grid when it got that far - a good starting
     * point for placing the corners by hand.
     */
    data class NotFound(val reason: String, val corners: BoardCorners?) : RecognitionResult
}
