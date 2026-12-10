package com.baduklens.app.data.training

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.baduklens.core.training.Review
import com.baduklens.core.training.ReviewSchedule
import com.baduklens.core.training.TrainingStats

/**
 * How [TrainingProgress] is stored on the phone: one named value per number, and one text per
 * exercise, "<key>=<box>/<due day>". Never rename a key that has been released - learners would
 * lose their training.
 *
 * The whole file is written again after every answer. That is nothing for the few hundred
 * exercises of the course; with tens of thousands the texts should move to a file of their own.
 */
internal object TrainingKeys {
    private val REVIEWS = stringSetPreferencesKey("reviews")
    private val SOLVED = intPreferencesKey("solved")
    private val DAY = longPreferencesKey("day")
    private val SOLVED_OF_DAY = intPreferencesKey("solved_of_day")
    private val GOAL = intPreferencesKey("goal")
    private val STREAK_DAY = longPreferencesKey("streak_day")
    private val STREAK = intPreferencesKey("streak")
    private val BEST_STREAK = intPreferencesKey("best_streak")

    /** Builds the progress from what is stored; anything missing or unreadable gets its default. */
    fun read(stored: Preferences): TrainingProgress {
        val defaults = TrainingStats()
        val stats = TrainingStats(
            solved = (stored[SOLVED] ?: 0).coerceAtLeast(0),
            day = stored[DAY] ?: defaults.day,
            solvedOfDay = (stored[SOLVED_OF_DAY] ?: 0).coerceAtLeast(0),
            goal = (stored[GOAL] ?: defaults.goal).coerceAtLeast(1),
            streakDay = stored[STREAK_DAY] ?: defaults.streakDay,
            streak = (stored[STREAK] ?: 0).coerceAtLeast(0),
            bestStreak = (stored[BEST_STREAK] ?: 0).coerceAtLeast(0),
        )
        return TrainingProgress(readReviews(stored[REVIEWS].orEmpty()), stats)
    }

    /** Stores every field of [progress] into [target]. */
    fun write(progress: TrainingProgress, target: MutablePreferences) {
        val stats = progress.stats
        target[REVIEWS] = writeReviews(progress.reviews)
        target[SOLVED] = stats.solved
        target[DAY] = stats.day
        target[SOLVED_OF_DAY] = stats.solvedOfDay
        target[GOAL] = stats.goal
        target[STREAK_DAY] = stats.streakDay
        target[STREAK] = stats.streak
        target[BEST_STREAK] = stats.bestStreak
    }

    fun writeReviews(reviews: Map<String, Review>): Set<String> =
        reviews.map { (key, review) -> "$key=${review.box}/${review.due}" }.toSet()

    /** A text that cannot be read is left out: that exercise is simply asked as a new one. */
    fun readReviews(stored: Set<String>): Map<String, Review> = stored.mapNotNull { text ->
        val key = text.substringBeforeLast('=', "").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val numbers = text.substringAfterLast('=').split('/')
        val box = numbers.getOrNull(0)?.toIntOrNull()?.takeIf { it in ReviewSchedule.FIRST_BOX..ReviewSchedule.LAST_BOX }
        val due = numbers.getOrNull(1)?.toLongOrNull()
        if (box == null || due == null) null else key to Review(box, due)
    }.toMap()
}
