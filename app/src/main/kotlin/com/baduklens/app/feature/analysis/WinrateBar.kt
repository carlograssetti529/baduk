package com.baduklens.app.feature.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.app.ui.text.Formats
import com.baduklens.app.ui.theme.BoardColors
import com.baduklens.core.model.Stone

/** Each side's chance of winning as a two-coloured bar: Black's share on the left, White's on the right. */
@Composable
internal fun WinrateBar(blackWinrate: Double) {
    val black = blackWinrate.coerceIn(0.0, 1.0)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        StoneDot(Stone.BLACK)
        Text(Formats.percent(black), style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp)),
        ) {
            // A weight must be above zero, so neither side ever disappears completely.
            Box(Modifier.weight(black.toFloat().coerceIn(0.01f, 0.99f)).fillMaxHeight().background(BoardColors.BlackStone))
            Box(Modifier.weight((1 - black).toFloat().coerceIn(0.01f, 0.99f)).fillMaxHeight().background(BoardColors.WhiteStone))
        }
        Text(Formats.percent(1 - black), style = MaterialTheme.typography.labelLarge)
        StoneDot(Stone.WHITE)
    }
}
