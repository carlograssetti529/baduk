package com.baduklens.core.play

import com.baduklens.core.model.Board
import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Position
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import kotlin.math.roundToInt

/** Who the learner plays against in a teaching game. */
enum class Opponent {
    /** Plays honest moves and eases off while it is ahead, the way a teacher does: the game stays close. */
    TEACHER,

    /** Always plays its best move. Handicap stones make the game fair. */
    FULL_STRENGTH,
}

/**
 * How a teaching game is set up. Build one with [of], which puts every value into its range.
 *
 * @param handicap what the learner gets ahead: 0 = an even game, in which White gets [komi] points
 *   for moving second; 1 = the learner moves first and White gets no points for it; 2 and more =
 *   that many stones of the learner on the board before White's first move.
 * @param learner the learner's colour. With a handicap it is Black.
 */
data class GameSetup(
    val size: Int = 9,
    val handicap: Int = 0,
    val learner: Stone = Stone.BLACK,
    val opponent: Opponent = Opponent.TEACHER,
    val rules: RuleSet = RuleSet.KOREAN,
    val komi: Double = rules.defaultKomi,
) {
    init {
        require(size in SIZES) { "A teaching game is played on a board of ${SIZES.joinToString()} lines, not $size" }
        require(handicap in 0..maxHandicap(size)) { "A handicap of $handicap does not fit a board of $size lines" }
        require(handicap == 0 || learner == Stone.BLACK) { "With a handicap the learner plays Black" }
    }

    /** The rules and komi in the form the engine wants. */
    val settings: GameSettings
        get() = GameSettings(rules, komi)

    /** The board before the first move: empty, or with the learner's handicap stones on it. */
    fun start(): Position {
        val stones = HandicapStones.of(size, handicap)
        val board = stones.fold(Board.empty(size)) { board, point -> board.with(point, Stone.BLACK) }
        // Handicap stones are Black's first move: White plays next.
        return Position(board, toPlay = if (stones.isEmpty()) Stone.BLACK else Stone.WHITE)
    }

    companion object {
        /** The board sizes a teaching game is offered on, smallest first. */
        val SIZES: List<Int> = listOf(9, 13, 19)

        /** White's points in a handicap game: half a point, so that no game ends in a draw. */
        const val HANDICAP_KOMI = 0.5

        /** More stones than this leave nothing to play for. */
        fun maxHandicap(size: Int): Int = if (size < 13) 5 else 9

        /**
         * A setup with every value in its range: a size the app does not offer becomes the nearest
         * one, a handicap that is too large the largest, and with a handicap the learner is Black.
         *
         * @param even the rules, and the komi of an even game (the user's settings).
         */
        fun of(size: Int, handicap: Int, learner: Stone, opponent: Opponent, even: GameSettings): GameSetup {
            val lines = SIZES.minBy { kotlin.math.abs(it - size) }
            val stones = handicap.coerceIn(0, maxHandicap(lines))
            return GameSetup(
                size = lines,
                handicap = stones,
                learner = if (stones > 0) Stone.BLACK else learner,
                opponent = opponent,
                rules = even.rules,
                komi = if (stones > 0) HANDICAP_KOMI else halfPoints(even.komi),
            )
        }

        /** The engine counts in whole and half points. */
        private fun halfPoints(komi: Double): Double = if (komi.isFinite()) (komi * 2).roundToInt() / 2.0 else 0.0
    }
}
