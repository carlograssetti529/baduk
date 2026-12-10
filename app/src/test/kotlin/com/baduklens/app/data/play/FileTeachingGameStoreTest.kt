package com.baduklens.app.data.play

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.Opponent
import com.baduklens.core.play.TeachingGame
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The game is kept in a real file here, in a folder that is gone after the test. */
@OptIn(ExperimentalCoroutinesApi::class)
class FileTeachingGameStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val game = TeachingGame.start(GameSetup.of(9, 0, Stone.BLACK, Opponent.TEACHER, GameSettings()), now = 1_000L)

    private fun file() = File(folder.root, "teaching-game.txt")

    private fun TestScope.store() = FileTeachingGameStore(file(), backgroundScope, dispatcher)

    @Test
    fun `a phone without a saved game has none`() = runTest(dispatcher) {
        assertEquals(SavedGame(null), store().saved.value)
    }

    @Test
    fun `a game is still there the next time`() = runTest(dispatcher) {
        val played = game.play(Point(2, 6))!!
        store().set(played)

        assertEquals(SavedGame(played), store().saved.value)
    }

    @Test
    fun `every change is saved`() = runTest(dispatcher) {
        val store = store()
        store.set(game)
        store.update { it.play(Point(2, 6))!! }
        store.update { it.resign(Stone.WHITE) }

        assertEquals(store.saved.value, store().saved.value)
        assertTrue(store().saved.value!!.game!!.isOver)
    }

    @Test
    fun `a change without a game changes nothing`() = runTest(dispatcher) {
        val store = store()
        store.update { it.resign(Stone.WHITE) }

        assertEquals(SavedGame(null), store.saved.value)
    }

    @Test
    fun `a game that is put away is gone from the phone`() = runTest(dispatcher) {
        val store = store()
        store.set(game)
        assertTrue(file().isFile)

        store.set(null)
        assertFalse(file().exists())
        assertEquals(SavedGame(null), store().saved.value)
    }

    @Test
    fun `a file that is not a game is no game`() = runTest(dispatcher) {
        file().writeText("something else")

        assertEquals(SavedGame(null), store().saved.value)
    }
}
