package com.baduklens.app.feature.play

import com.baduklens.app.feature.play.FakeEngine.Companion.SEARCH_MS
import com.baduklens.app.feature.play.FakeEngine.Companion.STEP_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.REPLY_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.app.feature.play.PlayDriver.Companion.wait
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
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

/** The end of a game: the count, the review, and the mistakes that go into the daily training. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayEndingTest {

    private val driver = PlayDriver()
    private val engine = driver.engine
    private val dispatcher = driver.dispatcher

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /**
     * A game the learner (Black) has just lost by a point and a half. Black was five points ahead
     * at the start; the first move, A1, threw seven points away - E5 or D4 would have kept them.
     * The learner played it before the engine had finished looking at the start.
     */
    private fun TestScope.lostGame(): PlayViewModel {
        engine.book[0] = listOf(Found("E5", 5.0), Found("D4", 4.5))
        engine.book[1] = listOf(Found("E5", -2.0))
        engine.book[2] = listOf(Found("C3", -2.0))
        engine.book[3] = listOf(Found(null, -2.0))
        val model = driver.open(this)
        model.onStart()
        wait(STEP_MS)
        model.onBoardTap(at("A1"))
        wait(REPLY_MS + SEARCH_MS)
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        model.onPass()
        return model
    }

    @Test
    fun `two passes end the game, and the engine counts it`() = runTest(dispatcher) {
        // After C3 the engine has nothing left to play. Black leads by 3.2: ten points on the board against a komi of 6.5.
        engine.book[1] = listOf(Found(null, 3.2))
        val model = driver.open(this)
        model.onStart()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        assertTrue(model.state.value.game!!.enginePassed)

        model.onPass()
        assertEquals(PlayStage.OVER, model.state.value.stage)
        var result = model.state.value.result!!
        assertEquals(Outcome.WON, result.outcome)
        assertEquals(3.5, result.margin!!, 0.0)
        assertFalse(result.resigned)
        assertFalse("whose area is whose is shown once the board is counted", result.counted)

        wait(SEARCH_MS)
        result = model.state.value.result!!
        assertTrue(result.counted)
        assertEquals(81, result.decorations.ownership!!.size)
        assertEquals("the position before the two passes is counted", 1, engine.asked.last { it.includeOwnership }.history!!.moves.size)
    }

    @Test
    fun `a learner who gives up has lost`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        val model = driver.open(this)
        model.onStart()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        model.onResign()
        wait(2 * SEARCH_MS)

        val result = model.state.value.result!!
        assertEquals(Outcome.LOST, result.outcome)
        assertTrue(result.resigned)
        assertNull(result.margin)
        assertFalse("a game that was given up is not counted", result.counted)
        assertTrue(engine.asked.none { it.includeOwnership })
        assertTrue(result.review.done)
    }

    @Test
    fun `the review finds the learner's big mistake and writes it into the book`() = runTest(dispatcher) {
        val model = lostGame()
        var result = model.state.value.result!!
        assertEquals(Outcome.LOST, result.outcome)
        assertEquals(1.5, result.margin!!, 0.0)
        assertFalse(result.review.done)
        assertTrue(driver.book.now.value.isEmpty())

        // The count for the picture, then the start: the review needs it searched to the end.
        wait(2 * SEARCH_MS)
        result = model.state.value.result!!
        assertTrue(result.review.done)
        assertEquals(2, engine.searchesOf(moves = 0))

        val shown = result.review.mistakes.single()
        assertEquals(1, shown.moveNumber)
        assertEquals(7.0, shown.lost, 0.0)
        assertFalse(shown.passed)
        assertEquals("the learner's move is crossed", mapOf(at("A1") to "×"), shown.decorations.letters)
        assertEquals("the engine's move is ringed", setOf(at("E5")), shown.decorations.attention)

        val written = driver.book.now.value.single()
        assertEquals("rs-1", written.id)
        assertEquals(at("A1"), written.played)
        assertEquals(listOf(at("E5"), at("D4")), written.better)
    }

    @Test
    fun `a finished game is still there when the learner comes back`() = runTest(dispatcher) {
        lostGame()
        wait(2 * SEARCH_MS)

        // The screen is opened anew, as after the app was closed: the book is asked again, nothing is written twice.
        val again = PlayDriver(driver.games)
        again.book.add(driver.book.now.value)
        val model = again.open(this)
        val result = model.state.value.result!!
        assertEquals(Outcome.LOST, result.outcome)
        assertTrue(result.review.done)
        assertEquals(1, result.review.mistakes.size)
        assertEquals(1, again.book.now.value.size)

        wait(SEARCH_MS)
        assertTrue("the picture of the areas is made again", model.state.value.result!!.counted)
        assertEquals("the count itself stands", 1.5, model.state.value.result!!.margin!!, 0.0)
    }

    @Test
    fun `a mistake is put on the analysis board to be studied`() = runTest(dispatcher) {
        val model = lostGame()
        model.onStudy(moveNumber = 3)

        val studied = driver.analysisBoard.record.value
        assertEquals("the position in which the learner made the move", listOf(at("A1"), at("E5")), studied.moves)
        assertEquals(driver.game.recordAt(2), studied)
    }

    @Test
    fun `a review that fails can be asked for again`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        val model = driver.open(this)
        model.onStart()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        // The learner moved at once: the review has to search the start, and the engine is gone.
        engine.failure = EngineException(EngineFailure.STOPPED)
        model.onResign()
        assertEquals(SearchFailure(EngineFailure.STOPPED), model.state.value.result!!.failure)
        assertFalse(model.state.value.result!!.review.done)

        engine.failure = null
        model.onRetry()
        wait(SEARCH_MS)
        assertNull(model.state.value.result!!.failure)
        assertTrue(model.state.value.result!!.review.done)
    }
}
