package com.baduklens.app.data.training

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.preferencesOf
import com.baduklens.core.training.Review
import com.baduklens.core.training.TrainingStats
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingKeysTest {

    @Test
    fun `the training comes back as it was stored`() {
        val progress = TrainingProgress(
            reviews = mapOf("stones/count" to Review(2, 20_003), "first-exam#chase" to Review(1, 20_001)),
            stats = TrainingStats(solved = 57, day = 20_000, solvedOfDay = 7, goal = 20, streakDay = 19_999, streak = 4, bestStreak = 9),
        )
        val stored = mutablePreferencesOf()

        TrainingKeys.write(progress, stored)

        assertEquals(progress, TrainingKeys.read(stored))
    }

    @Test
    fun `with nothing stored the training starts empty, with the usual goal`() {
        assertEquals(TrainingProgress(), TrainingKeys.read(emptyPreferences()))
        assertEquals(TrainingStats.DEFAULT_GOAL, TrainingKeys.read(emptyPreferences()).stats.goal)
    }

    @Test
    fun `an entry that cannot be read is left out, and the others stay`() {
        val stored = setOf("stones/count=2/20003", "no numbers", "box-too-high=9/20003", "no-day=2", "words=x/y", "=1/20003")
        assertEquals(mapOf("stones/count" to Review(2, 20_003)), TrainingKeys.readReviews(stored))
    }

    @Test
    fun `a name may contain the sign that ends it`() {
        val reviews = mapOf("odd=name" to Review(3, 20_010))
        assertEquals(reviews, TrainingKeys.readReviews(TrainingKeys.writeReviews(reviews)))
    }

    @Test
    fun `numbers that make no sense are set right`() {
        val stored = preferencesOf(intPreferencesKey("goal") to 0, intPreferencesKey("solved") to -5, intPreferencesKey("streak") to -1)
        val stats = TrainingKeys.read(stored).stats
        assertEquals(1, stats.goal)
        assertEquals(0, stats.solved)
        assertEquals(0, stats.streak)
    }

    /** These names are on the learners' phones. If this test fails, the change would lose what they have trained. */
    @Test
    fun `exercises are filed under the names the phones have stored`() {
        assertEquals("ladders/first", DrillKeys.ofLesson("ladders", "first"))
        assertEquals("beginner-exam#ladder", DrillKeys.ofExam("beginner-exam", "ladder"))
    }
}
