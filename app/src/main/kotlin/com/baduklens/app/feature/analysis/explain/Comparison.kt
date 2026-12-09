package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.insight.OwnershipShift
import com.baduklens.core.insight.OwnershipShifts
import com.baduklens.core.model.Position
import com.baduklens.core.notation.GtpCoordinates

/**
 * The explained move set against "the opponent moves here first" (the search of [OpponentFirst]).
 * Go players measure a move like this: what is the difference between my getting there first and yours?
 */
internal class Comparison private constructor(
    /**
     * The opponent's best move here with its expected continuation.
     * `null` if unknown, or if the opponent would rather pass ([reasons] then says so).
     */
    val reply: MoveSuggestion?,
    /** The stones and points whose expected owner depends on who moves here first. */
    val shift: OwnershipShift?,
    /** The engine's forecast of every point's owner if the opponent moves first. */
    val forecastIfNot: List<Float>?,
    val reasons: List<Reason>,
) {
    companion object {
        /** A group of fewer points than this is not worth calling an area. */
        private const val MIN_AREA = 3

        val NONE = Comparison(reply = null, shift = null, forecastIfNot = null, reasons = emptyList())

        fun of(position: Position, candidate: CandidateMove, otherwise: SearchState): Comparison {
            val move = candidate.move ?: return NONE
            val result = (otherwise as? SearchState.Finished)?.result ?: return NONE
            val reply = result.best ?: return NONE
            if (reply.move == null) return Comparison(null, null, null, listOf(Reason.OpponentWouldPass))
            val mover = position.toPlay

            val forecastIfNot = result.ownership
            val shift = if (candidate.ownership != null && forecastIfNot != null) {
                OwnershipShifts.between(position.board, mover, candidate.ownership, forecastIfNot)?.around(move, LocalArea.REACH)
            } else {
                null
            }
            val reasons = buildList {
                if (shift != null) {
                    if (shift.killed.isNotEmpty()) add(Reason.Kills(shift.killed.size))
                    if (shift.saved.isNotEmpty()) add(Reason.Saves(shift.saved.size))
                    if (shift.gained.size >= MIN_AREA) add(Reason.GainsArea(shift.gained.size))
                }
                add(Reason.Worth(candidate.scoreLead - result.scoreLeadFor(mover)))
                add(Reason.OpponentsMove(GtpCoordinates.format(reply.move, position.size), isSamePoint = reply.move == move))
            }
            return Comparison(reply, shift, forecastIfNot, reasons)
        }
    }
}
