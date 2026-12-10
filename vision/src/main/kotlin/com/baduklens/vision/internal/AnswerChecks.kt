package com.baduklens.vision.internal

import com.baduklens.vision.RecognitionResult

/**
 * Everything that is done with the recogniser's answer before the app believes it.
 *
 * If the recogniser found a grid: the grid is made the whole board ([GridGrow]) and laid onto the
 * lines of the picture ([GridRepair]) - both only if the grid may move -, and then the stones are
 * read again ([SecondLook]). If the recogniser fitted a grid and then gave up on it, the same is
 * done, but the stones are read only if the lines of the picture prove that grid ([GridProof]).
 *
 * [log] gets one line per answer, for the phone's log.
 */
internal class AnswerChecks(private val secondLook: SecondLook, private val log: (String) -> Unit) {

    /**
     * [answer] is the text the C++ side sent for [image] (`null`: it ran out of memory).
     * [gridMayMove] is `false` for a grid whose corners the user placed: those corners stay.
     */
    fun resultOf(answer: ByteArray?, image: BgrImage, gridMayMove: Boolean): RecognitionResult {
        if (answer == null) return RecognitionResult.NotFound("out_of_memory", corners = null)
        val seen = RecognitionText.parse(String(answer, Charsets.UTF_8))
        val hasGrid = RecognitionMapper.hasReadableGrid(seen, orDoubted = gridMayMove)
        val found = if (hasGrid && gridMayMove) wholeBoard(seen, image) else seen
        val wasGrown = found.boardSize != seen.boardSize
        val grid = found.corners
            ?.takeIf { hasGrid }
            ?.let { if (gridMayMove) GridRepair.check(image, it, found.boardSize) else GridRepair.keep(it) }
        val recognition = if (grid != null) found.copy(corners = grid.corners) else found
        val isProven = grid != null && found.isDoubted && GridProof.holds(image, grid.corners, found.boardSize)
        val look = grid
            ?.takeIf { isProven || !found.isDoubted }
            ?.let { secondLook.at(image, it.corners, recognition.boardSize) }
        log(
            "recogniser: ${seen.status}, size ${seen.boardSize}, confidence ${seen.confidence}" +
                (if (wasGrown) "; the lines go on: board grown to ${found.boardSize}" else "") +
                (grid?.let { "; grid ${if (it.wasRepaired) "moved onto the lines" else "kept"} (line fit ${it.fitBefore.toInt()} -> ${it.fitAfter.toInt()})" } ?: "") +
                (if (grid != null && found.isDoubted) "; the lines of the picture ${if (isProven) "prove" else "do not prove"} the grid" else "") +
                (look?.let { "; second look: confidence ${it.reading.confidence}, ${it.reading.unsurePoints.size} doubtful points, repaired picture ${it.fromRepairedPicture}, ${it.falseWhites} false white stones removed" } ?: "; no second look"),
        )
        return RecognitionMapper.toResult(
            recognition, look, image.placement,
            gridWasMoved = wasGrown || grid?.wasRepaired == true,
            gridWasProven = isProven,
        )
    }

    /** [seen] with a bigger grid, if the grid the recogniser found is only a part of the board ([GridGrow]). */
    private fun wholeBoard(seen: NativeRecognition, image: BgrImage): NativeRecognition {
        val corners = seen.corners ?: return seen
        val whole = GridGrow.check(image, corners, seen.boardSize)
        return if (whole.wasGrown) seen.copy(corners = whole.corners, boardSize = whole.boardSize) else seen
    }
}
