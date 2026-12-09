package com.baduklens.app.feature.analysis.explain

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.BoardDiagram
import com.baduklens.core.model.Board
import com.baduklens.core.model.Stone

/** A picture wider than this does not get easier to read, only longer to scroll past. */
private val MAX_PICTURE_WIDTH = 340.dp

/**
 * Why a suggested move is good, the way a Go book explains it: picture 1 shows the move and the
 * expected answers, picture 2 shows what happens if the opponent gets there first, and the reasons
 * are said in words beside them.
 */
@Composable
internal fun ExplanationCard(board: Board, explanation: MoveExplanation) {
    val mover = explanation.mover
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(explanationTitle(explanation), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(outlookText(explanation), style = MaterialTheme.typography.bodyMedium)

        explanation.ifPlayed?.let { picture ->
            val move = moveName(explanation.candidate.move, explanation.candidate.coordinate)
            PictureWithCaption(board, picture, stringResource(R.string.explain_picture_played, playerName(mover), move))
        }
        ReasonList(explanation.moveReasons, mover)

        explanation.ifNot?.let { picture ->
            PictureWithCaption(board, picture, stringResource(R.string.explain_picture_otherwise, playerName(mover.opponent)))
        }
        if (explanation.isComparing) Comparing(mover.opponent)
        ReasonList(explanation.comparisonReasons, mover)
        if (explanation.hasMarks) Note(stringResource(R.string.explain_legend))

        if (explanation.rivalReasons.isNotEmpty()) {
            Text(stringResource(R.string.explain_heading_rivals), style = MaterialTheme.typography.labelLarge)
            ReasonList(explanation.rivalReasons, mover)
        }
    }
}

@Composable
private fun PictureWithCaption(board: Board, picture: Picture, caption: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(caption, style = MaterialTheme.typography.labelLarge)
        BoardDiagram(
            board = board,
            window = picture.window,
            description = caption,
            modifier = Modifier.widthIn(max = MAX_PICTURE_WIDTH).fillMaxWidth(),
            decorations = BoardDecorations(
                variation = picture.stones,
                captured = picture.captured,
                ownership = picture.forecast,
                marked = picture.marked,
                showCoordinates = false,
            ),
        )
        if (picture.stones.size > 1) Note(stringResource(R.string.explain_picture_numbers))
        if (picture.captured.isNotEmpty()) Note(stringResource(R.string.explain_picture_captured))
    }
}

@Composable
private fun ReasonList(reasons: List<Reason>, mover: Stone) {
    reasons.forEach { reason ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("•", style = MaterialTheme.typography.bodyMedium)
            Text(reasonText(reason, mover), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Shown while the engine works out picture 2. */
@Composable
private fun Comparing(opponent: Stone) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        Note(stringResource(R.string.explain_comparing, playerName(opponent)))
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
