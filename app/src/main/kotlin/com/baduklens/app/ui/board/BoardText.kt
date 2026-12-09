package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight

/** Draws one line of [text] with its middle at [centre]. [height] is the text size in pixels. */
internal fun DrawScope.drawCentredText(
    measurer: TextMeasurer,
    text: String,
    centre: Offset,
    height: Float,
    color: Color,
    weight: FontWeight = FontWeight.Medium,
) {
    val style = TextStyle(color = color, fontSize = height.toSp(), fontWeight = weight)
    val layout = measurer.measure(text, style, maxLines = 1)
    drawText(layout, topLeft = Offset(centre.x - layout.size.width / 2f, centre.y - layout.size.height / 2f))
}
