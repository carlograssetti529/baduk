package com.baduklens.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.baduklens.app.ui.board.drawStone
import com.baduklens.core.model.Stone

/** A small Go stone, for labels like "Black to play". Drawn exactly like the stones on the board. */
@Composable
fun StoneDot(stone: Stone, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) {
        drawStone(center, this.size.minDimension * 0.46f, stone)
    }
}
