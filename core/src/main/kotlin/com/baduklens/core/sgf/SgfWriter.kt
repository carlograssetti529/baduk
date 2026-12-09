package com.baduklens.core.sgf

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.stoneLetter

/**
 * Writes a position as SGF text. The result is a file with one node that sets up the stones:
 *
 *     (;GM[1]FF[4]CA[UTF-8]AP[BadukLens]SZ[19]RU[Korean]KM[6.5]PL[B]AB[pd][dp]AW[dd]C[comment])
 *
 * GM[1] = the game is Go, FF[4] = SGF version 4, CA = text encoding, AP = the writing program,
 * SZ = board size, RU = rules, KM = komi, PL = player to move, AB / AW = black / white stones, C = comment.
 */
internal object SgfWriter {

    /** The SGF text for [position]. AB, AW and C are left out when there is nothing to write. */
    fun write(position: Position, settings: GameSettings, comment: String?): String {
        val board = position.board
        return buildString {
            append("(;GM[1]FF[4]CA[UTF-8]AP[BadukLens]")
            append("SZ[${board.size}]")
            append("RU[${sgfNameOf(settings.rules)}]")
            append("KM[${settings.komi}]")
            append("PL[${stoneLetter(position.toPlay)}]")
            append(stoneList("AB", board.points(Stone.BLACK)))
            append(stoneList("AW", board.points(Stone.WHITE)))
            if (comment != null) append("C[${escaped(comment)}]")
            append(")")
        }
    }

    /** For example "AB[pd][dp]"; nothing at all when there are no [points]. */
    private fun stoneList(property: String, points: List<Point>): String =
        if (points.isEmpty()) "" else property + points.joinToString("") { "[${sgfTextOf(it)}]" }

    /** A "]" would end the comment and a "\" has a special meaning in SGF, so both get a "\" in front. */
    private fun escaped(text: String): String = text.replace("\\", "\\\\").replace("]", "\\]")
}
