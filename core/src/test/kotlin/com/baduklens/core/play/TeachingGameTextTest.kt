package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.choice
import com.baduklens.core.play.PlayFixtures.judgedAt
import com.baduklens.core.play.PlayFixtures.judgement
import com.baduklens.core.play.PlayFixtures.played
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeachingGameTextTest {

    private val game = PlayFixtures.game().played("C3", "G7", "pass")
        .judgedAt(0, judgement(1.5, choice("C3", 1.5, visits = 20, prior = 0.31), choice(null, -0.25, visits = 3, prior = 0.0125)))
        .judgedAt(2, judgement(-0.75, complete = false, visits = 4))

    private fun reread(game: TeachingGame): TeachingGame? = TeachingGameText.read(TeachingGameText.write(game))

    @Test
    fun `a game is written line by line`() {
        val expected = """
            BadukLens teaching game 1
            id 1000
            size 9
            handicap 0
            learner B
            opponent TEACHER
            rules korean
            komi 6.5
            moves cg gc pass
            at 0 30 1 1.5 0.5 cg/20/1.5/0.31 pass/3/-0.25/0.0125
            at 2 4 0 -0.75 0.5
        """.trimIndent() + "\n"

        assertEquals(expected, TeachingGameText.write(game).replace("\r\n", "\n"))
    }

    @Test
    fun `a game is read back as it was written`() {
        assertEquals(game, reread(game))
        assertEquals("before the first move", PlayFixtures.game(), reread(PlayFixtures.game()))
    }

    @Test
    fun `the setup is kept`() {
        val handicap = PlayFixtures.game(size = 19, handicap = 6, opponent = Opponent.FULL_STRENGTH).played("K10", "C3")
        val asWhite = PlayFixtures.game(size = 13, learner = Stone.WHITE).played("D4")

        assertEquals(handicap, reread(handicap))
        assertEquals(6, reread(handicap)!!.record.start.board.stoneCount)
        assertEquals(asWhite, reread(asWhite))
    }

    @Test
    fun `the end of a game is kept`() {
        val counted = game.pass()
        val resigned = game.resign(Stone.WHITE)

        assertEquals(GameEnding.Counted, reread(counted)!!.ending)
        assertEquals(counted, reread(counted))
        assertEquals(GameEnding.Resigned(Stone.WHITE), reread(resigned)!!.ending)
    }

    @Test
    fun `the checks of the review are kept with a finished game`() {
        val reviewed = game.resign(Stone.BLACK).checked(0, Check(at("E5"), 1.25)).checked(2, Check(at("D4"), -3.0))

        assertTrue(TeachingGameText.write(reviewed).replace("\r\n", "\n").endsWith("check 0 ee 1.25\ncheck 2 df -3.0\n"))
        assertEquals(reviewed, reread(reviewed))
    }

    @Test
    fun `a check that cannot be read is left out, and the game stays`() {
        val reviewed = game.resign(Stone.BLACK).checked(0, Check(at("E5"), 1.25))
        val text = TeachingGameText.write(reviewed)
        fun checksOf(changed: String) = TeachingGameText.read(changed)!!.checks

        assertEquals(mapOf(0 to Check(at("E5"), 1.25)), checksOf(text))
        assertEquals("a point outside the board", emptyMap<Int, Check>(), checksOf(text.replace("check 0 ee", "check 0 zz")))
        assertEquals("a move the game does not have", emptyMap<Int, Check>(), checksOf(text.replace("check 0 ", "check 3 ")))
        assertEquals("no number", emptyMap<Int, Check>(), checksOf(text.replace("ee 1.25", "ee")))
        assertEquals("a game that is still played is not reviewed", emptyMap<Int, Check>(), checksOf(text.replace("ending resigned B", "")))
    }

    @Test
    fun `text that is not a game is not read`() {
        val text = TeachingGameText.write(game)

        assertNull(TeachingGameText.read(""))
        assertNull(TeachingGameText.read("hello"))
        assertNull("another version of the file", TeachingGameText.read(text.replace("game 1", "game 2")))
        assertNull("no board size", TeachingGameText.read(text.replace("size 9", "")))
        assertNull("a board size the game is not played on", TeachingGameText.read(text.replace("size 9", "size 10")))
        assertNull("a move the rules do not allow", TeachingGameText.read(text.replace("moves cg gc", "moves cg cg")))
        assertNull("a move outside the board", TeachingGameText.read(text.replace("moves cg gc", "moves cg zz")))
        assertNull("an ending the moves do not fit", TeachingGameText.read(text.replace("moves", "ending counted\nmoves")))
        assertNull("nobody resigned", TeachingGameText.read(text.replace("moves", "ending resigned\nmoves")))
    }

    @Test
    fun `lines this version does not know are skipped`() {
        assertEquals(game, TeachingGameText.read(TeachingGameText.write(game) + "clock 12:30\n"))
    }

    @Test
    fun `a judgement that cannot be read is left out, and the game stays`() {
        val text = TeachingGameText.write(game)

        assertEquals(setOf(2), TeachingGameText.read(text.replace("cg/20/1.5/0.31", "cg/20/1.5"))!!.judgements.keys)
        assertEquals("a position the game does not have", setOf(0), TeachingGameText.read(text.replace("at 2 ", "at 7 "))!!.judgements.keys)
    }
}
