package com.baduklens.core.play

import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MistakeTextTest {

    private val small = Mistake(
        gameId = 1_000L,
        moveNumber = 3,
        position = PlayFixtures.game().let { game -> checkNotNull(game.play(at("C3"))?.play(at("G7"))).record.current },
        lastMove = at("G7"),
        played = at("E5"),
        lost = 6.0,
        better = listOf(at("D4")),
    )

    @Test
    fun `a mistake is one line of text`() {
        assertEquals("1000|3|6.0|9|B|-|gc|ee|df|cg|gc", MistakeText.write(small))
    }

    @Test
    fun `a mistake is read back as it was written`() {
        assertEquals(small, MistakeText.read(MistakeText.write(small)))
    }

    @Test
    fun `everything about a mistake is kept`() {
        val position = positionOf(
            Stone.WHITE,
            ".........",
            "..BW.....",
            ".BW.W....",
            "..BW.....",
            ".........",
            ".........",
            "......B..",
            ".........",
            ".........",
        ).copy(koPoint = at("D7"))
        val mistake = Mistake(1_765_432_100_000L, 148, position, lastMove = null, played = null, lost = 12.75, better = listOf(at("G7"), at("A1")))

        assertEquals(mistake, MistakeText.read(MistakeText.write(mistake)))
    }

    @Test
    fun `an empty board can be written`() {
        val mistake = small.copy(position = Position.empty(13), lastMove = null)

        assertEquals(mistake, MistakeText.read(MistakeText.write(mistake)))
    }

    @Test
    fun `parts added by a later version of the app are skipped`() {
        assertEquals(small, MistakeText.read(MistakeText.write(small) + "|something new"))
    }

    @Test
    fun `a line that is not a mistake is not read`() {
        val good = "1000|3|6.0|9|B|-|gc|ee|df|cg|gc"
        fun with(part: Int, text: String) = good.split("|").toMutableList().also { it[part] = text }.joinToString("|")

        assertNull(MistakeText.read(""))
        assertNull(MistakeText.read("1000|3|6.0|9|B"))
        assertNull("the game", MistakeText.read(with(0, "x")))
        assertNull("the move number", MistakeText.read(with(1, "0")))
        assertNull("the points lost", MistakeText.read(with(2, "NaN")))
        assertNull("the board size", MistakeText.read(with(3, "99")))
        assertNull("the side to move", MistakeText.read(with(4, "?")))
        assertNull("a ko point outside the board", MistakeText.read(with(5, "zz")))
        assertNull("the last move", MistakeText.read(with(6, "g")))
        assertNull("the learner's move", MistakeText.read(with(7, "")))
        assertNull("no better move", MistakeText.read(with(8, "-")))
        assertNull("half a point", MistakeText.read(with(9, "cgc")))
        assertNull("two stones on one point", MistakeText.read(with(10, "cg")))
    }
}
