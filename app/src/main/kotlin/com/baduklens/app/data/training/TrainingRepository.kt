package com.baduklens.app.data.training

import com.baduklens.core.training.Review
import com.baduklens.core.training.TrainingStats
import kotlinx.coroutines.flow.Flow

/** What the daily training knows about the learner. */
data class TrainingProgress(
    /** What is remembered about every exercise that was asked, by the exercise's key (see [DrillKeys]). */
    val reviews: Map<String, Review> = emptyMap(),
    /** The daily goal, today's count and the days in a row. */
    val stats: TrainingStats = TrainingStats(),
)

/** Remembers the learner's [TrainingProgress] between visits. */
interface TrainingRepository {

    /** The current state. Emits again after every change. */
    val progress: Flow<TrainingProgress>

    /**
     * The learner did exercises on [today] (a day as `LocalDate.toEpochDay()` counts them).
     *
     * @param results how the exercises went that are to come back in the training, by key:
     *   `true` = right at the first try. They are scheduled anew (see `ReviewSchedule`).
     * @param solved how many exercises the learner solved; they count for the daily goal.
     */
    suspend fun record(results: Map<String, Boolean>, solved: Int, today: Long)

    /** The learner chooses how many exercises a day they want to solve. */
    suspend fun setGoal(goal: Int, today: Long)
}

/** The names the training files exercises under. They are stored on the phone: never change how they are built. */
object DrillKeys {

    /** An exercise of a lesson: the step [stepId] of the lesson [lessonId]. */
    fun ofLesson(lessonId: String, stepId: String): String = "$lessonId/$stepId"

    /** A question of an exam. */
    fun ofExam(examId: String, questionId: String): String = "$examId#$questionId"

    /** A mistake from one of the learner's own games (see `Mistake.id`). No lesson and no exam has a ":" in its name. */
    fun ofOwnGame(mistakeId: String): String = "game:$mistakeId"
}
