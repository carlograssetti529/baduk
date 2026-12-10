package com.baduklens.app.feature.training

import com.baduklens.app.feature.exam.Asked
import com.baduklens.app.feature.exam.ExamSession
import com.baduklens.app.feature.lesson.LessonSession
import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.app.feature.lesson.Verdict
import com.baduklens.core.course.ExamQuestion
import com.baduklens.core.course.Lesson
import com.baduklens.core.model.Point

/**
 * One exercise of a training session while the learner works on it. Immutable - every action
 * returns the next state, or this very object if the action changes nothing.
 *
 * The training does not have rules of its own for an exercise. An exercise of a lesson behaves
 * as it does in its lesson ([LessonRun]: try again, hint, show the answer); a question of an exam
 * as it does in the exam ([ExamRun]: one try, then the explanation) - and so does a position
 * from the learner's own game.
 */
sealed interface DrillRun {
    val item: DrillItem

    /** The learner is through with the exercise: "Next" is allowed. */
    val isOver: Boolean

    /** Right at the first try and without help. `null` while the exercise is not over. */
    val clean: Boolean?

    /** The learner has given the right answer - at the first try or later. */
    val solved: Boolean

    /** In a problem: the learner's stone is on the board, and the reply to it is about to appear. */
    val awaitingReply: Boolean

    fun tap(point: Point): DrillRun
    fun choose(option: Int): DrillRun
    fun retry(): DrillRun
    fun showAnswer(): DrillRun
    fun showHint(): DrillRun
    fun skip(): DrillRun
    fun replied(): DrillRun

    companion object {
        fun start(item: DrillItem): DrillRun =
            if (item.oneTry) {
                ExamRun(item, ExamSession(listOf(Asked(ExamQuestion(item.step), item.source, item.level))))
            } else {
                LessonRun(item, LessonSession.start(Lesson(item.source, listOf(item.step))))
            }
    }
}

/** An exercise of a lesson: it can be tried again. [slipped]: there was a mistake, a hint, or the answer was shown. */
data class LessonRun(override val item: DrillItem, val session: LessonSession, val slipped: Boolean = false) : DrillRun {
    override val isOver: Boolean get() = session.canGoOn
    override val clean: Boolean? get() = if (isOver) !slipped else null

    /** Playing or tapping an answer that the app has marked is not solving it. */
    override val solved: Boolean get() = session.verdict == Verdict.RIGHT && !answerShown
    override val awaitingReply: Boolean get() = (session.progress as? StepProgress.Play)?.awaitingReply == true

    private val answerShown: Boolean
        get() = when (val now = session.progress) {
            is StepProgress.Tap -> now.revealed
            is StepProgress.Play -> now.revealed
            else -> false
        }

    override fun tap(point: Point): DrillRun = moved(session.tap(point))
    override fun choose(option: Int): DrillRun = moved(session.choose(option))
    override fun retry(): DrillRun = moved(session.retry())
    override fun showAnswer(): DrillRun = moved(session.showAnswer(), helped = true)
    override fun showHint(): DrillRun = moved(session.showHint(), helped = true)
    override fun skip(): DrillRun = this
    override fun replied(): DrillRun = moved(session.replied())

    private fun moved(next: LessonSession, helped: Boolean = false): DrillRun =
        if (next === session) this else copy(session = next, slipped = slipped || helped || next.verdict == Verdict.WRONG)
}

/** A question of an exam, or a position from the learner's own game: one try, and "I don't know" in place of a hint. */
data class ExamRun(override val item: DrillItem, val session: ExamSession) : DrillRun {
    override val isOver: Boolean get() = session.verdict != null
    override val clean: Boolean? get() = session.verdict?.let { it == Verdict.RIGHT }
    override val solved: Boolean get() = session.verdict == Verdict.RIGHT
    override val awaitingReply: Boolean get() = (session.progress as? StepProgress.Play)?.awaitingReply == true

    override fun tap(point: Point): DrillRun = moved(session.tap(point))
    override fun choose(option: Int): DrillRun = moved(session.choose(option))
    override fun retry(): DrillRun = this
    override fun showAnswer(): DrillRun = this
    override fun showHint(): DrillRun = this
    override fun skip(): DrillRun = moved(session.skip())
    override fun replied(): DrillRun = moved(session.replied())

    private fun moved(next: ExamSession): DrillRun = if (next === session) this else copy(session = next)
}
