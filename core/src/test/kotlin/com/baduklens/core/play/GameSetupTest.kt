package com.baduklens.core.play

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.EVEN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSetupTest {

    @Test
    fun `an even game is played with the user's rules and komi`() {
        val setup = GameSetup.of(19, handicap = 0, Stone.WHITE, Opponent.FULL_STRENGTH, GameSettings(RuleSet.CHINESE, 7.5))

        assertEquals(GameSetup(19, 0, Stone.WHITE, Opponent.FULL_STRENGTH, RuleSet.CHINESE, 7.5), setup)
        assertEquals(GameSettings(RuleSet.CHINESE, 7.5), setup.settings)
    }

    @Test
    fun `with a handicap the learner is Black and White gets half a point`() {
        val setup = GameSetup.of(13, handicap = 4, Stone.WHITE, Opponent.TEACHER, EVEN)

        assertEquals(Stone.BLACK, setup.learner)
        assertEquals(0.5, setup.komi, 0.0)
    }

    @Test
    fun `every value is put into its range`() {
        assertEquals("a small board has room for five stones", 5, GameSetup.of(9, 9, Stone.BLACK, Opponent.TEACHER, EVEN).handicap)
        assertEquals(9, GameSetup.of(19, 12, Stone.BLACK, Opponent.TEACHER, EVEN).handicap)
        assertEquals(0, GameSetup.of(19, -1, Stone.BLACK, Opponent.TEACHER, EVEN).handicap)
        assertEquals("the nearest size the app offers", 13, GameSetup.of(15, 0, Stone.BLACK, Opponent.TEACHER, EVEN).size)
        assertEquals("the engine counts in half points", 5.5, GameSetup.of(9, 0, Stone.BLACK, Opponent.TEACHER, GameSettings(RuleSet.KOREAN, 5.3)).komi, 0.0)
    }

    @Test
    fun `a setup out of its range cannot be made`() {
        assertThrows(IllegalArgumentException::class.java) { GameSetup(size = 10) }
        assertThrows(IllegalArgumentException::class.java) { GameSetup(size = 9, handicap = 6) }
        assertThrows(IllegalArgumentException::class.java) { GameSetup(handicap = 2, learner = Stone.WHITE) }
    }

    @Test
    fun `an even game starts on an empty board with Black to move`() {
        val start = PlayFixtures.setup().start()

        assertTrue(start.board.isEmpty)
        assertEquals(Stone.BLACK, start.toPlay)
    }

    @Test
    fun `a handicap of one is the first move without komi`() {
        val setup = PlayFixtures.setup(handicap = 1)

        assertTrue(setup.start().board.isEmpty)
        assertEquals(Stone.BLACK, setup.start().toPlay)
        assertEquals(0.5, setup.komi, 0.0)
    }

    @Test
    fun `handicap stones are on the board before White's first move`() {
        val start = PlayFixtures.setup(size = 19, handicap = 3).start()

        assertEquals(listOf(Point(15, 3), Point(3, 15), Point(15, 15)), start.board.points(Stone.BLACK))
        assertTrue(start.board.points(Stone.WHITE).isEmpty())
        assertEquals(Stone.WHITE, start.toPlay)
    }
}
