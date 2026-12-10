package com.baduklens.app.feature.lesson

import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.course.PageStep
import com.baduklens.core.course.PlayStep
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.TapStep

/**
 * Puts a lesson's words and the learner's progress together into what the screen shows.
 *
 * The names of the texts ("text", "ask", "right", "wrong", "wrong.<name>", "hint", "1", "2" ...)
 * are those of the lesson files; see docs/COURSE.md.
 */
internal object LessonUi {

    /** [end] is given once the learner has finished the lesson. */
    fun of(session: LessonSession, texts: LessonTexts, end: LessonEnd? = null): LessonUiState = LessonUiState(
        status = LessonStatus.READY,
        title = texts.title,
        stepNumber = session.index + 1,
        stepCount = session.lesson.steps.size,
        step = stepOf(session) { name -> texts.of(session.step.id, name) },
        end = end,
    )

    /** [text] gives the step's text with a name, or `null` if the lesson has no such text. */
    private fun stepOf(session: LessonSession, text: (String) -> String?): StepUi {
        val step = session.step
        val progress = session.progress
        val solved = session.verdict == Verdict.RIGHT
        val hint = text("hint")
        return StepUi(
            kind = kindOf(step),
            title = text("title").takeIf { step is PageStep },
            text = text(if (step is PageStep) "text" else "ask").orEmpty(),
            board = LessonBoards.of(step, progress),
            learnerPlays = (step as? PlayStep)?.diagram?.position?.toPlay,
            options = optionsOf(step, progress, text),
            feedback = feedbackOf(session, text),
            moveNotAllowed = (progress as? StepProgress.Play)?.play?.notAllowed != null,
            answerShown = !solved && isRevealed(progress),
            hint = hint.takeIf { session.hintShown },
            canAskForHint = hint != null && !session.hintShown && !solved,
            canGoBack = !session.isFirstStep,
            canGoOn = session.canGoOn,
            isLast = session.isLastStep,
        )
    }

    private fun kindOf(step: LessonStep): StepKind = when (step) {
        is PageStep -> StepKind.PAGE
        is PlayStep -> StepKind.PLAY
        is QuizStep -> StepKind.QUIZ
        is TapStep -> StepKind.TAP
    }

    private fun isRevealed(progress: StepProgress): Boolean = when (progress) {
        is StepProgress.Tap -> progress.revealed
        is StepProgress.Play -> progress.revealed
        else -> false
    }

    private fun optionsOf(step: LessonStep, progress: StepProgress, text: (String) -> String?): List<OptionUi> {
        if (step !is QuizStep || progress !is StepProgress.Quiz) return emptyList()
        val solved = progress.chosen == step.answer
        return (1..step.options).map { number ->
            val mark = when {
                number != progress.chosen -> OptionMark.NONE
                solved -> OptionMark.RIGHT
                else -> OptionMark.WRONG
            }
            // After the right answer nothing can be chosen any more; a wrong answer cannot be chosen twice in a row.
            OptionUi(number, text("$number").orEmpty(), mark, enabled = !solved && mark == OptionMark.NONE)
        }
    }

    private fun feedbackOf(session: LessonSession, text: (String) -> String?): Feedback? {
        val verdict = session.verdict ?: return null
        if (verdict == Verdict.RIGHT) return Feedback(isRight = true, text = text("right").orEmpty())
        return when (val progress = session.progress) {
            is StepProgress.Play -> {
                // A mistake the lesson knows by name has its own explanation.
                val named = progress.play.wrongName?.let { text("wrong.$it") }
                Feedback(false, named ?: text("wrong").orEmpty(), canRetry = true, canShowAnswer = !progress.revealed)
            }
            // After a wrong tap the learner simply taps again; after a wrong answer they choose another one.
            is StepProgress.Tap -> Feedback(false, text("wrong").orEmpty(), canShowAnswer = !progress.revealed)
            else -> Feedback(false, text("wrong").orEmpty())
        }
    }
}
