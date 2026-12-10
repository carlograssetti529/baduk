package com.baduklens.app.feature.exam

import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.app.feature.lesson.Verdict
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.ExamQuestion
import com.baduklens.core.course.PlayOutcome
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.TapStep
import com.baduklens.core.model.Point

/** A question as a sitting asks it: with the exam it is from (that exam's texts have its words) and its level. */
data class Asked(val question: ExamQuestion, val examId: String, val level: CourseLevel)

/**
 * An exam while the learner sits it: the question on the screen and the answers so far. Every
 * question has ONE try. Immutable - every action returns the next state.
 *
 * There is no Android in here, so the rules of an exam are tested on their own (ExamSessionTest).
 *
 * @param blockSize in a level test the questions come in blocks of this size, one block per level,
 *   and the test ends after a block with fewer than [blockNeeded] right answers. 0 = no blocks.
 */
data class ExamSession(
    val asked: List<Asked>,
    val index: Int = 0,
    val progress: StepProgress = StepProgress.startOf(asked[index].question.step),
    /** One entry per question answered so far, in order: was the answer right? */
    val answers: List<Boolean> = emptyList(),
    /** After a wrong move in a problem: the move that was right at that point. It is marked on the board. */
    val missed: Point? = null,
    val blockSize: Int = 0,
    val blockNeeded: Int = 0,
) {
    val current: Asked
        get() = asked[index]

    val isAnswered: Boolean
        get() = answers.size > index

    /** The verdict on the answer; `null` until there is one - and, in a problem, until the reply to the last stone was shown. */
    val verdict: Verdict?
        get() = when {
            !isAnswered || (progress as? StepProgress.Play)?.awaitingReply == true -> null
            answers[index] -> Verdict.RIGHT
            else -> Verdict.WRONG
        }

    /** Nothing more is asked: that was the last question, or the last one of a block that went badly. */
    val isOver: Boolean
        get() = isAnswered && (index == asked.lastIndex || blockFailed())

    private fun blockFailed(): Boolean =
        blockSize > 0 && answers.size % blockSize == 0 && answers.takeLast(blockSize).count { it } < blockNeeded

    /** The learner picks answer number [option] of a quiz, counted from 1. */
    fun choose(option: Int): ExamSession {
        val quiz = current.question.step as? QuizStep ?: return this
        if (isAnswered || option !in 1..quiz.options) return this
        return answered(option == quiz.answer, StepProgress.Quiz(option))
    }

    /** The learner taps a point of the board. */
    fun tap(point: Point): ExamSession {
        if (isAnswered) return this
        return when (val now = progress) {
            is StepProgress.Tap -> {
                val right = point in (current.question.step as TapStep).rightPoints
                // After a wrong tap the right points are shown.
                answered(right, StepProgress.Tap(tapped = point, revealed = !right))
            }
            is StepProgress.Play -> if (now.awaitingReply) this else played(now, point)
            else -> this
        }
    }

    private fun played(now: StepProgress.Play, point: Point): ExamSession {
        val rightHere = now.play.rightMove
        val next = now.play.play(point)
        if (next.notAllowed != null) return copy(progress = now.copy(play = next))
        val after = now.copy(play = next, learnerMove = point, awaitingReply = next.beforeReply != null)
        return when (next.outcome) {
            PlayOutcome.SOLVING -> copy(progress = after)
            PlayOutcome.SOLVED -> answered(true, after)
            PlayOutcome.WRONG -> answered(false, after).copy(missed = rightHere)
        }
    }

    /** The exam's reply to the learner's stone has been shown. */
    fun replied(): ExamSession {
        val now = progress as? StepProgress.Play ?: return this
        return if (now.awaitingReply) copy(progress = now.copy(awaitingReply = false)) else this
    }

    /** "I don't know": the question counts as wrong, and its answer is shown. */
    fun skip(): ExamSession {
        if (isAnswered) return this
        return when (val now = progress) {
            is StepProgress.Tap -> answered(false, StepProgress.Tap(revealed = true))
            is StepProgress.Play -> answered(false, now.copy(awaitingReply = false)).copy(missed = now.play.rightMove)
            else -> answered(false, progress)
        }
    }

    /** The next question. Nothing changes while this one is unanswered, and when the exam is over. */
    fun next(): ExamSession =
        if (!isAnswered || isOver) this else copy(index = index + 1, progress = StepProgress.startOf(asked[index + 1].question.step), missed = null)

    /**
     * This sitting with the answers [given] so far, at the question answered last. What the learner
     * did there is not known any more, so it is shown the way a skipped question is: with its answer.
     */
    fun withAnswers(given: List<Boolean>): ExamSession {
        if (given.isEmpty()) return this
        val place = given.lastIndex
        val unanswered = copy(index = place, progress = StepProgress.startOf(asked[place].question.step), answers = given.dropLast(1), missed = null)
        return unanswered.skip().copy(answers = given)
    }

    private fun answered(right: Boolean, progress: StepProgress): ExamSession = copy(progress = progress, answers = answers + right)
}
