package com.baduklens.core.play

import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.gameLosing
import com.baduklens.core.play.PlayFixtures.roughAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A move is called a mistake only after its check: the engine's own move (A1 in these games) is
 * tried in its place, and the two boards that come of it are compared.
 */
class ReviewCheckTest {

    private val a1 = at("A1")

    /** By the game's own numbers Black lost 4, 9, 5 and 6 points with the moves 1, 3, 5 and 7. Nothing is checked yet. */
    private val unchecked = gameLosing(4.0, 9.0, 5.0, 6.0, checked = false)

    /** Lets the review ask for its checks one after the other; [leadAfter] answers each of them. */
    private fun checkAll(game: TeachingGame, leadAfter: (TeachingGame, Int) -> Double): TeachingGame {
        var now = game
        while (true) {
            val wanted = GameReview.next(now) as? ReviewSearch.Instead ?: return now
            now = now.checked(wanted.index, Check(wanted.move, leadAfter(now, wanted.index)))
        }
    }

    @Test
    fun `nothing is called a mistake before its check`() {
        assertEquals("the biggest loss is checked first", ReviewSearch.Instead(2, a1), GameReview.next(unchecked))
        assertFalse(GameReview.isDone(unchecked))
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(unchecked))
    }

    @Test
    fun `a checked move is rated against what the engine's own move led to`() {
        // Before move 3 the engine saw Black 16 points ahead, after it only 7. But after its own
        // move the next search says 8: the learner's move lost one point, not nine.
        val game = unchecked.checked(2, Check(a1, 8.0))

        assertEquals(RatedMove(index = 2, lost = 1.0, sure = true, checked = true), GameReview.rated(game)[1])
        assertEquals("the next biggest loss", ReviewSearch.Instead(6, a1), GameReview.next(game))
    }

    @Test
    fun `a loss that its check does not confirm is no mistake`() {
        val game = unchecked
            .checked(2, Check(a1, 8.0)) // one point lost, not nine
            .checked(6, Check(a1, 2.0)) // six, as it seemed
            .checked(4, Check(a1, 7.5)) // five and a half
            .checked(0, Check(a1, 20.0)) // four

        assertTrue(GameReview.isDone(game))
        assertEquals(listOf(7, 5, 1), GameReview.mistakes(game).map { it.moveNumber })
        assertEquals("the checked numbers are shown", listOf(6.0, 5.5, 4.0), GameReview.mistakes(game).map { it.lost })
    }

    @Test
    fun `three confirmed mistakes are enough`() {
        val reviewed = checkAll(gameLosing(5.0, 6.0, 7.0, 8.0, 9.0, checked = false)) { game, index -> game.judgements.getValue(index).blackLead }

        assertEquals("the two smallest losses are not looked at", setOf(4, 6, 8), reviewed.checks.keys)
        assertTrue(GameReview.isDone(reviewed))
        assertEquals(listOf(9, 7, 5), GameReview.mistakes(reviewed).map { it.moveNumber })
    }

    @Test
    fun `the review checks six moves at most`() {
        // Eight moves seem to have lost five points each, and no check confirms it:
        // after the engine's own move the board is worth what it was worth after the learner's.
        val seeming = gameLosing(5.0, 5.0, 5.0, 5.0, 5.0, 5.0, 5.0, 5.0, checked = false)
        val reviewed = checkAll(seeming) { game, index -> game.judgements.getValue(index + 1).blackLead }

        assertEquals(GameReview.MOST_CHECKS, reviewed.checks.size)
        assertTrue(GameReview.isDone(reviewed))
        assertEquals(emptyList<Mistake>(), GameReview.mistakes(reviewed))
    }

    @Test
    fun `a move that is rated roughly is searched to the end before it is checked`() {
        assertEquals(ReviewSearch.Played(3), GameReview.next(unchecked.roughAt(3)))
        assertEquals(ReviewSearch.Played(2), GameReview.next(unchecked.roughAt(2)))
    }

    @Test
    fun `a check of a move that is not the engine's first choice does not count`() {
        val game = unchecked.checked(2, Check(at("B1"), 8.0))

        assertEquals(RatedMove(index = 2, lost = 9.0, sure = true, checked = false), GameReview.rated(game)[1])
        assertEquals(ReviewSearch.Instead(2, a1), GameReview.next(game))
    }
}
