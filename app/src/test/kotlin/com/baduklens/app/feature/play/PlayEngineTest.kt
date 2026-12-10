package com.baduklens.app.feature.play

import com.baduklens.app.feature.play.PlayDriver.Companion.REPLY_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.app.feature.play.PlayDriver.Companion.wait
import com.baduklens.core.model.Stone
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineState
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

/** A game when the engine does not do its part: a search fails, or the engine is not ready. And what the game asks of it. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayEngineTest {

    private val driver = PlayDriver()
    private val engine = driver.engine
    private val dispatcher = driver.dispatcher

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** A game on a small board that has just started; the learner is Black. */
    private fun TestScope.started(): PlayViewModel {
        val model = driver.open(this)
        model.onStart()
        return model
    }

    @Test
    fun `a search that fails stops the game until the learner asks again`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        engine.failure = EngineException(EngineFailure.REQUEST, "no")
        val model = started()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)

        assertEquals(SearchFailure(EngineFailure.REQUEST, "no"), model.state.value.game!!.failure)
        assertFalse(model.state.value.game!!.yourTurn)
        assertEquals("the engine is not asked again and again", 1, engine.searchesOf(moves = 1))

        engine.failure = null
        model.onRetry()
        wait(REPLY_MS)
        assertNull(model.state.value.game!!.failure)
        assertEquals(Stone.WHITE, model.state.value.game!!.board[at("E5")])
    }

    @Test
    fun `a search without an answer is a failure too`() = runTest(dispatcher) {
        engine.silent = true
        val model = started()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)

        assertEquals(SearchFailure(failure = null), model.state.value.game!!.failure)
    }

    @Test
    fun `the game waits for an engine that is not ready`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        engine.state.value = EngineState.Starting(FakeEngine.MODEL, EngineState.Starting.Stage.LOADING_NETWORK)
        val model = started()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)

        assertFalse(model.state.value.engineReady)
        assertTrue("nothing is asked of an engine that is loading", engine.asked.isEmpty())
        assertFalse(model.state.value.game!!.yourTurn)

        engine.state.value = EngineState.Ready(FakeEngine.MODEL, "test")
        wait(REPLY_MS)
        assertEquals(Stone.WHITE, model.state.value.game!!.board[at("E5")])
    }

    @Test
    fun `a search of a game gets a third of the playouts of an analysis`() = runTest(dispatcher) {
        val model = started()
        model.onBoardTap(at("C3"))

        assertEquals(setOf(20), engine.asked.map { it.maxVisits }.toSet())
        assertTrue("the engine knows how the position came about", engine.asked.all { it.history != null })
        assertEquals("the game's own komi", 6.5, engine.asked.last().settings.komi, 0.0)
    }
}
