package com.baduklens.app.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/**
 * Draws a Go board with its stones. It is always square and fills the width (or height) it is given.
 *
 * The drawing is done in layers, one file each: [drawBoardSurface] and [drawBoardLabels],
 * [drawOwnership], [drawStones], [drawStoneMarks], [drawPointLetters], [drawSuggestions], [drawVariation],
 * [drawAttentionRings]. To change how something looks, open that layer's file; the colours are in
 * `ui/theme/BoardColors.kt`.
 *
 * @param decorations what to draw besides the stones (last move, suggestions, territory ...).
 * @param onPointTap called with the point the user tapped. `null` makes the board a picture only.
 * @param window shows only this part of the board, drawn larger (a corner in a lesson); `null` shows all of it.
 */
@Composable
fun GoBoardView(
    board: Board,
    modifier: Modifier = Modifier,
    decorations: BoardDecorations = BoardDecorations(),
    onPointTap: ((Point) -> Unit)? = null,
    window: BoardWindow? = null,
) {
    val measurer = rememberTextMeasurer(cacheSize = 96)
    val description = stringResource(
        R.string.board_description,
        board.size,
        board.points(Stone.BLACK).size,
        board.points(Stone.WHITE).size,
    )
    // The newest values, read at the moment of a tap without restarting the gesture detector.
    val currentOnTap by rememberUpdatedState(onPointTap)
    val currentSize by rememberUpdatedState(board.size)
    val currentCoordinates by rememberUpdatedState(decorations.showCoordinates)
    val currentWindow by rememberUpdatedState(window)

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            // A part of the board is drawn larger than the picture: what lies outside is cut off.
            .then(if (window != null) Modifier.clip(RoundedCornerShape(8.dp)) else Modifier)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures { touch ->
                    val viewport = BoardViewport(currentSize, minOf(size.width, size.height).toFloat(), currentCoordinates, currentWindow)
                    viewport.pointAt(touch.x, touch.y)?.let { point -> currentOnTap?.invoke(point) }
                }
            },
    ) {
        drawBoard(BoardViewport(board.size, size.minDimension, decorations.showCoordinates, window), board, decorations, measurer)
    }
}

/** All layers of a board, bottom to top. Shared by [GoBoardView] and [BoardDiagram] (through [BoardViewport]). */
internal fun DrawScope.drawBoard(geometry: BoardGeometry, board: Board, decorations: BoardDecorations, measurer: TextMeasurer) {
    drawBoardSurface(geometry)
    if (decorations.showCoordinates) drawBoardLabels(geometry, measurer)
    decorations.ownership?.let { drawOwnership(geometry, board, it) }
    drawStones(geometry, board, decorations.lastMove, decorations.captured)
    decorations.ownership?.let { drawDeadStoneMarks(geometry, board, it) }
    drawStoneMarks(geometry, board, decorations.marked)
    drawPointLetters(geometry, board, decorations.letters, measurer)
    drawSuggestions(geometry, board, decorations.suggestions, measurer)
    drawVariation(geometry, decorations.variation, measurer)
    drawAttentionRings(geometry, decorations.attention)
}
