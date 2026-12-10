package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.choice
import com.baduklens.core.play.PlayFixtures.judgedAt
import com.baduklens.core.play.PlayFixtures.judgement
import com.baduklens.core.play.PlayFixtures.played
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the review says about one mistake: the position, and the moves that were better. */
class MistakesTest {

    /**
     * Black's second move (C7) lost six points; [choices] are the engine's moves in the position
     * before it. The review has tried the first of them, and found the six points.
     */
    private fun gameWith(vararg choices: Choice): TeachingGame {
        val game = PlayFixtures.game().played("C3", "G7", "C7").resign(Stone.BLACK)
            .judgedAt(2, judgement(5.0, *choices))
            .judgedAt(3, judgement(-1.0))
        val first = choices.firstOrNull()?.move ?: return game
        return game.checked(2, Check(first, 5.0))
    }

    @Test
    fun `a mistake is the position before the move with the engine's first choice`() {
        val game = gameWith(choice("E5", 5.0))
        val mistake = GameReview.mistakes(game).single()

        assertEquals(1_000L, mistake.gameId)
        assertEquals(3, mistake.moveNumber)
        assertEquals(game.positions()[2], mistake.position)
        assertEquals(Stone.BLACK, mistake.position.toPlay)
        assertEquals(at("G7"), mistake.lastMove)
        assertEquals(at("C7"), mistake.played)
        assertEquals(6.0, mistake.lost, 0.0)
        assertEquals(listOf(at("E5")), mistake.better)
        assertEquals("the game's name in letters and digits, and the move", "rs-3", mistake.id)
    }

    @Test
    fun `moves about as good as the first choice are right answers too`() {
        val game = gameWith(
            choice("E5", 5.0, visits = 16),
            choice("D4", 4.5, visits = 8),
            choice("F4", 3.9, visits = 8), // more than a point worse
            choice("G3", 4.9, visits = 3), // hardly looked at: its number is not to be trusted
            choice(null, 4.8, visits = 9), // a pass is not an answer
            choice("C7", 4.9, visits = 3), // the learner's own move is never an answer
        )

        assertEquals(listOf(at("E5"), at("D4")), GameReview.mistakes(game).single().better)
    }

    @Test
    fun `a move the engine itself found as good as its first choice is no mistake`() {
        // The search of the position gave C7 a good share of its playouts and nearly the number of E5.
        // That the next search thinks six points less of the position does not make C7 the worse move.
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(gameWith(choice("E5", 5.0, visits = 16), choice("C7", 4.9, visits = 9))))

        val clearlyWorse = gameWith(choice("E5", 5.0, visits = 16), choice("C7", 3.5, visits = 9))
        assertEquals(listOf(at("E5")), GameReview.mistakes(clearlyWorse).single().better)
    }

    @Test
    fun `there is nothing to learn where the learner played the engine's move`() {
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(gameWith(choice("C7", 5.0), choice("E5", 4.9))))
    }

    @Test
    fun `there is nothing to learn where the engine would pass`() {
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(gameWith(choice(null, 5.0), choice("E5", 4.9))))
        assertEquals("the search found no move", emptyList<Mistake>(), GameReview.mistakes(gameWith()))
    }

    @Test
    fun `a move this app's rules do not allow is no answer`() {
        // C3 has a stone on it.
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(gameWith(choice("C3", 5.0))))
        assertEquals(listOf(at("E5")), GameReview.mistakes(gameWith(choice("E5", 5.0), choice("G7", 5.0))).single().better)
    }

    @Test
    fun `the first move of a game has no move before it`() {
        val game = PlayFixtures.game().played("A1").resign(Stone.BLACK)
            .judgedAt(0, judgement(0.0, choice("E5", 0.0)))
            .judgedAt(1, judgement(-7.0))
            .checked(0, Check(at("E5"), 0.0))

        assertEquals(null, GameReview.mistakes(game).single().lastMove)
    }

    @Test
    fun `a pass can be a mistake`() {
        val game = PlayFixtures.game().played("C3", "G7", "pass").resign(Stone.BLACK)
            .judgedAt(2, judgement(5.0, choice("E5", 5.0)))
            .judgedAt(3, judgement(-5.0))
            .checked(2, Check(at("E5"), 5.0))
        val mistake = GameReview.mistakes(game).single()

        assertEquals(null, mistake.played)
        assertEquals(10.0, mistake.lost, 0.0)
    }

    @Test
    fun `a search that does not make a mistake of a big loss lets the next one be looked at`() {
        // Three big losses, but in the biggest the learner played the engine's own move.
        var game = PlayFixtures.game().played("C3", "G7", "C7", "G3", "E5", "E7", "D4", "F6").resign(Stone.BLACK)
        val leads = listOf(20.0, 11.0, 11.0, 5.0, 5.0, 1.0, 1.0, -3.0, -3.0)
        leads.forEachIndexed { index, lead ->
            val first = if (index == 0) "C3" else "A1"
            game = game.judgedAt(index, judgement(lead, choice(first, lead), complete = index != 6))
        }
        game = game.checked(2, Check(at("A1"), 11.0)).checked(4, Check(at("A1"), 5.0))

        // Moves 3, 5 and 7 are left; move 7 is rated roughly and needed for the three.
        assertEquals(ReviewSearch.Played(6), GameReview.next(game))
        assertEquals(listOf(3, 5), GameReview.mistakes(game).map { it.moveNumber })
    }
}
