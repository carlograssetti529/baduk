package com.baduklens.core.training

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingStatsTest {

    private val monday = 20_000L
    private val fresh = TrainingStats(goal = 10)

    @Test
    fun `a new learner has solved nothing and has no days in a row`() {
        assertEquals(0, fresh.solvedOn(monday))
        assertEquals(0, fresh.streakOn(monday))
        assertFalse(fresh.goalReachedOn(monday))
    }

    @Test
    fun `exercises of one day add up, and a new day starts at nothing`() {
        val stats = fresh.earn(4, monday).earn(3, monday)
        assertEquals(7, stats.solvedOn(monday))
        assertEquals(0, stats.solvedOn(monday + 1))
        assertEquals(7, stats.earn(2, monday + 1).solved - 2)
        assertEquals(2, stats.earn(2, monday + 1).solvedOn(monday + 1))
    }

    @Test
    fun `reaching the goal starts a row of days, once a day`() {
        val reached = fresh.earn(10, monday)
        assertTrue(reached.goalReachedOn(monday))
        assertEquals(1, reached.streakOn(monday))
        assertEquals(1, reached.earn(25, monday).streakOn(monday))
    }

    @Test
    fun `the row grows day by day and still stands on the morning after`() {
        val threeDays = fresh.earn(10, monday).earn(10, monday + 1).earn(12, monday + 2)
        assertEquals(3, threeDays.streakOn(monday + 2))
        assertEquals(3, threeDays.streakOn(monday + 3)) // today is not over yet
        assertEquals(3, threeDays.bestStreak)
    }

    @Test
    fun `a day without the goal ends the row, and the best row is kept`() {
        val threeDays = fresh.earn(10, monday).earn(10, monday + 1).earn(10, monday + 2)
        assertEquals(0, threeDays.streakOn(monday + 4))
        val again = threeDays.earn(4, monday + 3).earn(10, monday + 5)
        assertEquals(1, again.streakOn(monday + 5))
        assertEquals(3, again.bestStreak)
    }

    @Test
    fun `a day below the goal does not count`() {
        val stats = fresh.earn(10, monday).earn(9, monday + 1)
        assertEquals(1, stats.streakOn(monday + 1)) // yesterday's row still stands
        assertEquals(0, stats.streakOn(monday + 2))
    }

    @Test
    fun `a smaller goal counts today at once if today already reaches it`() {
        val stats = fresh.earn(6, monday)
        assertEquals(0, stats.streakOn(monday))
        val easier = stats.withGoal(5, monday)
        assertEquals(5, easier.goal)
        assertEquals(1, easier.streakOn(monday))
        assertEquals(6, easier.solved)
    }

    @Test
    fun `the default goal is one of the goals on offer`() {
        assertTrue(TrainingStats.DEFAULT_GOAL in TrainingStats.GOALS)
        assertEquals(TrainingStats.DEFAULT_GOAL, TrainingStats().goal)
    }
}
