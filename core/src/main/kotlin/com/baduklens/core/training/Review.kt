package com.baduklens.core.training

/**
 * What the daily training remembers about one exercise.
 *
 * @param box how well the learner knows it: 1 = new or just missed ... 5 = known for good.
 * @param due the day it is asked again, counted in days since 1970-01-01 (`LocalDate.toEpochDay()`).
 */
data class Review(val box: Int, val due: Long)

/**
 * The spaced repetition of the daily training. A right answer on the day an exercise is due moves
 * it one box up, and the higher the box, the later it is asked again. A mistake brings it back to
 * the first box.
 *
 * To make the training repeat more or less often, change [DAYS].
 */
object ReviewSchedule {

    const val FIRST_BOX = 1
    const val LAST_BOX = 5

    /** The days until an exercise is asked again, for the boxes 1 to 5. */
    private val DAYS = intArrayOf(1, 3, 7, 16, 35)

    fun daysOf(box: Int): Int = DAYS[box.coerceIn(FIRST_BOX, LAST_BOX) - 1]

    /**
     * What is remembered about an exercise after it was asked on [today].
     *
     * @param before what was remembered until now; `null` for an exercise asked for the first time.
     * @param clean the learner got it right at the first try, without a hint.
     */
    fun after(before: Review?, clean: Boolean, today: Long): Review {
        if (!clean || before == null) return Review(FIRST_BOX, today + daysOf(FIRST_BOX))
        // Asked before its day - the learner trains more than the day asks for, or sits an exam twice:
        // it stays in its box. Knowing something for an hour does not show that it will be known in a month.
        val early = before.due > today
        val box = (if (early) before.box else before.box + 1).coerceIn(FIRST_BOX, LAST_BOX)
        return Review(box, maxOf(before.due, today + daysOf(box)))
    }

    /** An exercise that was never asked is due at once. */
    fun isDue(review: Review?, today: Long): Boolean = review == null || review.due <= today
}
