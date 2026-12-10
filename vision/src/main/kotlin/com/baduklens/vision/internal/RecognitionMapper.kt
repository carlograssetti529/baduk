package com.baduklens.vision.internal

import com.baduklens.core.model.Board
import com.baduklens.vision.RecognitionResult

/** Turns the recogniser's raw answer, and the second look at the stones, into the [RecognitionResult] the app works with. */
internal object RecognitionMapper {

    /**
     * Below this confidence the recogniser itself would not have accepted a board it had to "rescue"
     * (CONF_FLOOR_RESCUE in cpp/gobanrecog/gr_constants.h). Used only when there was no second look.
     */
    private const val SURE_ENOUGH = 0.45

    /**
     * A grid the second look can work with. A grid the recogniser itself gave up on counts only if
     * [orDoubted] - and then it still has to be proved ([GridProof]).
     */
    fun hasReadableGrid(answer: NativeRecognition, orDoubted: Boolean = false): Boolean =
        (answer.isOk || answer.isUnsure || (orDoubted && answer.isDoubted)) &&
            answer.corners != null && answer.boardSize in Board.MIN_SIZE..Board.MAX_SIZE

    /**
     * [look] is the second look at the stones, or `null` if there was none (no grid, or it failed).
     * [gridWasMoved]: the recogniser's grid did not lie on the lines and was replaced ([GridRepair]).
     * [gridWasProven]: the recogniser gave up on its grid, but the lines of the picture prove it ([GridProof]).
     */
    fun toResult(
        answer: NativeRecognition,
        look: Look?,
        placement: Placement,
        gridWasMoved: Boolean = false,
        gridWasProven: Boolean = false,
    ): RecognitionResult {
        val corners = answer.corners?.let(placement::toPhoto)
        if (!answer.isOk && !answer.isUnsure && !gridWasProven) return RecognitionResult.NotFound(answer.failureReason, corners)
        if (corners == null) return RecognitionResult.NotFound("unusable_result", null)

        if (look != null) {
            val reading = look.reading
            return RecognitionResult.Found(
                board = Board.fromRows(reading.rows),
                corners = corners,
                confidence = reading.confidence.coerceIn(0.0, 1.0),
                needsCheck = gridWasMoved || gridWasProven || look.fromRepairedPicture || !reading.isSolid,
                unsure = reading.unsurePoints,
            )
        }
        // No second look: fall back on what the recogniser itself read.
        val board = boardOrNull(answer)
            ?: return RecognitionResult.NotFound(if (answer.isOk) "unusable_result" else answer.failureReason, corners)
        return RecognitionResult.Found(
            board = board,
            corners = corners,
            confidence = answer.confidence.coerceIn(0.0, 1.0),
            needsCheck = !answer.isOk || (answer.source.startsWith("user") && answer.confidence < SURE_ENOUGH),
        )
    }

    /** The board in the answer, or `null` if the rows do not form a square board of a size the app knows. */
    private fun boardOrNull(answer: NativeRecognition): Board? {
        val size = answer.boardSize
        val wellFormed = size in Board.MIN_SIZE..Board.MAX_SIZE &&
            answer.rows.size == size &&
            answer.rows.all { it.length == size }
        return if (wellFormed) Board.fromRows(answer.rows) else null
    }
}
