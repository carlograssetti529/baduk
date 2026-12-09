package com.baduklens.app.feature.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.core.model.Board
import com.baduklens.core.model.Stone

/** The message about how the reading went, the choices (board size, who plays next) and the buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReviewControls(review: BoardReview, actions: ScanActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutcomeMessage(review)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
            Board.COMMON_SIZES.forEach { size ->
                FilterChip(
                    selected = review.board.size == size,
                    enabled = !review.busy,
                    onClick = { if (review.board.size != size) actions.onReadAgain(size) },
                    label = { Text(stringResource(R.string.edit_size, size)) },
                )
            }
            Stone.entries.forEach { stone ->
                FilterChip(
                    selected = review.toPlay == stone,
                    onClick = { actions.onToPlay(stone) },
                    leadingIcon = { StoneDot(stone, size = 16.dp) },
                    label = { Text(stringResource(if (stone == Stone.BLACK) R.string.analysis_black_to_play else R.string.analysis_white_to_play)) },
                )
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
            Button(onClick = actions.onAccept, enabled = !review.busy) { Text(stringResource(R.string.scan_use_position)) }
            // Reading again only makes sense after the corners were moved, or when nothing was found.
            if (review.cornersMoved || review.outcome == ReadOutcome.NOT_FOUND) {
                OutlinedButton(onClick = { actions.onReadAgain(review.board.size) }, enabled = !review.busy) {
                    Text(stringResource(R.string.scan_read_again))
                }
            }
            OutlinedButton(onClick = actions.onRetake) { Text(stringResource(R.string.scan_retake)) }
            if (review.busy) CircularProgressIndicator(Modifier.size(24.dp).align(Alignment.CenterVertically), strokeWidth = 3.dp)
        }
    }
}

@Composable
private fun OutcomeMessage(review: BoardReview) {
    val black = review.board.points(Stone.BLACK).size
    val white = review.board.points(Stone.WHITE).size
    val (text, isWarning) = when (review.outcome) {
        ReadOutcome.FOUND -> stringResource(R.string.scan_found, review.board.size, black, white) to false
        ReadOutcome.NEEDS_CHECK -> needsCheckText(review, black, white) to true
        ReadOutcome.NOT_FOUND -> stringResource(R.string.scan_not_found) to true
    }
    val colors = if (isWarning) {
        CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
    } else {
        CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }
    Card(Modifier.fillMaxWidth(), colors = colors) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** What was read, what is doubtful about it, and what to do. */
@Composable
private fun needsCheckText(review: BoardReview, black: Int, white: Int): String {
    val doubt = if (review.unsure.isEmpty()) {
        stringResource(R.string.scan_hard_to_read)
    } else {
        pluralStringResource(R.plurals.scan_unsure_points, review.unsure.size, review.unsure.size)
    }
    return listOf(
        stringResource(R.string.scan_read_summary, review.board.size, black, white),
        doubt,
        stringResource(R.string.scan_compare_hint),
    ).joinToString(" ")
}
