package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.choice
import com.baduklens.core.play.PlayFixtures.judgedAt
import com.baduklens.core.play.PlayFixtures.judgement
import com.baduklens.core.play.PlayFixtures.played
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which moves of the learner the review rates, and what it still has to search. */
class GameReviewTest {

    /**
     * A finished game of eight moves in which the learner (Black) made the moves 1, 3, 5 and 7,
     * and lost [lost] points with each of them. The engine has searched every position, and its
     * first choice was always A1.
     */
    private fun gameLosing(vararg lost: Double): TeachingGame {
        var game = PlayFixtures.game().played("C3", "G7", "C7", "G3", "E5", "E7", "D4", "F6").resign(Stone.BLACK)
        var lead = 20.0
        for (index in 0..8) {
            game = game.judgedAt(index, judgement(lead, choice("A1", lead)))
            if (index % 2 == 0 && index < 8) lead -= lost[index / 2]
        }
        return game
    }

    /** The game with only a rough judgement of position [index]. */
    private fun TeachingGame.roughAt(index: Int) = copy(judgements = judgements + (index to judgements.getValue(index).copy(complete = false)))

    @Test
    fun `a move is rated by the positions before and after it`() {
        val rated = GameReview.rated(gameLosing(4.0, 9.0, 0.5, 6.0))

        assertEquals(listOf(0, 2, 4, 6), rated.map { it.index })
        assertEquals(listOf(4.0, 9.0, 0.5, 6.0), rated.map { it.lost })
        assertTrue(rated.all { it.sure })
    }

    @Test
    fun `a learner who plays White is rated from White's side`() {
        val game = PlayFixtures.game(learner = Stone.WHITE).played("C3", "G7")
            .judgedAt(1, judgement(-3.0))
            .judgedAt(2, judgement(2.0))

        assertEquals(listOf(RatedMove(index = 1, lost = 5.0, sure = true)), GameReview.rated(game))
    }

    @Test
    fun `a position the engine had no time for is rated by what the engine expected of its own move`() {
        val game = PlayFixtures.game().played("C3", "G7", "C7", "G3")
            .judgedAt(1, judgement(0.0, choice("D4", 0.0), choice("G7", 1.0)))
            .judgedAt(3, judgement(-4.0))

        assertEquals(listOf(RatedMove(index = 2, lost = 5.0, sure = false)), GameReview.rated(game))
    }

    @Test
    fun `a move is not rated while nothing is known about what came of it`() {
        val game = PlayFixtures.game().played("C3", "G7").judgedAt(0, judgement(2.0))

        assertEquals(emptyList<RatedMove>(), GameReview.rated(game))
    }

    @Test
    fun `a rough judgement rates a move for the time being`() {
        val rated = GameReview.rated(gameLosing(4.0, 9.0, 0.5, 6.0).roughAt(2))

        assertEquals(listOf(true, false, true, true), rated.map { it.sure })
        assertEquals(listOf(4.0, 9.0, 0.5, 6.0), rated.map { it.lost })
    }

    @Test
    fun `nothing is searched for the review while the game is played`() {
        val playing = PlayFixtures.game().played("C3", "G7")

        assertNull(GameReview.nextToJudge(playing))
        assertFalse(GameReview.isDone(playing))
    }

    @Test
    fun `the review is made when the biggest mistakes are rated for sure`() {
        val game = gameLosing(4.0, 9.0, 5.0, 6.0)

        assertNull(GameReview.nextToJudge(game))
        assertTrue(GameReview.isDone(game))
        // Three bigger mistakes are sure: the fourth does not matter.
        assertNull(GameReview.nextToJudge(game.roughAt(0)))
    }

    @Test
    fun `a big mistake that is rated roughly has its positions searched`() {
        val game = gameLosing(4.0, 9.0, 5.0, 6.0)

        assertEquals("the position before the move", 2, GameReview.nextToJudge(game.roughAt(2)))
        assertEquals("the position after it", 3, GameReview.nextToJudge(game.roughAt(3)))
        assertEquals("before first", 2, GameReview.nextToJudge(game.roughAt(2).roughAt(3)))
        assertEquals("one of the three biggest", 0, GameReview.nextToJudge(gameLosing(4.0, 9.0, 0.5, 6.0).roughAt(0)))
        assertFalse(GameReview.isDone(game.roughAt(2)))
    }

    @Test
    fun `a position the engine never thought about is searched if a big mistake may be in it`() {
        val game = gameLosing(4.0, 9.0, 5.0, 6.0)
        val gone = game.copy(judgements = game.judgements - 2 + (1 to judgement(16.0, choice("G7", 16.0))))

        assertEquals(2, GameReview.nextToJudge(gone))
    }

    @Test
    fun `the start is searched if the learner moved there before the engine had looked at it`() {
        val game = gameLosing(4.0, 9.0, 0.5, 6.0)

        assertEquals(0, GameReview.nextToJudge(game.copy(judgements = game.judgements - 0)))
        // When the engine opens the game, its own search rates what the learner answers.
        val engineOpened = PlayFixtures.game(learner = Stone.WHITE).played("C3", "G7").resign(Stone.WHITE)
            .judgedAt(1, judgement(0.0))
            .judgedAt(2, judgement(0.0))
        assertNull(GameReview.nextToJudge(engineOpened))
    }

    @Test
    fun `a game that ended by passes is counted first`() {
        val game = PlayFixtures.game().played("C3", "G7", "pass", "pass")
            .judgedAt(0, judgement(9.0, choice("A1", 9.0), complete = false))
            .judgedAt(1, judgement(0.0))

        assertEquals(2, GameReview.nextToJudge(game))
        assertEquals("then the mistake", 0, GameReview.nextToJudge(game.judgedAt(2, judgement(0.0))))
        assertTrue(GameReview.isDone(game.judgedAt(2, judgement(0.0)).judgedAt(0, judgement(9.0, choice("A1", 9.0)))))
    }

    @Test
    fun `the review names the three biggest mistakes, the biggest first`() {
        val mistakes = GameReview.mistakes(gameLosing(4.0, 9.0, 5.0, 6.0))

        assertEquals(listOf(3, 7, 5), mistakes.map { it.moveNumber })
        assertEquals(listOf(9.0, 6.0, 5.0), mistakes.map { it.lost })
    }

    @Test
    fun `a move that lost little is no mistake`() {
        assertEquals(listOf(3), GameReview.mistakes(gameLosing(2.75, 3.0, 0.5, -1.0)).map { it.moveNumber })
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(gameLosing(0.0, 0.0, 0.0, 0.0)))
    }

    @Test
    fun `a mistake that is rated roughly is not named`() {
        assertEquals(listOf(7, 5), GameReview.mistakes(gameLosing(4.0, 9.0, 5.0, 6.0).roughAt(2).roughAt(0)).map { it.moveNumber })
    }
}
