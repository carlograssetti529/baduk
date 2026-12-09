package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Board

/** Cells smaller than this have room for the letter only. */
private val MIN_CELL_FOR_DETAIL = 30.dp

/** The engine's candidate moves: a coloured disc with a letter on each (see [SuggestionMark]). */
internal fun DrawScope.drawSuggestions(
    geometry: BoardGeometry,
    board: Board,
    suggestions: List<SuggestionMark>,
    measurer: TextMeasurer,
) {
    val roomForDetail = geometry.cell >= MIN_CELL_FOR_DETAIL.toPx()
    // The best move is drawn last, so nothing covers it.
    suggestions.asReversed().forEach { mark ->
        if (!board.isOnBoard(mark.point) || board[mark.point] != null) return@forEach
        val centre = geometry.centre(mark.point)
        val radius = geometry.stoneRadius * 0.94f

        drawCircle(BoardColors.suggestion(mark.quality), radius, centre)
        drawCircle(
            color = BoardColors.SuggestionText,
            radius = radius,
            center = centre,
            alpha = if (mark.isBest) 0.9f else 0.35f,
            style = Stroke(width = geometry.cell * if (mark.isBest) 0.08f else 0.04f),
        )

        val detail = mark.detail?.takeIf { roomForDetail }
        if (detail == null) {
            drawCentredText(measurer, mark.label, centre, geometry.cell * 0.56f, BoardColors.SuggestionText, FontWeight.Bold)
        } else {
            val shift = Offset(0f, geometry.cell * 0.17f)
            drawCentredText(measurer, mark.label, centre - shift, geometry.cell * 0.38f, BoardColors.SuggestionText, FontWeight.Bold)
            drawCentredText(measurer, detail, centre + shift, geometry.cell * 0.26f, BoardColors.SuggestionText)
        }
    }
}
