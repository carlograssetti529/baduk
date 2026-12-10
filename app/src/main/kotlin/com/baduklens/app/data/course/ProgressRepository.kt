package com.baduklens.app.data.course

import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.flow.Flow

/** What the learner has done in the course so far. */
data class CourseProgress(
    /** The lessons the learner has finished, by their ids. */
    val done: Set<String> = emptySet(),
    /** The level the learner picked to work on; `null` until they pick one. */
    val level: CourseLevel? = null,
    /** The learner's best sitting of every exam they have taken, by the exam's id. */
    val exams: Map<String, ExamScore> = emptyMap(),
)

/** Remembers the learner's [CourseProgress] between visits. */
interface ProgressRepository {

    /** The current progress. Emits again after every change. */
    val progress: Flow<CourseProgress>

    suspend fun markDone(lessonId: String)

    suspend fun chooseLevel(level: CourseLevel)

    /** Remembers a sitting of an exam, if it is the learner's best one so far. */
    suspend fun saveExam(examId: String, score: ExamScore)
}
