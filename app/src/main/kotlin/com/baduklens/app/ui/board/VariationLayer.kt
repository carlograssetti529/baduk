package com.baduklens.app.ui.board

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Stone

/** How much is left to see of a numbered stone that was captured later in the line, and of its number. */
private const val FAINT_STONE = 0.3f
private const val FAINT_NUMBER = 0.55f

/**
 * A previewed line of play: numbered stones drawn over the position.
 * If a point is used twice in the line (after a capture), the later stone is the one shown.
 */
internal fun DrawScope.drawVariation(geometry: BoardGeometry, variation: List<VariationStone>, measurer: TextMeasurer) {
    variation
        .filter { it.point.x in 0 until geometry.boardSize && it.point.y in 0 until geometry.boardSize }
        .associateBy { it.point } // a later stone on the same point replaces the earlier one
        .values
        .forEach { step ->
            val centre = geometry.centre(step.point)
            drawStone(centre, geometry.stoneRadius, step.stone, alpha = if (step.faint) FAINT_STONE else 0.92f)
            val ink = if (step.stone == Stone.BLACK) BoardColors.WhiteStone else BoardColors.BlackStone
            val height = geometry.cell * if (step.number < 10) 0.52f else 0.42f
            drawCentredText(measurer, step.number.toString(), centre, height, ink.copy(alpha = if (step.faint) FAINT_NUMBER else 1f), FontWeight.Bold)
        }
}
