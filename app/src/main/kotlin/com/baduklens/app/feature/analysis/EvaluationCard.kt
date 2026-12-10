package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.app.ui.text.Formats
import com.baduklens.app.ui.text.sentence
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.model.Stone
import kotlin.math.abs

/** Who is ahead, by how much, whose turn it is, and how far the search has got. */
@Composable
internal fun EvaluationCard(state: AnalysisUiState, actions: AnalysisActions) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToPlayChip(state.position.toPlay, actions.onSwitchPlayer)
            state.result?.let { result ->
                WinrateBar(result.blackWinrate)
                Text(scoreText(result), style = MaterialTheme.typography.titleMedium)
            }
            SearchProgress(state.search, actions.onThinkDeeper)
        }
    }
}

/** Whose turn it is. A tap gives the move to the other player - a photo cannot tell. */
@Composable
private fun ToPlayChip(toPlay: Stone, onSwitch: () -> Unit) {
    AssistChip(
        onClick = onSwitch,
        label = { Text(stringResource(if (toPlay == Stone.BLACK) R.string.analysis_black_to_play else R.string.analysis_white_to_play)) },
        leadingIcon = { StoneDot(toPlay) },
    )
}

@Composable
private fun scoreText(result: AnalysisResult): String {
    val lead = result.blackScoreLead
    return when {
        abs(lead) < 0.05 -> stringResource(R.string.analysis_score_even)
        lead > 0 -> stringResource(R.string.analysis_score_black, Formats.points(lead))
        else -> stringResource(R.string.analysis_score_white, Formats.points(lead))
    }
}

@Composable
private fun SearchProgress(search: SearchState, onThinkDeeper: () -> Unit) {
    when (search) {
        is SearchState.Running -> {
            val done = search.result?.visits ?: 0
            Text(
                stringResource(R.string.analysis_progress, done, search.maxVisits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { (done.toFloat() / search.maxVisits).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is SearchState.Finished -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.analysis_done, search.result.visits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onThinkDeeper) { Text(stringResource(R.string.analysis_think_deeper)) }
        }
        is SearchState.Failed -> Text(
            failedText(search),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        SearchState.Idle -> Unit
    }
}

/** "The analysis stopped.", then what went wrong, then the engine's own (English) words if it gave any. */
@Composable
private fun failedText(failed: SearchState.Failed): String = listOfNotNull(
    stringResource(R.string.analysis_search_failed),
    failed.failure?.let { stringResource(it.sentence()) },
    failed.detail.takeIf { it.isNotBlank() },
).joinToString(" ")
