package com.baduklens.app.data.training

import com.baduklens.core.training.Review
import com.baduklens.core.training.TrainingStats
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingChangesTest {

    private val today = 20_000L

    @Test
    fun `results are scheduled anew, and solved exercises count for the day`() {
        val before = TrainingProgress(reviews = mapOf("known" to Review(2, today), "other" to Review(4, today + 9)))

        val after = TrainingChanges.record(before, mapOf("known" to true, "missed" to false, "new" to true), solved = 2, today)

        assertEquals(
            mapOf(
                "known" to Review(3, today + 7),
                "other" to Review(4, today + 9),
                "missed" to Review(1, today + 1),
                "new" to Review(1, today + 1),
            ),
            after.reviews,
        )
        assertEquals(2, after.stats.solvedOn(today))
        assertEquals(2, after.stats.solved)
    }

    @Test
    fun `solved exercises without results only count`() {
        val before = TrainingProgress(reviews = mapOf("known" to Review(2, today)), stats = TrainingStats(goal = 5))

        val after = TrainingChanges.record(before, emptyMap(), solved = 5, today)

        assertEquals(before.reviews, after.reviews)
        assertEquals(1, after.stats.streakOn(today))
    }

    @Test
    fun `the fake of the tests changes as the real training does`() = runBlocking {
        val fake = FakeTraining()
        fake.record(mapOf("a" to false), solved = 3, today)
        fake.setGoal(3, today)
        assertEquals(Review(1, today + 1), fake.now.value.reviews["a"])
        assertEquals("the new goal is reached already, so today counts at once", 1, fake.now.value.stats.streakOn(today))
    }
}
