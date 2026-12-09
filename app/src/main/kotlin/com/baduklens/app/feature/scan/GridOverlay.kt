package com.baduklens.app.feature.scan

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.app.ui.theme.JadeLight
import com.baduklens.core.model.Stone
import com.baduklens.vision.ImagePoint

private val Shadow = Color.Black.copy(alpha = 0.55f)

/**
 * Draws over the photo what the app believes it sees: the grid's lines, a dot on every stone, a ring
 * around every point that was hard to read, and the four corner handles. [viewPerPhoto] is how many screen pixels one photo pixel takes.
 */
internal fun DrawScope.drawGridOverlay(review: BoardReview, viewPerPhoto: Float) {
    val size = review.board.size
    val grid = GridProjection(review.corners)
    fun onScreen(point: ImagePoint) = Offset(point.x * viewPerPhoto, point.y * viewPerPhoto)
    fun gridPoint(column: Int, row: Int) = onScreen(grid.gridPoint(column, row, size))

    // The lines: a dark line under a bright one, so they show on any photo.
    for (index in 0 until size) {
        val outer = index == 0 || index == size - 1
        val width = (if (outer) 2.2f else 1f).dp.toPx()
        listOf(gridPoint(index, 0) to gridPoint(index, size - 1), gridPoint(0, index) to gridPoint(size - 1, index)).forEach { (from, to) ->
            drawLine(Shadow, from, to, width * 2.2f)
            drawLine(JadeLight, from, to, width, alpha = if (outer) 1f else 0.8f)
        }
    }

    // The stones: a small disc in the stone's colour with a ring in the other colour.
    val spacing = (gridPoint(1, 0) - gridPoint(0, 0)).getDistance()
    val radius = (spacing * 0.3f).coerceAtLeast(2.dp.toPx())
    for (stone in Stone.entries) {
        val fill = if (stone == Stone.BLACK) BoardColors.BlackStone else BoardColors.WhiteStone
        val ring = if (stone == Stone.BLACK) BoardColors.WhiteStone else BoardColors.BlackStone
        review.board.points(stone).forEach { point ->
            val centre = gridPoint(point.x, point.y)
            drawCircle(fill, radius, centre)
            drawCircle(ring, radius, centre, style = Stroke(width = radius * 0.3f))
        }
    }

    // A ring around every point that was hard to read, so that the user can find it in the photo.
    review.unsure.forEach { point ->
        val centre = gridPoint(point.x, point.y)
        drawCircle(BoardColors.AttentionEdge, spacing * 0.56f, centre, style = Stroke(width = spacing * 0.2f))
        drawCircle(BoardColors.Attention, spacing * 0.56f, centre, style = Stroke(width = spacing * 0.12f))
    }

    // The corner handles.
    review.corners.toList().forEach { corner ->
        val centre = onScreen(corner)
        drawCircle(JadeLight, 16.dp.toPx(), centre, alpha = 0.3f)
        drawCircle(Shadow, 16.dp.toPx(), centre, style = Stroke(width = 4.dp.toPx()))
        drawCircle(Color.White, 16.dp.toPx(), centre, style = Stroke(width = 2.dp.toPx()))
        drawCircle(Color.White, 2.5f.dp.toPx(), centre)
    }
}
