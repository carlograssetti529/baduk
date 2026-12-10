package com.baduklens.core.course

import com.baduklens.core.model.Point

/**
 * One lesson of the course: a few steps the learner goes through one after another. The lesson
 * itself has no words in it; its texts are in a [LessonTexts] per language, filed under the steps' ids.
 */
data class Lesson(val id: String, val steps: List<LessonStep>)

sealed interface LessonStep {
    /** The step's name inside its lesson. */
    val id: String

    /** The board of the step. A page or a question about an idea may have none. */
    val diagram: Diagram?
}

/** Something to read, usually with a picture. */
data class PageStep(override val id: String, override val diagram: Diagram?) : LessonStep

/** A problem: the learner plays stones, and the lesson answers them. */
data class PlayStep(
    override val id: String,
    override val diagram: Diagram,
    val solution: SolutionTree,
    val goal: ProblemGoal? = null,
) : LessonStep

/** A question with [options] answers to choose from; answer number [answer] (counted from 1) is the right one. */
data class QuizStep(
    override val id: String,
    override val diagram: Diagram?,
    val options: Int,
    val answer: Int,
) : LessonStep

/** The learner taps a point of the board, for example "tap the stone that can be captured". */
data class TapStep(
    override val id: String,
    override val diagram: Diagram,
    val rightPoints: Set<Point>,
) : LessonStep
