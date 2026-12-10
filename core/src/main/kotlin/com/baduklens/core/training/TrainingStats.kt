package com.baduklens.core.training

/**
 * The learner's daily habit in numbers: how many exercises they solved, today's count against
 * their daily goal, and for how many days in a row they have reached that goal.
 *
 * Days are counted since 1970-01-01 (`LocalDate.toEpochDay()`). Immutable: [earn] returns the next state.
 */
data class TrainingStats(
    /** All exercises the learner has ever solved. */
    val solved: Int = 0,
    /** The last day on which an exercise was solved, and how many were solved on that day. */
    val day: Long = NEVER,
    val solvedOfDay: Int = 0,
    /** Exercises to solve per day. */
    val goal: Int = DEFAULT_GOAL,
    /** The last day the goal was reached, and the number of days in a row that ended with it. */
    val streakDay: Long = NEVER,
    val streak: Int = 0,
    val bestStreak: Int = 0,
) {
    /** How many exercises were solved on [today]. */
    fun solvedOn(today: Long): Int = if (day == today) solvedOfDay else 0

    fun goalReachedOn(today: Long): Boolean = solvedOn(today) >= goal

    /** The days in a row up to [today]. A day without the goal ends the row - but today is not over yet. */
    fun streakOn(today: Long): Int = if (streakDay >= today - 1) streak else 0

    /** The learner solved [count] more exercises on [today]. */
    fun earn(count: Int, today: Long): TrainingStats {
        val ofDay = solvedOn(today) + count.coerceAtLeast(0)
        val counted = copy(solved = solved + count.coerceAtLeast(0), day = today, solvedOfDay = ofDay)
        if (ofDay < goal || streakDay == today) return counted
        val row = streakOn(today) + 1
        return counted.copy(streakDay = today, streak = row, bestStreak = maxOf(bestStreak, row))
    }

    /** Another daily goal. If today's count already reaches it, today counts at once. */
    fun withGoal(goal: Int, today: Long): TrainingStats = copy(goal = goal.coerceAtLeast(1)).earn(0, today)

    companion object {
        /** No day yet. */
        const val NEVER = Long.MIN_VALUE / 2

        /** The daily goals the learner can choose from, in exercises per day. */
        val GOALS: List<Int> = listOf(5, 10, 20, 30)
        const val DEFAULT_GOAL = 10
    }
}
