package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.AnalysisUiState
import com.baduklens.app.feature.analysis.SearchKey
import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.engine.EngineState

/**
 * The question behind picture 2 of an explanation: "what if the opponent moves here first?".
 * The engine searches the same stones with the opponent to move, and has to choose the first move
 * near the explained move - or pass, if there is nothing to gain there.
 */
internal object OpponentFirst {

    /** A comparison does not need more playouts than this, even after "think deeper". */
    private const val MAX_VISITS = 600

    /** The search to run for [state]; `null` if no move is being explained or the main search is not done yet. */
    fun keyFor(state: AnalysisUiState): SearchKey? {
        val finished = state.search as? SearchState.Finished ?: return null
        if (state.isEditing || state.engine !is EngineState.Ready) return null
        val move = state.previewed?.let { state.candidates.getOrNull(it) }?.move ?: return null

        val opponentToMove = Position(state.position.board, state.position.toPlay.opponent)
        val here = LocalArea.around(move, state.position.size).filter { GoRules.isLegal(opponentToMove, it) }
        if (here.isEmpty()) return null
        return SearchKey(
            record = GameRecord.startingFrom(opponentToMove),
            game = state.settings.gameSettings,
            maxVisits = finished.maxVisits.coerceAtMost(MAX_VISITS),
            withOwnership = true,
            active = true,
            firstMoveAmong = here + null, // null = a pass
        )
    }
}
