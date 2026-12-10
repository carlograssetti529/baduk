package com.baduklens.app.feature.play

import com.baduklens.app.data.AppSettings
import com.baduklens.app.data.play.SavedGame
import com.baduklens.app.feature.play.PlayDriver.Companion.at
import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Check
import com.baduklens.core.play.Choice
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.Judgement
import com.baduklens.core.play.Opponent
import com.baduklens.core.play.TeachingGame
import com.baduklens.engine.EngineState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the play screen shows of a game, built without a view model. */
class PlayUiTest {

    private fun game(komi: Double = 6.5): TeachingGame =
        TeachingGame.start(GameSetup.of(9, 0, Stone.BLACK, Opponent.TEACHER, GameSettings(RuleSet.KOREAN, komi)), now = 1_000L)

    private fun judgement(blackLead: Double, vararg moves: Pair<String?, Double>, complete: Boolean = true) =
        Judgement(visits = 20, blackLead, blackWinrate = 0.5, moves.map { Choice(it.first?.let(::at), 10, it.second, 0.2) }, complete)

    private fun TeachingGame.judgedAt(index: Int, judgement: Judgement) = judged(recordAt(index), judgement)

    private fun shown(game: TeachingGame?, thinking: Thinking = Thinking.Quiet, choosing: Boolean = false, settings: AppSettings = AppSettings()) =
        PlayUi.of(SavedGame(game), thinking, wish = null, choosing, notice = null, settings, EngineState.Stopped, hasNetworks = true)

    @Test
    fun `an engine that gives up has lost`() {
        val result = shown(game().play(at("C3"))!!.resign(Stone.WHITE)).result!!

        assertEquals(Outcome.WON, result.outcome)
        assertTrue(result.resigned)
        assertNull(result.margin)
    }

    @Test
    fun `a game is being counted until the engine has looked at its last position`() {
        val passed = game().play(at("C3"))!!.pass().pass()
        assertEquals(Outcome.COUNTING, shown(passed).result!!.outcome)
        assertEquals("a rough look is no count", Outcome.COUNTING, shown(passed.judgedAt(1, judgement(4.0, complete = false))).result!!.outcome)

        val counted = shown(passed.judgedAt(1, judgement(-4.0))).result!!
        assertEquals(Outcome.LOST, counted.outcome)
        assertEquals(3.5, counted.margin!!, 0.0)
    }

    @Test
    fun `with a komi of whole points a game can end in a draw`() {
        val passed = game(komi = 6.0).play(at("C3"))!!.pass().pass().judgedAt(1, judgement(0.2))

        assertEquals(Outcome.DRAW, shown(passed).result!!.outcome)
        assertEquals(0.0, shown(passed).result!!.margin!!, 0.0)
    }

    @Test
    fun `the areas are shaded once the engine has counted them`() {
        val passed = game().play(at("C3"))!!.pass().pass().judgedAt(1, judgement(4.0))
        val territory = List(81) { 1f }

        assertFalse(shown(passed, Thinking.Reviewing()).result!!.counted)
        assertEquals(territory, shown(passed, Thinking.Reviewing(territory)).result!!.decorations.ownership)
        assertEquals(territory, shown(passed, Thinking.Reviewed(territory)).result!!.decorations.ownership)
    }

    @Test
    fun `a pass that was a mistake has no cross on the board`() {
        // The learner passed where D4 was worth six points, and then gave up. The review has tried D4.
        val lost = game().play(at("C3"))!!.play(at("G7"))!!.pass().play(at("D4"))!!.resign(Stone.BLACK)
            .judgedAt(0, judgement(1.0))
            .judgedAt(1, judgement(1.0))
            .judgedAt(2, judgement(1.0, "D4" to 1.0))
            .judgedAt(3, judgement(-5.0, "D4" to -5.0))
            .checked(2, Check(at("D4"), 1.0))
        assertFalse("not before the check", shown(lost.copy(checks = emptyMap())).result!!.review.done)
        val mistake = shown(lost).result!!.review.mistakes.single()

        assertEquals(3, mistake.moveNumber)
        assertEquals(6.0, mistake.lost, 0.0)
        assertTrue(mistake.passed)
        assertTrue(mistake.decorations.letters.isEmpty())
        assertEquals(setOf(at("D4")), mistake.decorations.attention)
        assertEquals("the engine's last stone is marked", at("G7"), mistake.decorations.lastMove)
    }

    @Test
    fun `the engine's move is shown while a game is played`() {
        val playing = game().play(at("C3"))!!
        val thinking = shown(playing, Thinking.Moving(0.5f)).game!!
        assertFalse(thinking.yourTurn)
        assertEquals(0.5f, thinking.progress)
        assertEquals(at("C3"), thinking.decorations.lastMove)

        val answered = shown(playing.play(at("G7"))!!, Thinking.Moving(1f)).game!!
        assertTrue(answered.yourTurn)
        assertNull("a report about the engine's move does not belong to the learner's turn", answered.progress)
    }

    @Test
    fun `the board is drawn as the settings say`() {
        val plain = AppSettings(showCoordinates = false)

        assertFalse(shown(game(), settings = plain).game!!.decorations.showCoordinates)
        assertTrue(shown(game()).game!!.decorations.showCoordinates)
    }

    @Test
    fun `the setup page follows the rules and the komi of the settings`() {
        val chinese = AppSettings(rules = RuleSet.CHINESE, komi = 7.5)
        val setup = shown(null, settings = chinese).setup!!.setup

        assertEquals(RuleSet.CHINESE, setup.rules)
        assertEquals(7.5, setup.komi, 0.0)
        assertEquals(PlayStage.SETUP, shown(game().resign(Stone.BLACK), choosing = true).stage)
    }
}
