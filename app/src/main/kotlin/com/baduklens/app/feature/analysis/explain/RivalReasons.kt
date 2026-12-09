package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove

/** How a suggested move stands against the other suggestions. */
internal object RivalReasons {

    /** For the best move: the gap to the second best. For any other move: the gap to the best. */
    fun of(candidates: List<CandidateMove>, index: Int): List<Reason> {
        val best = candidates.firstOrNull() ?: return emptyList()
        val candidate = candidates.getOrNull(index) ?: return emptyList()
        val rival = if (index == 0) candidates.getOrNull(1) ?: return emptyList() else candidate
        val points = best.scoreLead - rival.scoreLead
        val winrate = best.winrate - rival.winrate
        return listOf(if (index == 0) Reason.NextBest(rival, points, winrate) else Reason.BestIsBetter(best, points, winrate))
    }
}
