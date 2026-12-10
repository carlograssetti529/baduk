package com.baduklens.core.play

import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/** One move the engine looked at in a position of the game. */
data class Choice(
    /** Where to play; `null` is a pass. */
    val move: Point?,
    /** How many playouts went into it. More playouts = a more trustworthy number. */
    val visits: Int,
    /** Black's expected lead in points after this move; negative when White is ahead. */
    val blackLead: Double,
    /** How natural the neural network finds the move before any search, 0.0 .. 1.0. */
    val prior: Double,
) {
    fun leadFor(stone: Stone): Double = if (stone == Stone.BLACK) blackLead else -blackLead
}

/**
 * What the game would be worth if the learner had played the engine's move in one position. The
 * review plays that move and searches the board after it, exactly as the board after the learner's
 * own move was searched: only then can the two moves be compared (see [GameReview]).
 */
data class Check(
    /** The engine's first choice in that position: the move that was tried instead of the learner's. */
    val move: Point,
    /** Black's expected lead in points after it and the best answer to it. */
    val blackLead: Double,
)

/**
 * What the engine thinks of one position of a teaching game: who is ahead, and the moves it would
 * play. It is the small part of an [AnalysisResult] that the game keeps - and saves - for its review.
 */
data class Judgement(
    val visits: Int,
    /** Black's expected lead in points if the side to move plays the engine's first choice. */
    val blackLead: Double,
    /** Black's chance of winning, 0.0 .. 1.0. */
    val blackWinrate: Double,
    /** The engine's moves, best first. */
    val choices: List<Choice>,
    /** `false` for the report of a search that was stopped early: its numbers are rough. */
    val complete: Boolean,
) {
    fun leadFor(stone: Stone): Double = if (stone == Stone.BLACK) blackLead else -blackLead

    /** Black's lead after [move] as this search saw it; `null` if the search did not look at the move. */
    fun leadAfter(move: Point?): Double? = choices.firstOrNull { it.move == move }?.blackLead

    /** A finished search beats a stopped one; between two of a kind the one that looked further. */
    fun isBetterThan(other: Judgement): Boolean =
        if (complete != other.complete) complete else visits > other.visits

    companion object {
        /** The review looks at the first choice and at the few moves that are about as good. */
        const val CHOICES_KEPT = 6

        /**
         * @param alsoKeep a move whose numbers are kept even if it is not among the first choices:
         *   the move the engine goes on to play. The review wants to know what was expected of it.
         * @param complete the search ran to its end.
         */
        fun of(result: AnalysisResult, alsoKeep: Point? = null, complete: Boolean = result.isFinal): Judgement {
            val first = result.suggestions.take(CHOICES_KEPT)
            val extra = result.suggestions.drop(CHOICES_KEPT).firstOrNull { alsoKeep != null && it.move == alsoKeep }
            // The engine's number for the position is an average over everything it tried, the weaker
            // moves included. The number of its first choice says what the position is worth.
            val best = result.best
            return Judgement(
                visits = result.visits,
                blackLead = rounded(best?.blackScoreLead ?: result.blackScoreLead, POINT_STEPS),
                blackWinrate = rounded(best?.blackWinrate ?: result.blackWinrate, SHARE_STEPS),
                choices = (first + listOfNotNull(extra)).map(::choiceOf),
                complete = complete,
            )
        }

        private fun choiceOf(suggestion: MoveSuggestion) = Choice(
            move = suggestion.move,
            visits = suggestion.visits,
            blackLead = rounded(suggestion.blackScoreLead, POINT_STEPS),
            prior = rounded(suggestion.prior, SHARE_STEPS),
        )

        // The engine's numbers are not as exact as their many digits. Short numbers keep the saved game small.
        private const val POINT_STEPS = 100
        private const val SHARE_STEPS = 10_000

        private fun rounded(value: Double, steps: Int): Double =
            if (value.isFinite()) Math.round(value * steps) / steps.toDouble() else 0.0
    }
}
