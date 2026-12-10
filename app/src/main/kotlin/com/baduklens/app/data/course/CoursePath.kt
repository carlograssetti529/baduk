package com.baduklens.app.data.course

import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.CourseOutline
import com.baduklens.core.course.LevelOutline

/** Where the learner stands in the course, worked out from the table of contents and the progress. */
object CoursePath {

    /**
     * The lesson to take next: the first unfinished one from the learner's level on. If all of those
     * are done, the first unfinished one of the easier levels. `null` when every lesson is done.
     */
    fun nextLesson(outline: CourseOutline, progress: CourseProgress): String? {
        val all = outline.lessonIds
        val firstOfLevel = progress.level?.let(outline::level)?.lessonIds?.firstOrNull()
        val start = all.indexOf(firstOfLevel).coerceAtLeast(0)
        return (all.drop(start) + all.take(start)).firstOrNull { it !in progress.done }
    }

    /** The level the learner is working on: that of the next lesson, else the one they picked, else the first. */
    fun currentLevel(outline: CourseOutline, progress: CourseProgress): CourseLevel? =
        nextLesson(outline, progress)?.let(outline::levelOf) ?: progress.level ?: outline.levels.firstOrNull()?.level

    /** How many lessons of [level] the learner has finished. */
    fun doneIn(level: LevelOutline, progress: CourseProgress): Int = level.lessonIds.count { it in progress.done }
}
