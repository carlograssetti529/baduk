package com.baduklens.app.feature.home

import com.baduklens.app.data.course.FakeCourseProgress
import com.baduklens.app.data.play.FakeMistakeBook
import com.baduklens.app.data.play.MemoryGameStore
import com.baduklens.app.data.play.Mistakes
import com.baduklens.app.data.training.FakeTraining
import com.baduklens.app.feature.training.TrainingFixtures
import com.baduklens.app.feature.training.TrainingFixtures.TODAY
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.TeachingGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The home screen follows the learner's teaching game and the mistakes its review has found. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val book = FakeMistakeBook()
    private var games = MemoryGameStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** The home screen of a learner who has a level and has finished no lesson, watched in English. */
    private fun TestScope.open(): HomeViewModel {
        val model = HomeViewModel(TrainingFixtures.repository(), FakeCourseProgress.beginner(), FakeTraining(), book, games, { TODAY })
        backgroundScope.launch(dispatcher) { model.state.collect {} }
        model.onLanguage("en")
        return model
    }

    @Test
    fun `the card of the teaching game follows the game`() = runTest(dispatcher) {
        val model = open()
        assertEquals(PlayOffer.NEW, model.state.value.play)

        val game = TeachingGame.start(GameSetup(), now = 1_000L)
        games.set(game)
        assertEquals(PlayOffer.CONTINUE, model.state.value.play)

        games.set(game.resign(Stone.BLACK))
        assertEquals(PlayOffer.REVIEW, model.state.value.play)
    }

    @Test
    fun `the card is not shown before the phone has said what is saved`() = runTest(dispatcher) {
        games = MemoryGameStore(loaded = false)
        val model = open()
        assertNull(model.state.value.play)
        assertEquals("the rest of the screen does not wait for it", HomeStatus.LEARNING, model.state.value.status)

        games.set(null)
        assertEquals(PlayOffer.NEW, model.state.value.play)
    }

    @Test
    fun `a mistake the review has found is ready in the daily training`() = runTest(dispatcher) {
        val model = open()
        assertFalse(model.state.value.today!!.canTrain)

        book.add(listOf(Mistakes.capture()))
        assertTrue(model.state.value.today!!.canTrain)
        assertEquals(1, model.state.value.today!!.waiting)
    }
}
