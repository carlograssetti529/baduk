package com.baduklens.app.feature.analysis

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The home screen: the board, the engine's advice, and the way to the camera.
 * This function only connects [AnalysisViewModel] to [AnalysisContent], which draws everything.
 */
@Composable
fun AnalysisScreen(
    onScan: () -> Unit,
    onSettings: () -> Unit,
    viewModel: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val actions = remember(viewModel, onScan, onSettings, context) {
        AnalysisActions(
            onScan = onScan,
            onSettings = onSettings,
            onShare = { PositionSharing.share(context, viewModel.state.value) },
            onBoardTap = viewModel::onBoardTap,
            onUndo = viewModel::onUndo,
            onPass = viewModel::onPass,
            onSwitchPlayer = viewModel::onSwitchPlayer,
            onEditTool = viewModel::onEditTool,
            onClearBoard = viewModel::onClearBoard,
            onThinkDeeper = viewModel::onThinkDeeper,
            onCandidateTap = viewModel::onCandidateTap,
            onPlayCandidate = viewModel::onPlayCandidate,
            onRetryEngine = viewModel::onRetryEngine,
            onNoticeShown = viewModel::onNoticeShown,
        )
    }
    AnalysisContent(state, actions)
}
