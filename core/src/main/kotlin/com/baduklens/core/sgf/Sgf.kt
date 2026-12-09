package com.baduklens.core.sgf

import com.baduklens.core.model.Board
import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Position

/**
 * SGF is the standard file format for Go positions and games.
 *
 * The work is done in the small files next to this one: `SgfWriter` (writing), `SgfParser`
 * (splitting the text into nodes) and `SgfReplay` (putting stones and moves on a board).
 */
object Sgf {

    /** The board size of a file that does not name one. */
    private const val DEFAULT_SIZE = 19

    /**
     * Writes [position] as an SGF file with setup stones (AB / AW), the player to move (PL),
     * the board size, rules and komi. [comment] becomes the root comment (C).
     */
    fun write(position: Position, settings: GameSettings = GameSettings(), comment: String? = null): String =
        SgfWriter.write(position, settings, comment)

    /**
     * Reads the position at the END of the main line of an SGF file: setup stones first, then every
     * move of the main line played with the normal rules. Returns `null` if the text is not usable SGF.
     */
    fun read(sgf: String): SgfPosition? {
        val nodes = SgfParser(sgf).mainLine() ?: return null
        val root = nodes.firstOrNull() ?: return null
        val size = boardSizeOf(root) ?: return null

        val replay = SgfReplay(size)
        nodes.forEach { replay.apply(it) }

        val rules = ruleSetFromSgf(root.value("RU"))
        val komi = root.value("KM")?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: rules.defaultKomi
        return SgfPosition(replay.result(), GameSettings(rules, komi))
    }

    /** The size named by SZ; `null` for a size this app cannot show (too big, too small, not square). */
    private fun boardSizeOf(root: SgfNode): Int? {
        val text = root.value("SZ") ?: return DEFAULT_SIZE
        return text.toIntOrNull()?.takeIf { it in Board.MIN_SIZE..Board.MAX_SIZE }
    }
}

/** A position read from an SGF file, with the rules and komi when the file names them. */
data class SgfPosition(val position: Position, val settings: GameSettings)
