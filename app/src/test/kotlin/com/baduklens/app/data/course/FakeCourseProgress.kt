package com.baduklens.app.data.course

import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The learner's progress for tests: it changes as the real one does, but lives as long as the test. */
internal class FakeCourseProgress(start: CourseProgress = CourseProgress()) : ProgressRepository {
    val now = MutableStateFlow(start)
    override val progress: Flow<CourseProgress> = now

    override suspend fun markDone(lessonId: String) = now.update { it.copy(done = it.done + lessonId) }

    override suspend fun chooseLevel(level: CourseLevel) = now.update { it.copy(level = level) }

    override suspend fun saveExam(examId: String, score: ExamScore) = now.update {
        if (score.isBetterThan(it.exams[examId])) it.copy(exams = it.exams + (examId to score)) else it
    }

    companion object {
        /** A beginner who has finished the lessons [done]. */
        fun beginner(vararg done: String) = FakeCourseProgress(CourseProgress(done = done.toSet(), level = CourseLevel.BEGINNER))
    }
}
