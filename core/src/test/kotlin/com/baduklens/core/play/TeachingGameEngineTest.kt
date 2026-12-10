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

/** The engine's part in a teaching game: its moves, what it thinks of the positions, and the count. */
class TeachingGameEngineTest {

    private val game = PlayFixtures.game()
    private val thought = judgement(1.5)

    @Test
    fun `a judgement is kept under the number of its position`() {
        val played = game.played("C3")

        assertEquals(mapOf(1 to thought), played.judged(played.record, thought).judgements)
    }

    @Test
    fun `a judgement of an earlier position is still welcome after the game went on`() {
        assertEquals(mapOf(0 to thought), game.played("C3", "G7").judged(game.record, thought).judgements)
    }

    @Test
    fun `a judgement of a position the game did not pass through is dropped`() {
        val played = game.played("C3")

        assertEquals(played, played.judged(game.played("D4").record, thought))
        assertEquals("a position that was taken back", game, game.judged(played.record, thought))
        assertEquals("another start", played, played.judged(PlayFixtures.game(handicap = 2).record, thought))
    }

    @Test
    fun `the better judgement of a position is kept`() {
        val rough = judgement(1.0, complete = false, visits = 4)
        val rougher = judgement(0.5, complete = false, visits = 2)
        val sure = judgement(2.0, complete = true, visits = 30)

        assertEquals(rough, game.judgedAt(0, rough).judgedAt(0, rougher).judgements[0])
        assertEquals(sure, game.judgedAt(0, rough).judgedAt(0, sure).judgements[0])
        assertEquals("a search that was stopped does not replace a finished one", sure, game.judgedAt(0, sure).judgedAt(0, rough.copy(visits = 99)).judgements[0])
    }

    @Test
    fun `the review's check of a move is kept with the finished game`() {
        val over = game.played("C3", "G7").resign(Stone.BLACK)
        val check = Check(at("E5"), 2.5)

        assertEquals(mapOf(0 to check), over.checked(0, check).checks)
        assertEquals("a newer check takes the place of the old one", mapOf(0 to check.copy(blackLead = 1.0)), over.checked(0, check).checked(0, check.copy(blackLead = 1.0)).checks)
    }

    @Test
    fun `nothing is checked while the game is played, or where no move was made`() {
        val playing = game.played("C3", "G7")
        val check = Check(at("E5"), 2.5)

        assertEquals(playing, playing.checked(0, check))
        val over = playing.resign(Stone.BLACK)
        assertEquals("the game has two moves", over, over.checked(2, check))
        assertEquals(over, over.checked(-1, check))
    }

    @Test
    fun `the engine's move is played and its thoughts are kept`() {
        val thinking = game.played("C3")
        val moved = thinking.engineDid(thinking.record, EngineDecision.Move(at("G7")), thought)

        assertEquals(listOf(at("C3"), at("G7")), moved.record.moves)
        assertEquals(thought, moved.judgements[1])
        assertTrue(moved.learnerToMove)
    }

    @Test
    fun `the engine's decision is dropped when the learner took the move back meanwhile`() {
        val thinking = game.played("C3")
        val back = thinking.undo()

        assertEquals(back, back.engineDid(thinking.record, EngineDecision.Move(at("G7")), thought))
        assertEquals("it is not the engine's turn", game, game.engineDid(game.record, EngineDecision.Move(at("G7")), thought))
    }

    @Test
    fun `the engine can pass and resign`() {
        val thinking = game.played("C3")

        val passed = thinking.engineDid(thinking.record, EngineDecision.Move(null), thought)
        assertTrue(passed.enginePassed)
        assertFalse(passed.isOver)

        val resigned = thinking.engineDid(thinking.record, EngineDecision.Resign, thought)
        assertEquals(GameEnding.Resigned(Stone.WHITE), resigned.ending)
        assertEquals(GameResult(Stone.BLACK, margin = null), resigned.result)
        assertEquals(thought, resigned.judgements[1])
    }

    @Test
    fun `a pass of the engine that answers the learner's pass ends the game`() {
        val thinking = game.played("C3", "G7", "pass")

        assertEquals(GameEnding.Counted, thinking.engineDid(thinking.record, EngineDecision.Move(null), thought).ending)
    }

    @Test
    fun `a move of the engine that the rules forbid becomes a pass`() {
        val thinking = game.played("C3")
        val moved = thinking.engineDid(thinking.record, EngineDecision.Move(at("C3")), thought)

        assertEquals(listOf(at("C3"), null), moved.record.moves)
    }

    @Test
    fun `a counted game has its result once the engine has counted it`() {
        val over = game.played("C3", "G7", "pass", "pass")

        assertEquals("the position before the two passes", 2, over.countedAt)
        assertNull(over.result)
        assertNull("a rough count is not shown", over.judgedAt(2, judgement(-3.2, complete = false)).result)
        assertEquals(GameResult(Stone.WHITE, 3.5), over.judgedAt(2, judgement(-3.2)).result)
    }

    @Test
    fun `a game that is not counted has no position to count`() {
        assertNull(game.countedAt)
        assertNull(game.resign(Stone.BLACK).countedAt)
        assertNull(game.result)
    }
}
