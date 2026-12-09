package com.baduklens.app.feature.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.GoBoardView

/** In an upright window the photo gets at most this share of the height, so that the board under it stays near. */
private const val PHOTO_SHARE = 0.6f

/**
 * The last step: the photo with the grid that was found, and the board as it was read.
 * The user drags the corners, taps stones to correct them, and accepts.
 * Upright: everything in one scrolling column. On its side: photo left, board and controls right.
 *
 * The photo always sits in a box of a known size and takes the biggest size of its own shape that
 * fits (see [PhotoWithGrid]). It must never be stretched: the grid drawn over it would no longer fit.
 */
@Composable
internal fun ReviewView(review: BoardReview, actions: ScanActions) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    PhotoWithGrid(review, actions.onCornerMoved)
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    ReviewControls(review, actions)
                    ReadBoard(review, actions)
                }
            }
        } else {
            val photoHeight = maxHeight * PHOTO_SHARE
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp), Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().heightIn(max = photoHeight), contentAlignment = Alignment.Center) {
                    PhotoWithGrid(review, actions.onCornerMoved)
                }
                ReviewControls(review, actions)
                ReadBoard(review, actions)
            }
        }
    }
}

/** The position as it will go to the analysis. A tap on a point changes it: empty, black, white. */
@Composable
private fun ReadBoard(review: BoardReview, actions: ScanActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.scan_tap_to_fix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GoBoardView(
            board = review.board,
            modifier = Modifier.fillMaxWidth(),
            decorations = BoardDecorations(showCoordinates = false, attention = review.unsure),
            onPointTap = actions.onStoneTap,
        )
    }
}
