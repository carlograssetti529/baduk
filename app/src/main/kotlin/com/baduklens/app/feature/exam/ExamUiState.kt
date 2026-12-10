package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.ExamScore
import com.baduklens.app.feature.lesson.StepUi

/** What the exam screen shows. [ExamUi] builds it. */
data class ExamUiState(
    val status: ExamStatus = ExamStatus.LOADING,
    /** The exam's title. The level test has none here: the screen has words for it. */
    val title: String = "",
    val isLevelTest: Boolean = false,
    /** Before the first question: what the exam is. */
    val intro: ExamIntro? = null,
    /** The question on the screen, counted from 1, and the most questions the sitting asks. */
    val questionNumber: Int = 0,
    val questionCount: Int = 0,
    val question: StepUi? = null,
    /** After the last question: how it went. */
    val result: ExamResultUi? = null,
)

enum class ExamStatus {
    LOADING,
    INTRO,
    QUESTIONS,
    RESULT,

    /** The course has no such exam, or its files cannot be read. */
    MISSING,
}

data class ExamIntro(
    val about: String,
    val questions: Int,
    /** Right answers needed to pass; 0 for the level test. */
    val needed: Int,
    val isLevelTest: Boolean,
    /** The learner's best sitting so far; `null` if there is none. */
    val best: ExamScore? = null,
)

data class ExamResultUi(
    val right: Int,
    val of: Int,
    val needed: Int,
    /** `null` after a level test. */
    val passed: Boolean?,
    /** Lessons to look at again: those of the questions answered wrong. */
    val repeat: List<LessonLink> = emptyList(),
    /** After a level test: the level that fits the learner. */
    val level: LevelAdvice? = null,
)

data class LessonLink(val id: String, val title: String)

/** [topOfCourse]: the learner answered the questions of every level well. */
data class LevelAdvice(val name: String, val topOfCourse: Boolean, val rows: List<LevelRow>)

/** One level of a level test: its name and the right answers. */
data class LevelRow(val name: String, val right: Int, val of: Int, val enough: Boolean)
