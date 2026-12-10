package com.baduklens.app.data.course

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.baduklens.core.course.CourseLevel
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The learner's progress has its own file, apart from the settings, in the app's private storage. */
private val Context.courseStore: DataStore<Preferences> by preferencesDataStore(name = "course")

/** [ProgressRepository] that keeps the progress in a Jetpack DataStore file. */
internal class DataStoreProgressRepository(private val context: Context) : ProgressRepository {

    override val progress: Flow<CourseProgress> = context.courseStore.data
        // An unreadable file must not break the app: start again with nothing done.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { stored ->
            CourseProgress(
                done = stored[DONE].orEmpty(),
                level = stored[LEVEL]?.let(CourseLevel::withId),
                exams = ExamScore.readAll(stored[EXAMS].orEmpty()),
            )
        }
        .distinctUntilChanged()

    override suspend fun markDone(lessonId: String) {
        context.courseStore.edit { stored -> stored[DONE] = stored[DONE].orEmpty() + lessonId }
    }

    override suspend fun chooseLevel(level: CourseLevel) {
        context.courseStore.edit { stored -> stored[LEVEL] = level.id }
    }

    override suspend fun saveExam(examId: String, score: ExamScore) {
        context.courseStore.edit { stored ->
            val before = ExamScore.readAll(stored[EXAMS].orEmpty())
            if (score.isBetterThan(before[examId])) stored[EXAMS] = ExamScore.writeAll(before + (examId to score))
        }
    }

    private companion object {
        val DONE = stringSetPreferencesKey("done_lessons")
        val EXAMS = stringSetPreferencesKey("exam_scores")
        val LEVEL = stringPreferencesKey("level")
    }
}
