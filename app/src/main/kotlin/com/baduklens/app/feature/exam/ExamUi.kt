package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.feature.lesson.Feedback
import com.baduklens.app.feature.lesson.LessonBoard
import com.baduklens.app.feature.lesson.LessonBoards
import com.baduklens.app.feature.lesson.OptionMark
import com.baduklens.app.feature.lesson.OptionUi
import com.baduklens.app.feature.lesson.StepKind
import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.app.feature.lesson.StepUi
import com.baduklens.app.feature.lesson.Verdict
import com.baduklens.core.course.ExamChecks
import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.course.PlayStep
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.TapStep

/**
 * Puts an exam's words and the learner's answers together into what the screen shows. A question
 * is drawn by the same parts as a step of a lesson, so it is described as a [StepUi].
 */
internal object ExamUi {

    /** The question on the screen. [texts] are the words of the exam the question is from. */
    fun question(session: ExamSession, texts: LessonTexts?): StepUi {
        val step = session.current.question.step
        val verdict = session.verdict
        fun text(name: String): String = texts?.of(step.id, name).orEmpty()
        return StepUi(
            kind = when (step) {
                is QuizStep -> StepKind.QUIZ
                is TapStep -> StepKind.TAP
                else -> StepKind.PLAY
            },
            title = null,
            text = text(ExamChecks.ASK),
            board = boardOf(session, verdict),
            learnerPlays = (step as? PlayStep)?.diagram?.position?.toPlay,
            options = optionsOf(step, session, ::text),
            // One try: the verdict comes with the explanation, and there is nothing to try again.
            feedback = verdict?.let { Feedback(isRight = it == Verdict.RIGHT, text = text(ExamChecks.EXPLAIN)) },
            moveNotAllowed = (session.progress as? StepProgress.Play)?.play?.notAllowed != null,
            answerShown = verdict == Verdict.WRONG && step is TapStep,
            canGoOn = verdict != null,
            isLast = session.isOver,
            canSkip = !session.isAnswered,
        )
    }

    /** The board as a lesson draws it; after a wrong move the right one gets a ring. */
    private fun boardOf(session: ExamSession, verdict: Verdict?): LessonBoard? {
        val board = LessonBoards.of(session.current.question.step, session.progress) ?: return null
        val missed = session.missed?.takeIf { verdict == Verdict.WRONG } ?: return board
        return board.copy(decorations = board.decorations.copy(attention = board.decorations.attention + missed))
    }

    /** Once the question is answered, the right answer is marked - and the learner's, if it was another one. */
    private fun optionsOf(step: LessonStep, session: ExamSession, text: (String) -> String): List<OptionUi> {
        if (step !is QuizStep) return emptyList()
        val chosen = (session.progress as? StepProgress.Quiz)?.chosen
        return (1..step.options).map { number ->
            val mark = when {
                !session.isAnswered -> OptionMark.NONE
                number == step.answer -> OptionMark.RIGHT
                number == chosen -> OptionMark.WRONG
                else -> OptionMark.NONE
            }
            OptionUi(number, text("$number"), mark, enabled = !session.isAnswered)
        }
    }

    /** The result page. The names of levels and lessons are in [language] ("en", "es", "ko"). */
    suspend fun result(course: CourseRepository, language: String, paper: ExamPaper, outcome: ExamOutcome): ExamResultUi {
        val names = course.names(language)
        val level = outcome.level?.let { fits ->
            LevelAdvice(
                name = names.level(fits) ?: fits.id,
                topOfCourse = outcome.perLevel.size == paper.pools.size && outcome.perLevel.all { it.right >= paper.needed },
                rows = outcome.perLevel.map { LevelRow(names.level(it.level) ?: it.level.id, it.right, it.of, enough = it.right >= paper.needed) },
            )
        }
        return ExamResultUi(
            right = outcome.right,
            of = outcome.of,
            needed = outcome.needed,
            passed = outcome.passed,
            repeat = outcome.repeat.map { id -> LessonLink(id, course.texts(id, language)?.title ?: id) },
            level = level,
        )
    }
}
