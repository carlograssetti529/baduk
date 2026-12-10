package com.baduklens.app.feature.training

import com.baduklens.app.data.training.TrainingProgress
import com.baduklens.app.feature.exam.ExamUi
import com.baduklens.app.feature.lesson.LessonUi
import com.baduklens.app.feature.lesson.StepUi
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.training.DrillPicker

/** Puts a training session, the words of its exercises and the learner's numbers together into what the screen shows. */
internal object TrainingUi {

    /** @param words the words of the lessons and exams the exercises are from, by [DrillItem.wordsKey]. */
    fun exercises(session: TrainingSession, words: Map<String, LessonTexts>): TrainingUiState = TrainingUiState(
        status = TrainingStatus.EXERCISES,
        number = session.index + 1,
        count = session.queue.size,
        exercise = exercise(session.run, words[session.run.item.wordsKey], session.isLastItem),
        own = session.run.item.own?.let(OwnGameDrill::note),
    )

    /**
     * The exercise as its lesson or its exam shows it; only the buttons under it are those of the
     * training. A position from the learner's own game is shown like a question of an exam, with
     * the marks of the game on its board; its words are made on the screen (see `OwnGameWords.kt`).
     */
    fun exercise(run: DrillRun, texts: LessonTexts?, isLast: Boolean): StepUi = when (run) {
        is LessonRun -> LessonUi.of(run.session, texts ?: NO_WORDS).step!!.copy(canGoBack = false, isLast = isLast)
        is ExamRun -> {
            val asked = ExamUi.question(run.session, texts).copy(isLast = isLast)
            run.item.own?.let { OwnGameDrill.shown(asked, it) } ?: asked
        }
    }

    /**
     * The page after the last exercise.
     *
     * @param deck the keys of everything the training can ask this learner.
     * @param progress the learner's numbers as they are now, this session included.
     */
    fun end(session: TrainingSession, deck: List<String>, progress: TrainingProgress, today: Long): TrainingUiState {
        val stats = progress.stats
        val end = TrainingEnd(
            right = session.rightAtFirstTry,
            of = session.results.size,
            today = stats.solvedOn(today),
            goal = stats.goal,
            streak = stats.streakOn(today),
            waiting = DrillPicker.waiting(deck, progress.reviews, today),
        )
        return TrainingUiState(TrainingStatus.END, number = session.queue.size, count = session.queue.size, end = end)
    }

    private val NO_WORDS: LessonTexts = LessonTexts.parse("", "no words")
}
