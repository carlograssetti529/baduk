package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove

/**
 * One reason why a move is good, as plain numbers. `ReasonText.kt` turns each into a sentence.
 *
 * The reasons come from three sources, and [MoveExplanation] keeps them apart:
 * the rules (facts), a comparison with the opponent moving first, and the other suggested moves.
 */
internal sealed interface Reason {

    // ---- What the move does at once. These follow from the rules: see core/insight/MoveFacts.kt ----

    data class Captures(val stones: Int) : Reason

    /** The capture starts a ko. */
    data object TakesKo : Reason

    /** Own stones that could be captured are safe now. */
    data class Rescues(val stones: Int) : Reason

    data class Atari(val stones: Int) : Reason

    data class Joins(val groups: Int) : Reason

    /** The move sits where [groups] of the opponent's groups could have joined. */
    data class Cuts(val groups: Int) : Reason

    /** The stone itself can be captured at once. */
    data object Sacrifice : Reason

    /** Stones captured while the expected sequence is played out. */
    data class LineCaptures(val byMover: Int, val byOpponent: Int) : Reason

    // ---- Set against "the opponent moves here first". These are forecasts of the engine. ----

    /** The opponent's stones that are expected to die only if the mover gets here first. */
    data class Kills(val stones: Int) : Reason

    /** The mover's stones that are expected to live only if the mover gets here first. */
    data class Saves(val stones: Int) : Reason

    /** Empty points that are expected to become the mover's only if the mover gets here first. */
    data class GainsArea(val points: Int) : Reason

    /** How many points better off the mover is by getting here first. Can be below 1. */
    data class Worth(val points: Double) : Reason

    /** The opponent's best move in this part of the board; often the very same point. */
    data class OpponentsMove(val coordinate: String, val isSamePoint: Boolean) : Reason

    /** The opponent has no move here that is better than a pass: nothing is urgent here for the opponent. */
    data object OpponentWouldPass : Reason

    // ---- Set against the other suggested moves. Forecasts of the engine as well. ----

    /** For the best move: how far the second best is behind. */
    data class NextBest(val other: CandidateMove, val points: Double, val winrate: Double) : Reason

    /** For any other move: how far the best one is ahead. */
    data class BestIsBetter(val best: CandidateMove, val points: Double, val winrate: Double) : Reason
}
