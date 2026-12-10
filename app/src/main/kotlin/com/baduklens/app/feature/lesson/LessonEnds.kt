package com.baduklens.app.feature.lesson

import com.baduklens.app.data.course.CourseRepository

/** Works out what the learner is offered after the last step of a lesson. */
internal object LessonEnds {

    /** [lessonTitle] and the other words are in [language] ("en", "es", "ko"). */
    suspend fun of(course: CourseRepository, lessonId: String, lessonTitle: String, language: String): LessonEnd {
        val outline = course.outline()
        val nextId = outline.after(lessonId)
        // A lesson that opens a new level is announced with the level's name.
        val newLevel = nextId?.let(outline::levelOf)?.takeIf { it != outline.levelOf(lessonId) }
        return LessonEnd(
            lessonTitle = lessonTitle,
            nextId = nextId,
            nextTitle = nextId?.let { course.texts(it, language)?.title }.orEmpty(),
            newLevel = newLevel?.let { course.names(language).level(it) },
        )
    }
}
