package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.model.Position

/**
 * Puts together why a suggested move is good. Where each part comes from:
 *
 *  - [TacticalReasons]  what the move does to the stones (rules, exact)
 *  - [Comparison]       what it means to get here before the opponent (a second search of the engine)
 *  - [RivalReasons]     how the move stands against the other suggestions
 *  - [Pictures]         the two board pictures
 */
internal object ExplanationBuilder {

    /**
     * @param index the place of the move in [candidates], 0 for the best.
     * @param otherwise the engine's search of "the opponent moves here first" for that move.
     * @return `null` if there is no such candidate.
     */
    fun build(position: Position, candidates: List<CandidateMove>, index: Int, otherwise: SearchState): MoveExplanation? {
        val candidate = candidates.getOrNull(index) ?: return null
        val comparison = Comparison.of(position, candidate, otherwise)
        val (ifPlayed, ifNot) = Pictures.of(position, candidate, comparison)
        return MoveExplanation(
            candidate = candidate,
            mover = position.toPlay,
            isBest = index == 0,
            moveReasons = TacticalReasons.of(position, candidate),
            comparisonReasons = comparison.reasons,
            rivalReasons = RivalReasons.of(candidates, index),
            ifPlayed = ifPlayed,
            ifNot = ifNot,
            isComparing = candidate.move != null && otherwise is SearchState.Running,
        )
    }
}
