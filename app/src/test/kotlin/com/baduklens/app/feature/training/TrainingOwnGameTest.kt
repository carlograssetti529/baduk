package com.baduklens.app.feature.training

import com.baduklens.app.data.course.FakeCourseProgress
import com.baduklens.app.data.play.FakeMistakeBook
import com.baduklens.app.data.play.Mistakes
import com.baduklens.app.data.training.FakeTraining
import com.baduklens.app.feature.training.TrainingFixtures.TODAY
import com.baduklens.app.feature.training.TrainingFixtures.at
import com.baduklens.core.model.Stone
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The daily training of a learner who has a mistake from a game of their own (see [Mistakes.capture]). */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingOwnGameTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val training = FakeTraining()
    private val book = FakeMistakeBook(listOf(Mistakes.capture()))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(vararg done: String): TrainingViewModel {
        val model = TrainingViewModel(TrainingFixtures.repository(), FakeCourseProgress.beginner(*done), training, book, { TODAY }, { 7L })
        backgroundScope.launch(dispatcher) { model.state.collect {} }
        model.onLanguage("en")
        return model
    }

    @Test
    fun `a mistake from a game is trained although no lesson is finished`() = runTest(dispatcher) {
        val state = open().state.value

        assertEquals(TrainingStatus.EXERCISES, state.status)
        assertEquals(1, state.count)
        assertEquals(OwnGameNote(moveNumber = 7, lost = 6.0, passed = false), state.own)
        assertEquals("its words are not in the course: the screen makes them", "", state.exercise!!.text)
        assertEquals(Stone.BLACK, state.exercise!!.learnerPlays)
    }

    @Test
    fun `the engine's move is the right answer, and the position is filed for another day`() = runTest(dispatcher) {
        val model = open()
        model.onBoardTap(at("E4"))
        advanceTimeBy(1_000)

        assertEquals(true, model.state.value.exercise!!.feedback?.isRight)
        assertEquals(setOf("game:rs-7"), training.now.value.reviews.keys)
        assertEquals(1, training.now.value.stats.solvedOn(TODAY))
    }

    @Test
    fun `another move is a mistake, and the position is asked once more`() = runTest(dispatcher) {
        val model = open()
        model.onBoardTap(at("C3"))
        advanceTimeBy(1_000)

        val exercise = model.state.value.exercise!!
        assertEquals(false, exercise.feedback?.isRight)
        assertEquals("the engine's move has a ring", setOf(at("E4")), exercise.board!!.decorations.attention)
        assertEquals("the session has become longer", 2, model.state.value.count)
        assertEquals(0, training.now.value.stats.solvedOn(TODAY))

        model.onNext()
        assertNotNull("the same position again", model.state.value.own)
        assertNull(model.state.value.exercise!!.feedback)
    }

    @Test
    fun `a session asks the learner's own mistake together with the exercises of the lessons`() = runTest(dispatcher) {
        val model = open("numbers")
        assertEquals("the lesson's exercise, the exam's question, and the position from the game", 3, model.state.value.count)

        var fromGame = 0
        while (model.state.value.status == TrainingStatus.EXERCISES) {
            if (model.state.value.own != null) {
                fromGame++
                model.onBoardTap(at("E4"))
                advanceTimeBy(1_000)
            } else {
                assertTrue("an exercise of the course has its words", model.asked.isNotEmpty())
                answer(model)
            }
            model.onNext()
        }
        assertEquals(1, fromGame)
        assertEquals(TrainingEnd(right = 3, of = 3, today = 3, goal = 10, streak = 0, waiting = 0), model.state.value.end)
    }
}
