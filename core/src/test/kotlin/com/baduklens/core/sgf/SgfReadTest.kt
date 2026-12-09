package com.baduklens.core.sgf

import com.baduklens.core.boardOf
import com.baduklens.core.model.Point
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SgfReadTest {

    @Test
    fun `moves are played with the rules, so captured stones disappear`() {
        // Black B5, White A5, Black A4: the white corner stone is captured.
        val read = Sgf.read("(;GM[1]SZ[5];B[ba];W[aa];B[ab])")!!

        assertEquals(boardOf(".B...", "B....", ".....", ".....", "....."), read.position.board)
        assertEquals("White moves after Black's last move", Stone.WHITE, read.position.toPlay)
    }

    @Test
    fun `only the first variation is followed`() {
        val read = Sgf.read("(;SZ[9];B[aa](;W[bb];B[cc])(;W[dd]))")!!

        assertEquals(Stone.WHITE, read.position.board[1, 1])
        assertEquals(Stone.BLACK, read.position.board[2, 2])
        assertNull(read.position.board[3, 3])
    }

    @Test
    fun `blanks and line breaks may stand anywhere`() {
        val read = Sgf.read("  \n(; SZ[9]\n KM[0.5]\r\n AB[aa]\n [bb] ;\n W [cc] )\n")!!

        assertEquals(setOf(Point(0, 0), Point(1, 1)), read.position.board.points(Stone.BLACK).toSet())
        assertEquals(listOf(Point(2, 2)), read.position.board.points(Stone.WHITE))
        assertEquals(0.5, read.settings.komi, 0.0)
    }

    @Test
    fun `stone lists may be written as rectangles`() {
        val read = Sgf.read("(;SZ[9]AB[aa:cc]AW[ee][gg:hg];AE[bb])")!!

        assertEquals(8, read.position.board.points(Stone.BLACK).size)
        assertNull(read.position.board[1, 1])
        assertEquals(setOf(Point(4, 4), Point(6, 6), Point(7, 6)), read.position.board.points(Stone.WHITE).toSet())
    }

    @Test
    fun `an empty move and tt are passes`() {
        val read = Sgf.read("(;SZ[19];B[pd];W[];B[tt])")!!

        assertEquals(1, read.position.board.stoneCount)
        assertEquals(Stone.WHITE, read.position.toPlay)
    }

    @Test
    fun `without moves the file says who is to play`() {
        assertEquals(Stone.WHITE, Sgf.read("(;SZ[9]AB[aa]PL[W])")!!.position.toPlay)
        assertEquals(Stone.BLACK, Sgf.read("(;SZ[9]AB[aa])")!!.position.toPlay)
    }

    @Test
    fun `missing size, rules and komi get their usual values`() {
        val read = Sgf.read("(;GM[1])")!!

        assertEquals(19, read.position.size)
        assertEquals(RuleSet.KOREAN, read.settings.rules)
        assertEquals(6.5, read.settings.komi, 0.0)
    }

    @Test
    fun `rule names are matched loosely`() {
        assertEquals(RuleSet.CHINESE, Sgf.read("(;RU[chinese])")!!.settings.rules)
        assertEquals(7.5, Sgf.read("(;RU[Chinese])")!!.settings.komi, 0.0)
        assertEquals(RuleSet.NEW_ZEALAND, Sgf.read("(;RU[New Zealand])")!!.settings.rules)
        assertEquals(RuleSet.TROMP_TAYLOR, Sgf.read("(;RU[Tromp-Taylor])")!!.settings.rules)
        assertEquals(RuleSet.KOREAN, Sgf.read("(;RU[Ing])")!!.settings.rules)
    }

    @Test
    fun `a move the rules forbid is still placed`() {
        val read = Sgf.read("(;SZ[5];B[aa];W[aa])")!!

        assertEquals(Stone.WHITE, read.position.board[0, 0])
        assertEquals(Stone.BLACK, read.position.toPlay)
    }

    @Test
    fun `handicap stones written as moves of one colour are accepted`() {
        val read = Sgf.read("(;SZ[9];B[cc];B[gg];W[ee])")!!

        assertEquals(2, read.position.board.points(Stone.BLACK).size)
        assertEquals(Stone.BLACK, read.position.toPlay)
    }

    @Test
    fun `text that is not usable SGF gives null`() {
        for (bad in listOf("", "hello", "(", "()", "(;SZ[19:13])", "(;SZ[1])", "(;SZ[25])", "(;SZ[abc])", "(;B[aa]", "(;B[aa)")) {
            assertNull("\"$bad\" should not be readable", Sgf.read(bad))
        }
    }
}
