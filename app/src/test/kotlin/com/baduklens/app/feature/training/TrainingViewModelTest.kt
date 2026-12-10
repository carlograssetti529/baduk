package com.baduklens.app.feature.training

import com.baduklens.app.data.course.FakeCourseProgress
import com.baduklens.app.data.play.FakeMistakeBook
import com.baduklens.app.data.training.FakeTraining
import com.baduklens.app.data.training.TrainingProgress
import com.baduklens.app.feature.training.TrainingFixtures.TODAY
import com.baduklens.app.feature.training.TrainingFixtures.at
import com.baduklens.core.training.Review
import com.baduklens.core.training.TrainingStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The training screen from the first exercise to the result, without a device: the view model is driven as the screen drives it. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private var training = FakeTraining()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** The view model for a learner who has finished the lessons [done], with the screen watching it in English. */
    private fun TestScope.open(vararg done: String): TrainingViewModel {
        val model = TrainingViewModel(TrainingFixtures.repository(), FakeCourseProgress.beginner(*done), training, FakeMistakeBook(), { TODAY }, { 7L })
        backgroundScope.launch(dispatcher) { model.state.collect {} }
        model.onLanguage("en")
        return model
    }

    @Test
    fun `a learner who has finished no lesson is told that there is nothing to train`() = runTest(dispatcher) {
        assertEquals(TrainingUiState(TrainingStatus.EMPTY), open().state.value)
    }

    @Test
    fun `a session asks the exercises of the finished lessons`() = runTest(dispatcher) {
        val state = open("numbers").state.value
        assertEquals(TrainingStatus.EXERCISES, state.status)
        assertEquals(1, state.number)
        assertEquals("the lesson's exercise and the exam's question about the lesson", 2, state.count)
        assertTrue(state.exercise!!.text in setOf("One and one?", "How many?"))
        assertFalse("an exercise before the last one ends with \"Next\"", state.exercise!!.isLast)
        assertFalse("there is no way back to an exercise", state.exercise!!.canGoBack)
    }

    @Test
    fun `a session takes what the learner has, up to its size`() = runTest(dispatcher) {
        // Eight exercises are all this course has: fewer than a session can hold.
        assertEquals(8, open("numbers", "stones").state.value.count)
    }

    @Test
    fun `every answer is remembered at once`() = runTest(dispatcher) {
        val model = open("numbers")
        answer(model)
        // "Next" has not been tapped: leaving the training now loses nothing.
        assertEquals(listOf(Review(box = 1, due = TODAY + 1)), training.now.value.reviews.values.toList())
        assertEquals(1, training.now.value.stats.solvedOn(TODAY))
    }

    @Test
    fun `after the last exercise comes the result`() = runTest(dispatcher) {
        val model = open("numbers")
        answer(model)
        model.onNext()
        assertTrue("the last exercise ends with \"Finish\"", model.state.value.exercise!!.isLast)
        assertNull(model.state.value.end)
        answer(model)
        model.onNext()

        val state = model.state.value
        assertEquals(TrainingStatus.END, state.status)
        assertEquals(TrainingEnd(right = 2, of = 2, today = 2, goal = 10, streak = 0, waiting = 0), state.end)
        assertNull(state.exercise)
    }

    @Test
    fun `a mistake brings the exercise back at the end of the session, and tomorrow`() = runTest(dispatcher) {
        val model = open("numbers")
        val missed = model.asked
        miss(model)
        assertEquals("the session has become longer", 3, model.state.value.count)
        assertFalse(model.state.value.exercise!!.isLast)
        model.onNext()
        answer(model)
        model.onNext()
        assertEquals("the missed exercise is asked once more", missed, model.asked)
        assertTrue(model.state.value.exercise!!.isLast)
        finish(model)

        val end = model.state.value.end!!
        assertEquals(1, end.right)
        assertEquals(2, end.of)
        val key = if (missed in EXAM_QUESTIONS) "first-exam#count" else "numbers/sum"
        assertEquals(Review(box = 1, due = TODAY + 1), training.now.value.reviews[key])
    }

    @Test
    fun `not knowing a question of an exam shows its answer and counts as a mistake`() = runTest(dispatcher) {
        val model = open("numbers")
        if (model.asked !in EXAM_QUESTIONS) {
            answer(model)
            model.onNext()
        }
        assertTrue(model.state.value.exercise!!.canSkip)
        model.onSkip()
        val exercise = model.state.value.exercise!!
        assertTrue(exercise.canGoOn)
        assertEquals(false, exercise.feedback?.isRight)
        assertEquals("Two, because of this.", exercise.feedback?.text)
        assertEquals(Review(box = 1, due = TODAY + 1), training.now.value.reviews["first-exam#count"])
    }

    @Test
    fun `a hint is shown, and the exercise comes back`() = runTest(dispatcher) {
        val model = open("numbers")
        if (model.asked in EXAM_QUESTIONS) {
            answer(model)
            model.onNext()
        }
        assertTrue(model.state.value.exercise!!.canAskForHint)
        model.onHint()
        assertEquals("Use your fingers.", model.state.value.exercise!!.hint)
        val before = model.state.value.count
        answer(model)
        assertEquals("solved with help: it is asked once more", before + 1, model.state.value.count)
    }

    @Test
    fun `reaching the daily goal starts the days in a row`() = runTest(dispatcher) {
        training = FakeTraining(TrainingProgress(stats = TrainingStats(goal = 2)))
        val model = open("numbers")
        finish(model)
        val end = model.state.value.end!!
        assertEquals(2, end.today)
        assertEquals(1, end.streak)
    }

    @Test
    fun `the result says what still waits today`() = runTest(dispatcher) {
        // Ten of them would fit into a session; this learner has an older session behind them.
        training = FakeTraining(TrainingProgress(reviews = TrainingFixtures.ALL_KEYS.take(6).associateWith { Review(2, TODAY + 3) }))
        val model = open("numbers", "stones")
        assertEquals("the two new exercises, and the ones that come back soonest", 8, model.state.value.count)
        finish(model)
        assertEquals(0, model.state.value.end!!.waiting)
    }

    @Test
    fun `train more starts another session`() = runTest(dispatcher) {
        val model = open("numbers")
        finish(model)
        assertNotNull(model.state.value.end)

        model.onAgain()

        val state = model.state.value
        assertEquals(TrainingStatus.EXERCISES, state.status)
        assertEquals(1, state.number)
        assertEquals(2, state.count)
        assertFalse(state.exercise!!.canGoOn)
    }

    @Test
    fun `a problem shows the learner's stone before the reply`() = runTest(dispatcher) {
        val model = open("stones")
        while (model.asked != "Take two stones.") {
            answer(model)
            model.onNext()
        }
        model.onBoardTap(at("C2"))
        assertFalse("the reply is not on the board yet", model.state.value.exercise!!.canGoOn)
        advanceTimeBy(1_000)
        model.onBoardTap(at("E1"))
        advanceTimeBy(1_000)
        assertTrue(model.state.value.exercise!!.canGoOn)
        assertEquals(true, model.state.value.exercise!!.feedback?.isRight)
    }
}
