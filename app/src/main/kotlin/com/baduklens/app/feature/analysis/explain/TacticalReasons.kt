package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.core.insight.LineFactsFinder
import com.baduklens.core.insight.MoveFactsFinder
import com.baduklens.core.model.Position

/** The reasons that follow from the rules alone: what the move does to the stones on the board. */
internal object TacticalReasons {

    fun of(position: Position, candidate: CandidateMove): List<Reason> {
        val move = candidate.move ?: return emptyList() // a pass does nothing on the board
        val facts = MoveFactsFinder.of(position, move) ?: return emptyList()
        val line = LineFactsFinder.of(position, candidate.variation)
        return buildList {
            when {
                facts.startsKo -> add(Reason.TakesKo)
                facts.captured.isNotEmpty() -> add(Reason.Captures(facts.captured.size))
            }
            if (facts.rescued.isNotEmpty()) add(Reason.Rescues(facts.rescued.size))
            if (facts.inAtari.isNotEmpty()) add(Reason.Atari(facts.inAtari.size))
            if (facts.groupsJoined > 0) add(Reason.Joins(facts.groupsJoined))
            if (facts.groupsKeptApart > 0) add(Reason.Cuts(facts.groupsKeptApart))
            if (facts.liberties == 1 && facts.captured.isEmpty()) add(Reason.Sacrifice)
            // Worth a line only if the sequence takes more stones than the move itself does.
            if (line.capturedByFirst > facts.captured.size || line.capturedBySecond > 0) {
                add(Reason.LineCaptures(byMover = line.capturedByFirst, byOpponent = line.capturedBySecond))
            }
        }
    }
}
