package com.baduklens.app.feature.learn

import com.baduklens.app.data.course.CoursePath
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.core.course.CourseLevel

/** Puts the course, its words and the learner's progress together into the list of lessons. */
internal object LearnUi {

    /**
     * @param language the language of the words: "en", "es" or "ko".
     * @param picked the level the learner chose to look at; `null` shows the level they are working on.
     */
    suspend fun of(course: CourseRepository, language: String, picked: CourseLevel?, progress: CourseProgress): LearnUiState {
        val outline = course.outline()
        val wanted = picked ?: CoursePath.currentLevel(outline, progress)
        val shown = wanted?.let(outline::level) ?: outline.levels.firstOrNull() ?: return LearnUiState(LearnStatus.MISSING)
        val names = course.names(language)
        val next = CoursePath.nextLesson(outline, progress)

        var number = 0
        val chapters = shown.chapters.map { chapter ->
            val lessons = chapter.lessons.map { id ->
                val texts = course.texts(id, language)
                LessonRow(id, ++number, texts?.title ?: id, texts?.about.orEmpty(), done = id in progress.done, isNext = id == next)
            }
            ChapterUi(chapter.id, names.chapter(chapter.id) ?: chapter.id, lessons)
        }
        return LearnUiState(
            status = LearnStatus.READY,
            levels = outline.levels.map { LevelChoice(it.level, names.level(it.level) ?: it.level.id) },
            level = shown.level,
            about = names.levelAbout(shown.level).orEmpty(),
            done = CoursePath.doneIn(shown, progress),
            total = shown.lessonIds.size,
            chapters = chapters,
            exam = shown.exam?.let { examRow(course, it, language, progress) },
        )
    }

    private suspend fun examRow(course: CourseRepository, id: String, language: String, progress: CourseProgress): ExamRow? {
        val exam = course.exam(id) ?: return null
        val texts = course.examTexts(id, language)
        return ExamRow(id, texts?.title ?: id, texts?.about.orEmpty(), exam.asked, exam.neededOf(exam.asked), progress.exams[id])
    }
}
