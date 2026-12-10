package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.EngineStatusCard
import com.baduklens.app.ui.board.BoardDiagram
import com.baduklens.app.ui.text.Formats

/**
 * The review of a finished game: the learner's biggest mistakes, each as a small picture, and
 * the way to the daily training that asks them again. While the engine is still looking through
 * the moves, it says so.
 */
@Composable
internal fun ReviewSection(result: ResultUi, state: PlayUiState, actions: PlayActions) {
    val review = result.review
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.play_review_title), style = MaterialTheme.typography.titleLarge)
        when {
            result.failure != null -> SearchFailureCard(R.string.play_review_failed, result.failure, actions.onRetry)
            !review.done && !state.engineReady -> EngineStatusCard(state.engine, state.hasNetworks, actions.onRetryEngine)
            !review.done -> Busy(R.string.play_review_running)
            review.mistakes.isEmpty() -> Text(stringResource(R.string.play_review_none), style = MaterialTheme.typography.bodyMedium)
            else -> {
                review.mistakes.forEach { mistake -> MistakeCard(mistake, onStudy = { actions.onStudy(mistake.moveNumber) }) }
                Text(stringResource(R.string.play_review_training), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = actions.onTrain) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.play_train))
                }
            }
        }
    }
}

@Composable
private fun Busy(text: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp)
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

/** One mistake: the position with the learner's move crossed and the engine's move ringed, and what it cost. */
@Composable
private fun MistakeCard(mistake: MistakeUi, onStudy: () -> Unit) {
    val title = stringResource(R.string.play_mistake_title, mistake.moveNumber, Formats.points(mistake.lost))
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BoardDiagram(mistake.board, mistake.window, description = title, modifier = Modifier.weight(PICTURE_SHARE), decorations = mistake.decorations)
            Column(Modifier.weight(1f - PICTURE_SHARE), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(if (mistake.passed) R.string.play_mistake_legend_pass else R.string.play_mistake_legend),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onStudy) { Text(stringResource(R.string.play_mistake_study)) }
            }
        }
    }
}

/** The picture takes this share of the card's width; the words get the rest. */
private const val PICTURE_SHARE = 0.45f
