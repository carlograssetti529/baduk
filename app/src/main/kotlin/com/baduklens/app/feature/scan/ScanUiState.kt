package com.baduklens.app.feature.scan

import android.graphics.Bitmap
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.vision.BoardCorners

/** The steps of the scan screen. */
sealed interface ScanUiState {
    /** The camera is showing; no picture has been chosen yet. */
    data object Capture : ScanUiState

    /** A picture is being opened ([photo] is still `null`) or read. */
    data class Reading(val photo: Bitmap?) : ScanUiState

    /** The chosen file could not be opened as a picture. */
    data object Unreadable : ScanUiState

    /** The picture was read; the user checks the result. */
    data class Review(val review: BoardReview) : ScanUiState
}

/** How the reading of a photo went. */
enum class ReadOutcome {
    /** A board was found and read. */
    FOUND,

    /** A board was read, but the reading is doubtful: the user should look over the stones. */
    NEEDS_CHECK,

    /** No board could be read: the user places the corners, or the stones, by hand. */
    NOT_FOUND,
}

/** A photo, what was read from it, and what the user has corrected so far. */
data class BoardReview(
    val photo: Bitmap,
    /** The four corner points of the grid in the photo's pixels. The user can drag them. */
    val corners: BoardCorners,
    val board: Board,
    /** Who plays next. A photo cannot tell, so this is a guess the user can change. */
    val toPlay: Stone,
    val outcome: ReadOutcome,
    /** The points that were hard to read and that the user has not corrected yet. They get a ring. */
    val unsure: Set<Point> = emptySet(),
    /** The corners were dragged since the stones were read: reading again makes sense. */
    val cornersMoved: Boolean = false,
    /** The photo is being read again. */
    val busy: Boolean = false,
)
