package com.baduklens.core.play

import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.stoneFromLetter
import com.baduklens.core.notation.stoneLetter

/**
 * A [Mistake] as one line of text, the way the phone keeps it. The parts, with "|" between them:
 *
 *     game | move number | points lost | board size | side to move | ko point | last move |
 *     the learner's move | the better moves | black stones | white stones
 *
 *     1765432100000|37|6.4|19|B|-|pd|qf|qcpc|pdppdd|dpdcqp
 *
 * Points are written as in [PlayText]. Lines of this form are on learners' phones: add parts at
 * the end only, and keep reading the old ones.
 */
object MistakeText {

    private const val SEPARATOR = "|"
    private const val PARTS = 11

    fun write(mistake: Mistake): String {
        val board = mistake.position.board
        return listOf(
            mistake.gameId.toString(),
            mistake.moveNumber.toString(),
            mistake.lost.toString(),
            board.size.toString(),
            stoneLetter(mistake.position.toPlay),
            PlayText.maybe(mistake.position.koPoint),
            PlayText.maybe(mistake.lastMove),
            PlayText.move(mistake.played),
            PlayText.points(mistake.better),
            PlayText.points(board.points(Stone.BLACK)),
            PlayText.points(board.points(Stone.WHITE)),
        ).joinToString(SEPARATOR)
    }

    /** `null` for a line that is not a mistake: it is left out, and the others are kept. */
    fun read(line: String): Mistake? {
        val parts = line.split(SEPARATOR)
        if (parts.size < PARTS) return null
        val size = parts[3].toIntOrNull() ?: return null
        val board = PlayText.board(size, black = parts[9], white = parts[10]) ?: return null
        val toPlay = stoneFromLetter(parts[4]) ?: return null
        val better = PlayText.points(parts[8], size)?.takeIf { it.isNotEmpty() } ?: return null
        return Mistake(
            gameId = parts[0].toLongOrNull() ?: return null,
            moveNumber = parts[1].toIntOrNull()?.takeIf { it >= 1 } ?: return null,
            position = Position(board, toPlay, koPoint = optional(parts[5], size) { return null }),
            lastMove = optional(parts[6], size) { return null },
            played = if (parts[7] == PlayText.PASS) null else PlayText.point(parts[7], size) ?: return null,
            lost = parts[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null,
            better = better,
        )
    }

    /** A point that may be missing ("-"); [unreadable] is called for text that is neither. */
    private inline fun optional(text: String, size: Int, unreadable: () -> Nothing) =
        if (text == PlayText.NONE) null else PlayText.point(text, size) ?: unreadable()
}
