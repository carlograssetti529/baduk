package com.baduklens.app.feature.lesson

import com.baduklens.core.course.Lesson
import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.PlayOutcome
import com.baduklens.core.course.PlayProgress
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.TapStep
import com.baduklens.core.model.Point

/**
 * A lesson while the learner goes through it: which step is on the screen, and how far they are
 * with it. Immutable - every action returns the next state.
 *
 * There is no Android in here, so the rules of a lesson are tested on their own (LessonSessionTest).
 */
data class LessonSession(
    val lesson: Lesson,
    val index: Int = 0,
    val progress: StepProgress = StepProgress.startOf(lesson.steps[index]),
    /** The learner asked for the step's hint. */
    val hintShown: Boolean = false,
) {
    val step: LessonStep
        get() = lesson.steps[index]

    val isFirstStep: Boolean
        get() = index == 0

    val isLastStep: Boolean
        get() = index == lesson.steps.lastIndex

    /** The verdict on the learner's answer; `null` while there is none, and on a page. */
    val verdict: Verdict?
        get() = when (val now = progress) {
            StepProgress.Reading -> null
            is StepProgress.Quiz -> now.chosen?.let { verdictIf(it == (step as QuizStep).answer) }
            is StepProgress.Tap -> now.tapped?.let { verdictIf(it in (step as TapStep).rightPoints) }
            is StepProgress.Play -> when {
                now.awaitingReply -> null
                now.play.outcome == PlayOutcome.SOLVED -> Verdict.RIGHT
                now.play.outcome == PlayOutcome.WRONG -> Verdict.WRONG
                else -> null
            }
        }

    /** A page can always be left. An exercise has to be solved - or, for a "tap" step, its answer shown. */
    val canGoOn: Boolean
        get() = when (val now = progress) {
            StepProgress.Reading -> true
            is StepProgress.Tap -> verdict == Verdict.RIGHT || now.revealed
            else -> verdict == Verdict.RIGHT
        }

    /** The learner is through with the last step: the lesson is finished. */
    val isComplete: Boolean
        get() = isLastStep && canGoOn

    /** The learner taps a point of the board. */
    fun tap(point: Point): LessonSession = when (val now = progress) {
        is StepProgress.Tap -> if (verdict == Verdict.RIGHT) this else copy(progress = now.copy(tapped = point))
        is StepProgress.Play -> when {
            now.awaitingReply -> this
            // After a mistake a tap on the board does what "Try again" does: the stones go back to the start.
            verdict == Verdict.WRONG -> retry()
            else -> played(now, point)
        }
        else -> this
    }

    private fun played(now: StepProgress.Play, point: Point): LessonSession {
        val next = now.play.play(point)
        if (next === now.play) return this // the problem is over: a tap changes nothing
        val moved = next.notAllowed == null
        return copy(
            progress = now.copy(
                play = next,
                learnerMove = if (moved) point else now.learnerMove,
                awaitingReply = moved && next.beforeReply != null,
            ),
        )
    }

    /** The lesson's reply to the learner's stone has been shown. */
    fun replied(): LessonSession {
        val now = progress as? StepProgress.Play ?: return this
        return if (now.awaitingReply) copy(progress = now.copy(awaitingReply = false)) else this
    }

    /** The learner picks answer number [option] of a quiz, counted from 1. */
    fun choose(option: Int): LessonSession {
        val quiz = step as? QuizStep ?: return this
        if (verdict == Verdict.RIGHT || option !in 1..quiz.options) return this
        return copy(progress = StepProgress.Quiz(option))
    }

    /** Starts the exercise again after a mistake. */
    fun retry(): LessonSession = when (val now = progress) {
        is StepProgress.Tap -> copy(progress = now.copy(tapped = null))
        is StepProgress.Play -> copy(progress = StepProgress.Play(PlayProgress.start(now.play.step), revealed = now.revealed))
        is StepProgress.Quiz -> copy(progress = StepProgress.Quiz())
        StepProgress.Reading -> this
    }

    /** The learner gives up: the answer is marked on the board. A problem starts again, so that they can play it. */
    fun showAnswer(): LessonSession = when (val now = progress) {
        is StepProgress.Tap -> copy(progress = StepProgress.Tap(revealed = true))
        is StepProgress.Play -> copy(progress = StepProgress.Play(PlayProgress.start(now.play.step), revealed = true))
        else -> this
    }

    fun showHint(): LessonSession = copy(hintShown = true)

    /** The next step. Nothing changes while the exercise is unsolved, and on the last step. */
    fun next(): LessonSession = if (canGoOn && !isLastStep) LessonSession(lesson, index + 1) else this

    fun previous(): LessonSession = if (isFirstStep) this else LessonSession(lesson, index - 1)

    private fun verdictIf(right: Boolean): Verdict = if (right) Verdict.RIGHT else Verdict.WRONG

    companion object {
        /** The lesson from step [index] on, counted from 0. A step the lesson does not have means the beginning. */
        fun start(lesson: Lesson, index: Int = 0): LessonSession =
            LessonSession(lesson, index.takeIf { it in lesson.steps.indices } ?: 0)
    }
}
