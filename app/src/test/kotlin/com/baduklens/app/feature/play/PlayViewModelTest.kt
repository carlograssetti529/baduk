package com.baduklens.app.feature.play

import com.baduklens.app.feature.play.FakeEngine.Companion.SEARCH_MS
import com.baduklens.app.feature.play.FakeEngine.Companion.STEP_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.REPLY_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.app.feature.play.PlayDriver.Companion.wait
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Opponent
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

/** A game while it is played: the learner's moves and the engine's answers. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModelTest {

    private val driver = PlayDriver()
    private val engine = driver.engine
    private val dispatcher = driver.dispatcher

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** A game on a small board that has just started; the learner is Black. */
    private fun TestScope.started(opponent: Opponent = Opponent.TEACHER): PlayViewModel {
        val model = driver.open(this)
        model.onOpponent(opponent)
        model.onStart()
        return model
    }

    @Test
    fun `the engine answers the learner's move`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", -0.5))
        val model = started()
        model.onBoardTap(at("C3"))

        var game = model.state.value.game!!
        assertEquals(Stone.BLACK, game.board[at("C3")])
        assertFalse(game.yourTurn)
        assertEquals(0f, game.progress)

        // The search is done, but the answer does not come at once: the learner sees their own stone first.
        wait(SEARCH_MS)
        assertEquals(1f, model.state.value.game!!.progress)
        assertNull(model.state.value.game!!.board[at("E5")])

        wait(REPLY_MS - SEARCH_MS)
        game = model.state.value.game!!
        assertEquals(Stone.WHITE, game.board[at("E5")])
        assertEquals(at("E5"), game.decorations.lastMove)
        assertTrue(game.yourTurn)
        assertNull(game.progress)
        assertEquals(3, game.moveNumber)
        assertTrue(game.canUndo)
    }

    @Test
    fun `a move the rules do not allow is refused`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        val model = started()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        model.onBoardTap(at("E5"))

        assertEquals(PlayNotice.NOT_ALLOWED, model.state.value.notice)
        assertEquals(2, driver.game.record.moves.size)
        model.onNoticeShown()
        assertNull(model.state.value.notice)
    }

    @Test
    fun `the board does not take a stone while the engine is to move`() = runTest(dispatcher) {
        val model = started()
        model.onBoardTap(at("C3"))
        model.onBoardTap(at("D4"))
        model.onPass()

        assertEquals(listOf(at("C3")), driver.game.record.moves)
        assertNull(model.state.value.notice)
    }

    @Test
    fun `the learner takes back a move together with the engine's answer`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        val model = started()
        model.onBoardTap(at("C3"))
        wait(REPLY_MS)
        model.onUndo()

        assertTrue(driver.game.record.moves.isEmpty())
        assertTrue(model.state.value.game!!.yourTurn)
        assertFalse(model.state.value.game!!.canUndo)
    }

    @Test
    fun `a move can be taken back while the engine is thinking about it`() = runTest(dispatcher) {
        engine.book[1] = listOf(Found("E5", 0.0))
        val model = started()
        model.onBoardTap(at("C3"))
        wait(STEP_MS)
        model.onUndo()
        wait(REPLY_MS)

        assertTrue("the engine's answer to the move that is gone is not played", driver.game.record.moves.isEmpty())
        assertTrue(model.state.value.game!!.yourTurn)
    }

    @Test
    fun `the teacher gives points back while it is ahead, the engine at full strength does not`() = runTest(dispatcher) {
        // White is ten points ahead with E5 and seven with D4.
        engine.book[1] = listOf(Found("E5", -10.0), Found("D4", -7.0))
        val teacher = started(Opponent.TEACHER)
        teacher.onBoardTap(at("C3"))
        wait(REPLY_MS)
        assertEquals(Stone.WHITE, teacher.state.value.game!!.board[at("D4")])

        teacher.onResign()
        teacher.onNewGame()
        teacher.onOpponent(Opponent.FULL_STRENGTH)
        teacher.onStart()
        teacher.onBoardTap(at("C3"))
        wait(REPLY_MS)
        assertEquals(Stone.WHITE, teacher.state.value.game!!.board[at("E5")])
    }

    @Test
    fun `while the learner thinks the engine looks at the position too`() = runTest(dispatcher) {
        engine.book[0] = listOf(Found("E5", 5.0), Found("D4", 4.5))
        val model = started()
        assertTrue("it is the learner's turn all the time", model.state.value.game!!.yourTurn)
        assertNull(model.state.value.game!!.progress)

        wait(SEARCH_MS)
        val judgement = driver.game.judgements.getValue(0)
        assertTrue(judgement.complete)
        assertEquals(5.0, judgement.blackLead, 0.0)
        assertEquals(listOf(at("E5"), at("D4")), judgement.choices.map { it.move })

        // Coming back to a position that is known costs no search.
        wait(SEARCH_MS)
        assertEquals(1, engine.searchesOf(moves = 0))
    }

    @Test
    fun `a learner who moves fast leaves a rough judgement behind`() = runTest(dispatcher) {
        engine.book[0] = listOf(Found("E5", 5.0))
        val model = started()
        wait(STEP_MS)
        model.onBoardTap(at("C3"))

        val judgement = driver.game.judgements.getValue(0)
        assertFalse(judgement.complete)
        assertEquals(5.0, judgement.blackLead, 0.0)
    }
}
