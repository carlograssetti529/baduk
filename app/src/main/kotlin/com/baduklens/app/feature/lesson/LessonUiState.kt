package com.baduklens.app.feature.lesson

import com.baduklens.core.model.Stone

/** What the lesson screen shows. [LessonUi] builds it from the lesson, its words and the learner's progress. */
data class LessonUiState(
    val status: LessonStatus = LessonStatus.LOADING,
    /** The lesson's title. */
    val title: String = "",
    /** The step on the screen, counted from 1, and how many steps the lesson has. */
    val stepNumber: Int = 0,
    val stepCount: Int = 0,
    val step: StepUi? = null,
    /** Set once the learner has finished the lesson: what comes next. */
    val end: LessonEnd? = null,
)

enum class LessonStatus {
    LOADING,
    READY,

    /** The course has no such lesson, or its files cannot be read. */
    MISSING,
}

enum class StepKind { PAGE, PLAY, QUIZ, TAP }

/** One step of a lesson, ready to be drawn. */
data class StepUi(
    val kind: StepKind,
    /** A page's headline; `null` if it has none, and for exercises. */
    val title: String?,
    /** A page's text, or the question of an exercise. Paragraphs are separated by an empty line. */
    val text: String,
    /** `null` for a step without a board. */
    val board: LessonBoard?,
    /** In a problem: the colour the learner plays. */
    val learnerPlays: Stone? = null,
    /** The answers of a quiz. */
    val options: List<OptionUi> = emptyList(),
    /** The verdict on the learner's answer, with the lesson's words about it. */
    val feedback: Feedback? = null,
    /** The learner tapped a point where the rules allow no stone. */
    val moveNotAllowed: Boolean = false,
    /** The answer is marked on the board, because the learner asked for it. */
    val answerShown: Boolean = false,
    /** The step's hint, once the learner asked for it. */
    val hint: String? = null,
    /** The step has a hint that is not shown yet. */
    val canAskForHint: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoOn: Boolean = false,
    /** The last step of the lesson: "Next" becomes "Finish". */
    val isLast: Boolean = false,
    /** In an exam: the learner may say "I don't know" instead of answering. */
    val canSkip: Boolean = false,
)

/** One answer of a quiz. [number] counts from 1. */
data class OptionUi(val number: Int, val text: String, val mark: OptionMark = OptionMark.NONE, val enabled: Boolean = true)

enum class OptionMark { NONE, RIGHT, WRONG }

/** What the lesson says about the learner's answer, and what the learner can do about a wrong one. */
data class Feedback(
    val isRight: Boolean,
    val text: String,
    val canRetry: Boolean = false,
    val canShowAnswer: Boolean = false,
)

/** Shown after the last step. */
data class LessonEnd(
    val lessonTitle: String,
    /** The lesson that follows; `null` after the last lesson of the course. */
    val nextId: String? = null,
    val nextTitle: String = "",
    /** The name of the next lesson's level, if the next lesson is the first one of a new level. */
    val newLevel: String? = null,
)
