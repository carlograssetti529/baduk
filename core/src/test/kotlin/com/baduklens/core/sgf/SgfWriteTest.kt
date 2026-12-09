package com.baduklens.core.sgf

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Position
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SgfWriteTest {

    @Test
    fun `a position is written as one setup node`() {
        val position = positionOf(Stone.BLACK, "...", ".B.", "..W")

        assertEquals(
            "(;GM[1]FF[4]CA[UTF-8]AP[BadukLens]SZ[3]RU[Korean]KM[6.5]PL[B]AB[bb]AW[cc])",
            Sgf.write(position),
        )
    }

    @Test
    fun `an empty board has no stone lists`() {
        val sgf = Sgf.write(Position.empty(9))

        assertTrue(sgf, "AB" !in sgf && "AW" !in sgf)
    }

    @Test
    fun `brackets and backslashes in a comment are escaped`() {
        val sgf = Sgf.write(Position.empty(9), comment = """a]b\c""")

        assertTrue(sgf, sgf.endsWith("""C[a\]b\\c])"""))
    }

    @Test
    fun `what is written can be read back`() {
        val position = positionOf(
            Stone.WHITE,
            "B...W",
            ".B.W.",
            "..B..",
            ".W.B.",
            "W...B",
        )
        val settings = GameSettings(RuleSet.CHINESE, komi = 5.5)

        val read = Sgf.read(Sgf.write(position, settings, comment = "tricky ] comment"))

        assertEquals(SgfPosition(position, settings), read)
    }

    @Test
    fun `every rule set survives writing and reading`() {
        for (rules in RuleSet.entries) {
            val read = Sgf.read(Sgf.write(Position.empty(19), GameSettings(rules)))
            assertEquals(rules, read?.settings?.rules)
            assertEquals(rules.defaultKomi, read!!.settings.komi, 0.0)
        }
    }
}
