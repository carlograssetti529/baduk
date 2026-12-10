package com.baduklens.app.feature.lesson

import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.PageStep
import com.baduklens.core.course.PlayProgress
import com.baduklens.core.course.PlayStep
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.TapStep
import com.baduklens.core.model.Point

/** How far the learner is with the step on the screen. One kind per kind of step. */
sealed interface StepProgress {

    /** A page: there is nothing to solve. */
    data object Reading : StepProgress

    /** A question with answers to choose from. [chosen] is the answer picked last, counted from 1. */
    data class Quiz(val chosen: Int? = null) : StepProgress

    /** "Tap the point that ...". [revealed]: the learner asked to see the answer. */
    data class Tap(val tapped: Point? = null, val revealed: Boolean = false) : StepProgress

    /**
     * A problem the learner plays out against the lesson.
     *
     * @param learnerMove the learner's last stone.
     * @param awaitingReply the learner's stone is on the board, and the lesson's reply is about to appear.
     * @param revealed the learner asked to see the answer: the right move gets a ring.
     */
    data class Play(
        val play: PlayProgress,
        val learnerMove: Point? = null,
        val awaitingReply: Boolean = false,
        val revealed: Boolean = false,
    ) : StepProgress

    companion object {
        /** The step as the learner first sees it. */
        fun startOf(step: LessonStep): StepProgress = when (step) {
            is PageStep -> Reading
            is QuizStep -> Quiz()
            is TapStep -> Tap()
            is PlayStep -> Play(PlayProgress.start(step))
        }
    }
}

/** What the lesson says about the learner's answer. */
enum class Verdict { RIGHT, WRONG }
