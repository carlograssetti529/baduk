package com.baduklens.app.ui.board

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Point

/**
 * A ring around every point the user should have a look at - for example the points a photo did not
 * show clearly. The ring is wider than a stone, so it shows around stones and on empty points alike.
 */
internal fun DrawScope.drawAttentionRings(geometry: BoardGeometry, points: Set<Point>) {
    val radius = geometry.cell * 0.56f
    points.forEach { point ->
        val centre = geometry.centre(point)
        drawCircle(BoardColors.AttentionEdge, radius, centre, style = Stroke(width = geometry.cell * 0.2f))
        drawCircle(BoardColors.Attention, radius, centre, style = Stroke(width = geometry.cell * 0.12f))
    }
}
