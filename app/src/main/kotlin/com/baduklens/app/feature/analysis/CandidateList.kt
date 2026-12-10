package com.baduklens.app.feature.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.explain.ExplanationCard
import com.baduklens.app.ui.text.Formats
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates

/**
 * The engine's best moves, best first. A tap on a move opens its explanation: why it is good, with
 * pictures (see `explain/ExplanationCard.kt`), and how the game is expected to go on.
 */
@Composable
internal fun CandidateList(state: AnalysisUiState, actions: AnalysisActions) {
    if (state.candidates.isEmpty()) return
    val boardSize = state.position.size
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(if (state.position.toPlay == Stone.BLACK) R.string.analysis_best_moves_black else R.string.analysis_best_moves_white),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.candidates.forEachIndexed { index, candidate ->
            CandidateRow(
                candidate = candidate,
                selected = state.previewed == index,
                onClick = { actions.onCandidateTap(index) },
            ) {
                // Shown only inside the selected row.
                state.explanation?.let { ExplanationCard(state.position.board, it) }
                val line = candidate.variation.joinToString(" ") { GtpCoordinates.format(it, boardSize) }
                Text(stringResource(R.string.analysis_variation, line), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { actions.onPlayCandidate(index) }) { Text(stringResource(R.string.analysis_play_move)) }
            }
        }
    }
}

/** One move with its numbers. [details] is what the selected row shows below them. */
@Composable
private fun CandidateRow(
    candidate: CandidateMove,
    selected: Boolean,
    onClick: () -> Unit,
    details: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LetterBadge(candidate)
                Text(moveName(candidate), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(52.dp))
                Text(Formats.percent(candidate.winrate), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(Formats.signedPoints(candidate.scoreLead), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.analysis_visits, candidate.visits),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(92.dp),
                )
            }
            if (selected) details()
        }
    }
}

/** The move's letter on a disc of the same colour as its mark on the board. */
@Composable
private fun LetterBadge(candidate: CandidateMove) {
    Box(Modifier.size(28.dp).background(BoardColors.suggestion(candidate.quality), CircleShape), Alignment.Center) {
        Text(candidate.label, color = BoardColors.SuggestionText, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun moveName(candidate: CandidateMove): String =
    if (candidate.move == null) stringResource(R.string.analysis_pass) else candidate.coordinate
