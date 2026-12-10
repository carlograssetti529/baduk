package com.baduklens.app.feature.play

import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.core.model.Point
import com.baduklens.core.play.Mistake

/** How a mistake from the learner's own game is drawn. The review of a game and the daily training share it. */
internal object MistakePictures {

    /** The sign on the point where the learner played in the game. */
    const val PLAYED = "×"

    /** The learner's move in the game, crossed. A pass has no place on the board. */
    fun cross(mistake: Mistake): Map<Point, String> = mistake.played?.let { mapOf(it to PLAYED) }.orEmpty()

    /** The position with its answer: the learner's move crossed and the engine's first choice ringed. */
    fun answered(mistake: Mistake): BoardDecorations = BoardDecorations(
        lastMove = mistake.lastMove,
        letters = cross(mistake),
        attention = setOf(mistake.better.first()),
        showCoordinates = false,
    )

    /** The part of the board around the two moves. */
    fun window(mistake: Mistake): BoardWindow =
        BoardWindow.around(listOfNotNull(mistake.played, mistake.better.first()), mistake.position.size)
}
