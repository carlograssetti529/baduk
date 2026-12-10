package com.baduklens.app.feature.training

import com.baduklens.app.feature.lesson.StepUi

/** What the training screen shows. [TrainingUi] builds it. */
data class TrainingUiState(
    val status: TrainingStatus = TrainingStatus.LOADING,
    /** The exercise on the screen, counted from 1, and how many the session asks. */
    val number: Int = 0,
    val count: Int = 0,
    /** An exercise is drawn by the same parts as a step of a lesson. */
    val exercise: StepUi? = null,
    /** Set when the exercise is a position from the learner's own game: its words are not in [exercise], the screen makes them. */
    val own: OwnGameNote? = null,
    /** After the last exercise: how it went. */
    val end: TrainingEnd? = null,
)

enum class TrainingStatus {
    LOADING,

    /** The learner has not finished a lesson yet: there is nothing to repeat. */
    EMPTY,
    EXERCISES,
    END,
}

/** The page after the last exercise. */
data class TrainingEnd(
    /** Exercises right at the first try, and how many the session asked (without the repeats). */
    val right: Int,
    val of: Int,
    /** Exercises solved today, and the learner's daily goal. */
    val today: Int,
    val goal: Int,
    /** Days in a row with the goal reached, today included if it is. */
    val streak: Int,
    /** Exercises that still wait for the learner today. */
    val waiting: Int,
)
