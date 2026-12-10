package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.EngineStatusCard

/**
 * The page on which the learner chooses a game: the board, the stones ahead, the colour and the
 * opponent. Everything has a sensible value already, so "Start the game" is enough.
 */
@Composable
internal fun SetupPage(setup: SetupUi, state: PlayUiState, actions: PlayActions, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = PAGE_WIDTH).fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(stringResource(R.string.play_intro), style = MaterialTheme.typography.bodyMedium)
                if (!state.engineReady) EngineStatusCard(state.engine, state.hasNetworks, actions.onRetryEngine)
                Section(R.string.play_board) { BoardChoice(setup, actions.onSize) }
                Section(R.string.play_handicap) { HandicapChoice(setup, actions.onHandicap) }
                Section(R.string.play_colour) { ColourChoice(setup, actions.onColour) }
                Section(R.string.play_opponent) { OpponentChoice(setup.setup.opponent, actions.onOpponent) }
            }
            // The game can start while the network is still loading: the engine moves as soon as it is ready.
            Button(
                onClick = actions.onStart,
                enabled = state.hasNetworks,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(stringResource(R.string.play_start))
            }
        }
    }
}

/** A text page is not stretched over the whole width of a tablet, or of a phone on its side. */
private val PAGE_WIDTH = 560.dp

/** One choice of the page, under its name. */
@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        content()
    }
}
