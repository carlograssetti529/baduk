package com.baduklens.app.feature.training

import com.baduklens.app.feature.training.TrainingFixtures.at
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.Assert.assertFalse

/*
 * A learner at the training screen, for the tests: these functions drive the view model the way
 * the screen does. They know the exercises of [TrainingFixtures] by their words.
 */

/** The words of the exercises that are questions of the exam: they have one try. */
internal val EXAM_QUESTIONS = setOf("How many?", "Tap it.", "Take the stone.", "Take two stones.")

/** The question of the exercise on the screen. */
internal val TrainingViewModel.asked: String
    get() = state.value.exercise!!.text

/** Answers the exercise on the screen at the first try, the way a learner does: by its words. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.answer(model: TrainingViewModel, rightly: Boolean = true) {
    when (val ask = model.asked) {
        "One and one?" -> model.onChoose(if (rightly) 1 else 2)
        "How many liberties?", "How many?" -> model.onChoose(if (rightly) 2 else 1)
        "Tap the weak stone.", "Tap it." -> model.onBoardTap(at(if (rightly) "E4" else "A9"))
        "Take the white stone.", "Take the stone." -> model.onBoardTap(at(if (rightly) "E3" else "A9"))
        "Take two stones." -> {
            model.onBoardTap(at(if (rightly) "C2" else "D1"))
            advanceTimeBy(1_000) // the reply appears after a moment
            if (rightly) model.onBoardTap(at("E1"))
        }
        else -> error("an exercise the test does not know: $ask")
    }
    advanceTimeBy(1_000)
}

/** Gets the exercise on the screen wrong. An exercise of a lesson has to be solved after that. */
internal fun TestScope.miss(model: TrainingViewModel) {
    val ofLesson = model.asked !in EXAM_QUESTIONS
    answer(model, rightly = false)
    if (ofLesson) {
        assertFalse("an exercise of a lesson has to be solved", model.state.value.exercise!!.canGoOn)
        model.onRetry()
        answer(model)
    }
}

/** Goes through the rest of the session with right answers, up to the result. */
internal fun TestScope.finish(model: TrainingViewModel) {
    while (model.state.value.status == TrainingStatus.EXERCISES) {
        if (!model.state.value.exercise!!.canGoOn) answer(model)
        model.onNext()
    }
}
