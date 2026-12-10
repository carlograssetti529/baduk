package com.baduklens.app.feature.play

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.EngineStatusCard
import com.baduklens.app.ui.board.GoBoardView
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.core.model.Stone

/**
 * A game while it is played: the board, whose turn it is, and what the engine is doing.
 * Upright the board is on top; on its side ([wide]) it is on the left, with the buttons beside it.
 */
@Composable
internal fun GamePage(game: GameUi, state: PlayUiState, actions: PlayActions, wide: Boolean, modifier: Modifier = Modifier) {
    if (wide) {
        Row(modifier.fillMaxSize()) {
            Board(game, actions, Modifier.fillMaxHeight().padding(8.dp))
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 12.dp, bottom = 12.dp)) {
                GameButtonsRow(game, actions)
                GamePanel(game, state, actions, Modifier)
            }
        }
    } else {
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Board(game, actions, Modifier.fillMaxWidth().padding(8.dp))
            GamePanel(game, state, actions, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 16.dp))
        }
    }
}

/** The view model decides whether a tap is a move: it takes none while the engine is to move. */
@Composable
private fun Board(game: GameUi, actions: PlayActions, modifier: Modifier) {
    GoBoardView(board = game.board, modifier = modifier, decorations = game.decorations, onPointTap = actions.onBoardTap)
}

@Composable
private fun GamePanel(game: GameUi, state: PlayUiState, actions: PlayActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TurnLine(game)
        if (game.enginePassed) {
            Card(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.play_engine_passed), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
        when {
            game.failure != null -> SearchFailureCard(R.string.play_search_failed, game.failure, actions.onRetry)
            // Why the engine does not answer: its network is still loading, or it could not be loaded.
            !state.engineReady -> EngineStatusCard(state.engine, state.hasNetworks, actions.onRetryEngine)
        }
    }
}

/** Whose turn it is, with the stone of that side; while the engine thinks, a line that fills up. */
@Composable
private fun TurnLine(game: GameUi) {
    val toMove = if (game.yourTurn) game.learner else game.learner.opponent
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StoneDot(toMove, size = 22.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                when {
                    !game.yourTurn -> stringResource(R.string.play_engine_thinking)
                    game.learner == Stone.BLACK -> stringResource(R.string.play_your_turn_black)
                    else -> stringResource(R.string.play_your_turn_white)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            if (game.progress != null) {
                val shown by animateFloatAsState(game.progress, label = "thinking")
                LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
