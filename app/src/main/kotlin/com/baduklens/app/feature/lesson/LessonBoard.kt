package com.baduklens.app.feature.lesson

import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.course.Diagram
import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.TapStep
import com.baduklens.core.course.played
import com.baduklens.core.model.Board

/** The board of a lesson step as it is drawn. */
data class LessonBoard(
    val board: Board,
    val decorations: BoardDecorations,
    /** The part of the board that is shown; `null` shows all of it. */
    val window: BoardWindow?,
)

/** Builds the picture of a step from the lesson's diagram and from what the learner has done so far. */
internal object LessonBoards {

    /** `null` for a step that has no board. */
    fun of(step: LessonStep, progress: StepProgress): LessonBoard? {
        val diagram = step.diagram ?: return null
        val window = diagram.shown?.let { BoardWindow(it.left, it.top, it.lines) }
        return if (progress is StepProgress.Play) problem(diagram, progress, window) else picture(diagram, step, progress, window)
    }

    /**
     * A page, a question or a "tap" step: the diagram as the lesson wrote it. Its numbered moves are
     * drawn as numbered stones, and what they capture is drawn faintly.
     */
    private fun picture(diagram: Diagram, step: LessonStep, progress: StepProgress, window: BoardWindow?): LessonBoard {
        val line = diagram.played()
        val after = line?.board
        return LessonBoard(
            board = diagram.position.board,
            decorations = BoardDecorations(
                variation = line?.stones.orEmpty().map { VariationStone(it.point, it.stone, it.number, faint = after?.get(it.point) == null) },
                captured = line?.captured.orEmpty(),
                marked = diagram.marked,
                attention = diagram.ringed + answerOf(step, progress),
                letters = diagram.letters.mapValues { it.value.toString() },
                showCoordinates = false,
            ),
            window = window,
        )
    }

    /** In a "tap" step: the right points once the learner asked for them, else the right point they found. */
    private fun answerOf(step: LessonStep, progress: StepProgress) = when {
        step !is TapStep || progress !is StepProgress.Tap -> emptySet()
        progress.revealed -> step.rightPoints
        else -> setOfNotNull(progress.tapped?.takeIf { it in step.rightPoints })
    }

    /**
     * A problem: the stones as they are now. The diagram's letters and numbers are not drawn -
     * the numbers are the answer.
     */
    private fun problem(diagram: Diagram, progress: StepProgress.Play, window: BoardWindow?): LessonBoard {
        val play = progress.play
        // For a moment the learner's stone is shown alone, before the lesson answers it.
        val beforeReply = play.beforeReply?.takeIf { progress.awaitingReply }
        val answer = play.rightMove?.takeIf { progress.revealed && !progress.awaitingReply }
        return LessonBoard(
            board = (beforeReply ?: play.position).board,
            decorations = BoardDecorations(
                lastMove = if (beforeReply != null) progress.learnerMove else play.lastMove,
                marked = diagram.marked,
                attention = diagram.ringed + setOfNotNull(answer),
                showCoordinates = false,
            ),
            window = window,
        )
    }
}
