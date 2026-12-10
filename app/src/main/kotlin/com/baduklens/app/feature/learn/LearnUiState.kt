package com.baduklens.app.feature.learn

import com.baduklens.app.data.course.ExamScore
import com.baduklens.core.course.CourseLevel

/** What the list of lessons shows. [LearnUi] builds it from the course and the learner's progress. */
data class LearnUiState(
    val status: LearnStatus = LearnStatus.LOADING,
    /** The levels of the course to choose from, easiest first. */
    val levels: List<LevelChoice> = emptyList(),
    /** The level whose lessons are listed. */
    val level: CourseLevel? = null,
    /** One sentence about that level: what it teaches, and whom it is for. */
    val about: String = "",
    /** How many of the level's lessons the learner has finished, and how many it has. */
    val done: Int = 0,
    val total: Int = 0,
    val chapters: List<ChapterUi> = emptyList(),
    /** The exam at the end of the level; `null` if the level has none. */
    val exam: ExamRow? = null,
)

enum class LearnStatus {
    LOADING,
    READY,

    /** The course's files cannot be read. */
    MISSING,
}

data class LevelChoice(val level: CourseLevel, val name: String)

/** The exam of a level in the list: what it asks, and the learner's best sitting so far. */
data class ExamRow(
    val id: String,
    val title: String,
    val about: String,
    /** How many questions a sitting asks, and how many right answers pass it. */
    val questions: Int,
    val needed: Int,
    val best: ExamScore? = null,
)

/** A group of lessons about one subject. */
data class ChapterUi(val id: String, val name: String, val lessons: List<LessonRow>)

/** One lesson in the list. [number] is its place in the level, starting at 1. */
data class LessonRow(
    val id: String,
    val number: Int,
    val title: String,
    /** One sentence about the lesson. */
    val about: String,
    val done: Boolean,
    /** The lesson the learner should take next. */
    val isNext: Boolean,
)
