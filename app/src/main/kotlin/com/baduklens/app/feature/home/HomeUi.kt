package com.baduklens.app.feature.home

import com.baduklens.app.data.course.CoursePath
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.course.CourseRepository

/** Puts the course, its words and the learner's progress together into what the home screen shows. */
internal object HomeUi {

    /** [language] is the language of the words: "en", "es" or "ko". */
    suspend fun of(course: CourseRepository, language: String, progress: CourseProgress): HomeUiState {
        val outline = course.outline()
        if (outline.levels.isEmpty()) return HomeUiState(HomeStatus.NO_COURSE)
        val names = course.names(language)
        val hasLevelTest = outline.examIds.isNotEmpty()

        if (progress.level == null) {
            val offers = outline.levels.map { LevelOffer(it.level, names.level(it.level) ?: it.level.id, names.levelAbout(it.level).orEmpty()) }
            return HomeUiState(HomeStatus.CHOOSE_LEVEL, levels = offers, hasLevelTest = hasLevelTest)
        }

        val nextId = CoursePath.nextLesson(outline, progress)
        val level = CoursePath.currentLevel(outline, progress)?.let(outline::level) ?: outline.levels.first()
        val next = nextId?.let { id ->
            val texts = course.texts(id, language)
            NextLesson(id, texts?.title ?: id, texts?.about.orEmpty())
        }
        val place = LearnerPlace(
            levelName = names.level(level.level) ?: level.level.id,
            done = CoursePath.doneIn(level, progress),
            total = level.lessonIds.size,
            next = next,
        )
        return HomeUiState(HomeStatus.LEARNING, place = place, hasLevelTest = hasLevelTest)
    }
}
