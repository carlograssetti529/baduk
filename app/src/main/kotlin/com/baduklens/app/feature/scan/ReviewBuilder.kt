package com.baduklens.app.feature.scan

import android.graphics.Bitmap
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.vision.BoardCorners
import com.baduklens.vision.ImagePoint
import com.baduklens.vision.RecognitionResult

/** Builds and changes the [BoardReview] the user works on. No Android views here - plain data in, plain data out. */
internal object ReviewBuilder {

    /** Where the corner handles start when nothing was found: this far in from the photo's edges. */
    private const val DEFAULT_INSET = 0.18f

    /** The review for a photo that was just read for the first time. */
    fun first(photo: Bitmap, result: RecognitionResult): BoardReview = when (result) {
        is RecognitionResult.Found -> BoardReview(
            photo = photo,
            corners = result.corners,
            board = result.board,
            toPlay = guessToPlay(result.board),
            outcome = outcomeOf(result),
            unsure = result.unsure.toSet(),
        )
        is RecognitionResult.NotFound -> BoardReview(
            photo = photo,
            corners = result.corners ?: defaultCorners(photo.width, photo.height),
            board = Board.empty(Board.MAX_SIZE),
            toPlay = Stone.BLACK,
            outcome = ReadOutcome.NOT_FOUND,
        )
    }

    /** [review] after the photo was read again with the user's corners for a board of [size] lines. */
    fun readAgain(review: BoardReview, result: RecognitionResult, size: Int): BoardReview = when (result) {
        is RecognitionResult.Found -> review.copy(
            corners = result.corners,
            board = result.board,
            outcome = outcomeOf(result),
            unsure = result.unsure.toSet(),
            cornersMoved = false,
            busy = false,
        )
        // Keep the user's corners and, if the size is unchanged, the stones they may have placed by hand.
        is RecognitionResult.NotFound -> review.copy(
            board = if (review.board.size == size) review.board else Board.empty(size),
            unsure = if (review.board.size == size) review.unsure else emptySet(),
            outcome = ReadOutcome.NOT_FOUND,
            cornersMoved = false,
            busy = false,
        )
    }

    /** A tap on a point walks through: empty, black, white, empty ... The user has now looked at it, so its ring goes. */
    fun cycleStone(review: BoardReview, point: Point): BoardReview {
        val next = when (review.board[point]) {
            null -> Stone.BLACK
            Stone.BLACK -> Stone.WHITE
            Stone.WHITE -> null
        }
        return review.copy(board = review.board.with(point, next), unsure = review.unsure - point)
    }

    /** Corner number [index] (0 = top-left, then clockwise) moved to [position]. */
    fun moveCorner(review: BoardReview, index: Int, position: ImagePoint): BoardReview {
        val points = review.corners.toList().toMutableList()
        points[index] = ImagePoint(
            position.x.coerceIn(0f, review.photo.width.toFloat()),
            position.y.coerceIn(0f, review.photo.height.toFloat()),
        )
        return review.copy(corners = BoardCorners.fromList(points), cornersMoved = true)
    }

    /** Black starts, so with equally many stones it is Black's turn, and with one more black stone White's. */
    fun guessToPlay(board: Board): Stone =
        if (board.points(Stone.BLACK).size > board.points(Stone.WHITE).size) Stone.WHITE else Stone.BLACK

    fun defaultCorners(width: Int, height: Int): BoardCorners {
        val left = width * DEFAULT_INSET
        val right = width * (1 - DEFAULT_INSET)
        val top = height * DEFAULT_INSET
        val bottom = height * (1 - DEFAULT_INSET)
        return BoardCorners(ImagePoint(left, top), ImagePoint(right, top), ImagePoint(right, bottom), ImagePoint(left, bottom))
    }

    private fun outcomeOf(found: RecognitionResult.Found): ReadOutcome =
        if (found.needsCheck) ReadOutcome.NEEDS_CHECK else ReadOutcome.FOUND
}
