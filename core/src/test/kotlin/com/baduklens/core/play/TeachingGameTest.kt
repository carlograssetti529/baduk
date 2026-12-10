package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.judgedAt
import com.baduklens.core.play.PlayFixtures.judgement
import com.baduklens.core.play.PlayFixtures.played
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The moves of a teaching game: turns, passes, the end, and taking a move back. */
class TeachingGameTest {

    /** An even game on a small board; the learner is Black. */
    private val game = PlayFixtures.game()

    @Test
    fun `the learner moves first in an even game as Black`() {
        assertTrue(game.learnerToMove)
        assertFalse(game.engineToMove)
        assertFalse(game.isOver)
    }

    @Test
    fun `the engine moves first when the learner is White or has handicap stones`() {
        assertTrue(PlayFixtures.game(learner = Stone.WHITE).engineToMove)

        val handicap = PlayFixtures.game(handicap = 3)
        assertTrue(handicap.engineToMove)
        assertEquals(Stone.BLACK, handicap.learner)
        assertEquals(3, handicap.record.current.board.stoneCount)
    }

    @Test
    fun `a move gives the turn to the other side`() {
        val played = game.play(at("C3"))!!

        assertTrue(played.engineToMove)
        assertEquals(Stone.BLACK, played.moverOf(0))
        assertEquals(Stone.WHITE, played.moverOf(1))
    }

    @Test
    fun `a move the rules forbid is not played`() {
        assertNull(game.played("E5").play(at("E5")))
    }

    @Test
    fun `a pass that answers a pass ends the game`() {
        val one = game.pass()
        assertFalse(one.isOver)
        assertEquals(GameEnding.Counted, one.pass().ending)
    }

    @Test
    fun `a pass that is answered by a move does not end the game`() {
        assertFalse(game.played("pass", "E5", "pass").isOver)
    }

    @Test
    fun `resigning ends the game for the other side`() {
        val resigned = game.played("E5").resign(Stone.BLACK)

        assertEquals(GameEnding.Resigned(Stone.BLACK), resigned.ending)
        assertEquals(GameResult(winner = Stone.WHITE, margin = null), resigned.result)
    }

    @Test
    fun `nothing happens after the end`() {
        val over = game.played("pass", "pass")

        assertNull(over.play(at("E5")))
        assertEquals(over, over.pass())
        assertEquals(over, over.resign(Stone.BLACK))
        assertEquals(over, over.undo())
        assertFalse(over.canUndo)
        assertFalse(over.learnerToMove || over.engineToMove)
    }

    @Test
    fun `the engine's pass is pointed out while the game goes on`() {
        assertTrue(game.played("E5", "pass").enginePassed)
        assertFalse("the learner's own pass", game.played("pass").enginePassed)
        assertFalse("the game is over", game.played("pass", "pass").enginePassed)
        assertFalse(game.enginePassed)
    }

    @Test
    fun `undo takes back the learner's move and the engine's answer`() {
        val back = game.played("C3", "G7").undo()

        assertEquals(game.record, back.record)
        assertTrue(back.learnerToMove)
    }

    @Test
    fun `undo while the engine thinks takes back the learner's move only`() {
        val back = game.played("C3", "G7", "E5").undo()

        assertEquals(game.played("C3", "G7").record, back.record)
    }

    @Test
    fun `there is nothing to take back before the learner has moved`() {
        val handicap = PlayFixtures.game(handicap = 2)
        val afterEngine = handicap.played("E5")

        assertFalse(handicap.canUndo)
        assertFalse(afterEngine.canUndo)
        assertEquals(afterEngine, afterEngine.undo())
        assertTrue(afterEngine.played("D4").canUndo)
    }

    @Test
    fun `undo forgets what the engine thought of the positions that are gone`() {
        val played = game.played("C3", "G7")
            .judgedAt(0, judgement(0.0))
            .judgedAt(1, judgement(1.0))
            .judgedAt(2, judgement(2.0))

        // The position before the move that was taken back is on the board again: its judgement stays.
        assertEquals(mapOf(0 to judgement(0.0)), played.undo().judgements)
    }

    @Test
    fun `the positions of a game are the boards after every move`() {
        val played = game.played("C3", "G7", "pass")
        val positions = played.positions()

        assertEquals(4, positions.size)
        assertEquals(game.record.current, positions[0])
        assertEquals(Stone.BLACK, positions[1].board[at("C3")])
        assertNull(positions[1].board[at("G7")])
        assertEquals(played.record.current, positions[3])
        assertEquals(played.played("E5").recordAt(3).current, positions[3])
    }
}
