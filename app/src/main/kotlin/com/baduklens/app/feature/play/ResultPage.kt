package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.board.GoBoardView
import com.baduklens.app.ui.text.Formats

/**
 * After a game: who won, the final board with each side's areas, and the review of the learner's
 * moves ([ReviewSection]). Upright the board is on top; on its side ([wide]) it is on the left.
 */
@Composable
internal fun ResultPage(result: ResultUi, state: PlayUiState, actions: PlayActions, wide: Boolean, modifier: Modifier = Modifier) {
    if (wide) {
        Row(modifier.fillMaxSize()) {
            GoBoardView(result.board, Modifier.fillMaxHeight().padding(8.dp), result.decorations)
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 12.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Headline(result)
                Rest(result, state, actions)
            }
        }
    } else {
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Headline(result, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            GoBoardView(result.board, Modifier.fillMaxWidth().padding(8.dp), result.decorations)
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Rest(result, state, actions)
            }
        }
    }
}

/** What comes after the board: how it was counted, the review, and the way to the next game. */
@Composable
private fun Rest(result: ResultUi, state: PlayUiState, actions: PlayActions) {
    if (result.counted) {
        Text(
            stringResource(R.string.play_counted_text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    ReviewSection(result, state, actions)
    OutlinedButton(onClick = actions.onNewGame) { Text(stringResource(R.string.play_new_game)) }
}

/** "You won by 3.5 points", with a sign that says the same. */
@Composable
private fun Headline(result: ResultUi, modifier: Modifier = Modifier) {
    val points = Formats.points(result.margin ?: 0.0)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when (result.outcome) {
            Outcome.COUNTING -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            Outcome.WON -> Icon(Icons.Filled.EmojiEvents, contentDescription = null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Outcome.DRAW -> Icon(Icons.Filled.Handshake, contentDescription = null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Outcome.LOST -> Icon(Icons.Filled.Flag, contentDescription = null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            when (result.outcome) {
                Outcome.COUNTING -> stringResource(R.string.play_counting)
                Outcome.DRAW -> stringResource(R.string.play_draw)
                Outcome.WON -> if (result.resigned) stringResource(R.string.play_won_resign) else stringResource(R.string.play_won_by, points)
                Outcome.LOST -> if (result.resigned) stringResource(R.string.play_lost_resign) else stringResource(R.string.play_lost_by, points)
            },
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}
