package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baduklens.engine.EngineState

/**
 * Everything beside (or below) the board. Which cards appear depends on the situation:
 * editing tools, the engine's state while it is not ready, a welcome on an empty board,
 * or the evaluation with the list of best moves.
 */
@Composable
internal fun AnalysisPanel(state: AnalysisUiState, actions: AnalysisActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.isEditing) EditToolbar(state, actions)
        if (state.engine !is EngineState.Ready) EngineStatusCard(state.engine, state.hasNetworks, actions.onRetryEngine)
        when {
            state.isEditing -> Unit
            state.position.board.isEmpty -> WelcomeCard(actions.onScan)
            else -> {
                EvaluationCard(state, actions)
                CandidateList(state, actions)
            }
        }
    }
}
