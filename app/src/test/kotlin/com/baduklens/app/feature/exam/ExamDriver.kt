package com.baduklens.app.feature.exam

import com.baduklens.app.feature.exam.ExamFixtures.at
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.Assert.assertTrue

/*
 * A learner at the exam screen, for the tests: these functions drive the view model the way the
 * screen does. They know the questions of [ExamFixtures].
 */

/** Answers the question on the screen - rightly or not - the way a learner does: by its words. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.answer(model: ExamViewModel, rightly: Boolean) {
    when (val ask = model.state.value.question!!.text) {
        "How many?" -> model.onChoose(if (rightly) 2 else 1)
        "Deep?" -> model.onChoose(if (rightly) 1 else 2)
        "Deeper?" -> model.onChoose(if (rightly) 2 else 1)
        "Tap it." -> model.onBoardTap(at(if (rightly) "E4" else "A9"))
        "Take the stone." -> model.onBoardTap(at(if (rightly) "E3" else "A9"))
        "Take two stones." -> {
            model.onBoardTap(at(if (rightly) "C2" else "D1"))
            advanceTimeBy(1_000) // the exam's reply appears after a moment
            if (rightly) model.onBoardTap(at("E1"))
        }
        else -> error("a question the test does not know: $ask")
    }
    advanceTimeBy(1_000)
}

/** Sits the whole exam. [rightly] says for every question, by its number from 1, how it is answered. */
internal fun TestScope.sit(model: ExamViewModel, rightly: (Int) -> Boolean) {
    model.onStart()
    while (model.state.value.status == ExamStatus.QUESTIONS) {
        answer(model, rightly(model.state.value.questionNumber))
        assertTrue("an answered question lets the learner go on", model.state.value.question!!.canGoOn)
        model.onNext()
    }
}
