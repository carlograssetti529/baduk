package com.baduklens.app.feature.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The teaching game: the learner chooses a game, plays it against the engine, and sees its review.
 * This function only connects [PlayViewModel] to [PlayContent], which draws everything.
 *
 * @param onStudy opens the analysis screen; the position to study is on its board by then.
 * @param onTrain opens the daily training.
 */
@Composable
fun PlayScreen(
    onBack: () -> Unit,
    onStudy: () -> Unit,
    onTrain: () -> Unit,
    viewModel: PlayViewModel = viewModel(factory = PlayViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onStudy, onTrain) {
        PlayActions(
            onBack = onBack,
            onSize = viewModel::onSize,
            onHandicap = viewModel::onHandicap,
            onColour = viewModel::onColour,
            onOpponent = viewModel::onOpponent,
            onStart = viewModel::onStart,
            onBoardTap = viewModel::onBoardTap,
            onPass = viewModel::onPass,
            onUndo = viewModel::onUndo,
            onResign = viewModel::onResign,
            onRetry = viewModel::onRetry,
            onRetryEngine = viewModel::onRetryEngine,
            onNoticeShown = viewModel::onNoticeShown,
            onStudy = { moveNumber ->
                viewModel.onStudy(moveNumber)
                onStudy()
            },
            onTrain = onTrain,
            onNewGame = viewModel::onNewGame,
        )
    }
    PlayContent(state, actions)
}
