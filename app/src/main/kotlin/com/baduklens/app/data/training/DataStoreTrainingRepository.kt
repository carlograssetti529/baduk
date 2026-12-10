package com.baduklens.app.data.training

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.baduklens.core.training.ReviewSchedule
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The training has its own file, apart from the settings and the course progress, in the app's private storage. */
private val Context.trainingStore: DataStore<Preferences> by preferencesDataStore(name = "training")

/** [TrainingRepository] that keeps the training in a Jetpack DataStore file. */
internal class DataStoreTrainingRepository(private val context: Context) : TrainingRepository {

    override val progress: Flow<TrainingProgress> = context.trainingStore.data
        // An unreadable file must not break the app: start again with nothing remembered.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(TrainingKeys::read)
        .distinctUntilChanged()

    override suspend fun record(results: Map<String, Boolean>, solved: Int, today: Long) {
        if (results.isEmpty() && solved <= 0) return
        context.trainingStore.edit { stored -> TrainingKeys.write(TrainingChanges.record(TrainingKeys.read(stored), results, solved, today), stored) }
    }

    override suspend fun setGoal(goal: Int, today: Long) {
        context.trainingStore.edit { stored ->
            val before = TrainingKeys.read(stored)
            TrainingKeys.write(before.copy(stats = before.stats.withGoal(goal, today)), stored)
        }
    }
}

/** What an event of the training changes. Apart from the storage, so that it is tested without a phone. */
internal object TrainingChanges {

    /** See [TrainingRepository.record]. */
    fun record(before: TrainingProgress, results: Map<String, Boolean>, solved: Int, today: Long): TrainingProgress {
        val reviews = before.reviews + results.mapValues { (key, clean) -> ReviewSchedule.after(before.reviews[key], clean, today) }
        return TrainingProgress(reviews, before.stats.earn(solved, today))
    }
}
