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

/** The end of a game: two passes or giving up, and the count. What the review finds: see [PlayReviewTest]. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayEndingTest {

    private val driver = PlayDriver()
    private val engine = driver.engine
    private val dispatcher = driver.dispatcher

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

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
