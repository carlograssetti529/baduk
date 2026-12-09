package com.baduklens.app.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.baduklens.core.model.Board

/**
 * A picture of a part of the board (see [BoardWindow]), for explanations. It cannot be tapped.
 *
 * It uses the same layers as [GoBoardView]: the whole board is drawn, only larger, and moved so that
 * the window fills the picture. Everything outside the picture is cut off.
 *
 * @param description what the picture shows, for screen readers.
 */
@Composable
fun BoardDiagram(
    board: Board,
    window: BoardWindow,
    description: String,
    modifier: Modifier = Modifier,
    decorations: BoardDecorations = BoardDecorations(showCoordinates = false),
) {
    val measurer = rememberTextMeasurer(cacheSize = 64)
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = description },
    ) {
        val geometry = BoardGeometry.zoomedTo(board.size, window.lines, size.minDimension)
        translate(left = -window.left * geometry.cell, top = -window.top * geometry.cell) {
            drawBoard(geometry, board, decorations.copy(showCoordinates = false), measurer)
        }
    }
}
