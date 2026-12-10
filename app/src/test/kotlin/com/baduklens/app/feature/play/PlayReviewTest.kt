package com.baduklens.app.feature.play

import com.baduklens.app.feature.play.FakeEngine.Companion.SEARCH_MS
import com.baduklens.app.feature.play.FakeEngine.Companion.STEP_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.REPLY_MS
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.app.feature.play.PlayDriver.Companion.wait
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

/** The review of a finished game: the learner's mistake is searched, checked, shown, and written into the book. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayReviewTest {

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
        // The review tries E5 instead of A1: Black is still five points ahead after it.
        engine.bookAfter[listOf(at("E5"))] = listOf(Found("C3", 5.0))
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
    fun `the review finds the learner's big mistake and writes it into the book`() = runTest(dispatcher) {
        val model = lostGame()
        var result = model.state.value.result!!
        assertEquals(Outcome.LOST, result.outcome)
        assertEquals(1.5, result.margin!!, 0.0)
        assertFalse(result.review.done)
        assertTrue(driver.book.now.value.isEmpty())

        // The count for the picture, then the start: the review needs it searched to the end.
        wait(2 * SEARCH_MS)
        assertFalse("a move is called a mistake only after its check", model.state.value.result!!.review.done)
        assertTrue(driver.book.now.value.isEmpty())

        // The check: the board after the engine's own first move.
        wait(SEARCH_MS)
        result = model.state.value.result!!
        assertTrue(result.review.done)
        assertEquals(2, engine.searchesOf(moves = 0))
        assertEquals(listOf(at("E5")), engine.asked.last().history!!.moves)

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
        wait(3 * SEARCH_MS)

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
    fun `a check that gets no answer can be asked for again`() = runTest(dispatcher) {
        val model = lostGame()
        // The count is made and the start is being searched, when the engine falls silent.
        wait(SEARCH_MS + STEP_MS)
        engine.silent = true
        wait(STEP_MS)
        assertEquals("the check was asked for", listOf(at("E5")), engine.asked.last().history!!.moves)
        assertEquals(SearchFailure(failure = null), model.state.value.result!!.failure)
        assertFalse(model.state.value.result!!.review.done)
        assertTrue(driver.book.now.value.isEmpty())

        engine.silent = false
        model.onRetry()
        // The count for the picture again, then the check.
        wait(2 * SEARCH_MS)
        val result = model.state.value.result!!
        assertNull(result.failure)
        assertTrue(result.review.done)
        assertEquals(7.0, result.review.mistakes.single().lost, 0.0)
        assertEquals(1, driver.book.now.value.size)
    }
}
