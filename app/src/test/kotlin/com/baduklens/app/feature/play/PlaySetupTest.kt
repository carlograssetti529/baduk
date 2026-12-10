package com.baduklens.app.feature.play

import com.baduklens.app.data.play.MemoryGameStore
import com.baduklens.app.feature.play.PlayDriver.Companion.REPLY_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.app.feature.play.PlayDriver.Companion.wait
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.Opponent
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

/** The page on which the learner chooses a game, and the start of the game. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaySetupTest {

    private val driver = PlayDriver()
    private val dispatcher = driver.dispatcher

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `nothing is shown until the phone has said whether a game is saved`() = runTest(dispatcher) {
        val waiting = PlayDriver(MemoryGameStore(loaded = false))
        val model = waiting.open(this)
        assertEquals(PlayStage.LOADING, model.state.value.stage)

        waiting.games.set(null)
        assertEquals(PlayStage.SETUP, model.state.value.stage)
    }

    @Test
    fun `a first game is offered small, even and against the teacher`() = runTest(dispatcher) {
        val setup = driver.open(this).state.value.setup!!

        assertEquals(GameSetup(size = 9, handicap = 0, learner = Stone.BLACK, opponent = Opponent.TEACHER), setup.setup)
        assertEquals("the komi of the settings", 6.5, setup.setup.komi, 0.0)
        assertEquals(listOf(9, 13, 19), setup.sizes)
        assertTrue(setup.canChooseColour)
    }

    @Test
    fun `the learner chooses the board, the stones ahead, the colour and the opponent`() = runTest(dispatcher) {
        val model = driver.open(this)
        model.onSize(19)
        model.onColour(Stone.WHITE)
        model.onOpponent(Opponent.FULL_STRENGTH)

        val setup = model.state.value.setup!!
        assertEquals(GameSetup(size = 19, learner = Stone.WHITE, opponent = Opponent.FULL_STRENGTH), setup.setup)
        assertEquals(9, setup.maxHandicap)
    }

    @Test
    fun `with stones ahead the learner plays Black, and White gets no points for moving second`() = runTest(dispatcher) {
        val model = driver.open(this)
        model.onColour(Stone.WHITE)
        model.onHandicap(3)

        val setup = model.state.value.setup!!
        assertEquals(3, setup.setup.handicap)
        assertEquals(Stone.BLACK, setup.setup.learner)
        assertEquals(0.5, setup.setup.komi, 0.0)
        assertFalse(setup.canChooseColour)
    }

    @Test
    fun `a small board takes fewer stones ahead`() = runTest(dispatcher) {
        val model = driver.open(this)
        model.onSize(19)
        model.onHandicap(9)
        model.onSize(9)

        assertEquals(5, model.state.value.setup!!.setup.handicap)
        assertEquals(5, model.state.value.setup!!.maxHandicap)
    }

    @Test
    fun `the game starts with the learner to move`() = runTest(dispatcher) {
        val model = driver.open(this)
        model.onStart()

        val state = model.state.value
        assertEquals(PlayStage.PLAYING, state.stage)
        assertNull(state.setup)
        assertTrue(state.game!!.yourTurn)
        assertEquals(1, state.game!!.moveNumber)
        assertFalse(state.game!!.canUndo)
        assertEquals("the game is named by the time it started", 1_000L, driver.game.id)
    }

    @Test
    fun `stones ahead stand on the board, and the engine moves first`() = runTest(dispatcher) {
        driver.engine.book[0] = listOf(Found("E5", 20.0))
        val model = driver.open(this)
        model.onHandicap(2)
        model.onStart()

        assertEquals(2, model.state.value.game!!.board.points(Stone.BLACK).size)
        assertFalse(model.state.value.game!!.yourTurn)

        wait(REPLY_MS)
        assertEquals(Stone.WHITE, model.state.value.game!!.board[at("E5")])
        assertTrue(model.state.value.game!!.yourTurn)
    }

    @Test
    fun `a learner who plays White lets the engine open the game`() = runTest(dispatcher) {
        driver.engine.book[0] = listOf(Found("E5", 0.0))
        val model = driver.open(this)
        model.onColour(Stone.WHITE)
        model.onStart()
        wait(REPLY_MS)

        val game = model.state.value.game!!
        assertEquals(Stone.WHITE, game.learner)
        assertEquals(Stone.BLACK, game.board[at("E5")])
        assertEquals(2, game.moveNumber)
        assertTrue(game.yourTurn)
    }

    @Test
    fun `the next game is offered like the last one`() = runTest(dispatcher) {
        val model = driver.open(this)
        model.onSize(13)
        model.onHandicap(4)
        model.onStart()
        model.onResign()
        assertEquals(PlayStage.OVER, model.state.value.stage)

        model.onNewGame()
        assertEquals(PlayStage.SETUP, model.state.value.stage)
        assertEquals(GameSetup(size = 13, handicap = 4, komi = 0.5), model.state.value.setup!!.setup)
        assertTrue("the finished game is kept until the next one starts", driver.game.isOver)

        driver.clock = 2_000L
        model.onStart()
        assertEquals(PlayStage.PLAYING, model.state.value.stage)
        assertEquals(2_000L, driver.game.id)
    }
}
