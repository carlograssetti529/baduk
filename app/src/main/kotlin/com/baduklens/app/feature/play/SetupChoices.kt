package com.baduklens.app.feature.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Opponent

/** The size of the board, with a word about how long a game on it takes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoardChoice(setup: SetupUi, onSize: (Int) -> Unit) {
    val chosen = setup.setup.size
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        setup.sizes.forEach { size ->
            FilterChip(selected = size == chosen, onClick = { onSize(size) }, label = { Text(stringResource(R.string.play_board_size, size)) })
        }
    }
    Hint(
        when {
            chosen < 13 -> R.string.play_board_small
            chosen < 19 -> R.string.play_board_medium
            else -> R.string.play_board_full
        },
    )
}

/** The stones the learner starts with: fewer and more with two buttons, and what the number means in words. */
@Composable
internal fun HandicapChoice(setup: SetupUi, onHandicap: (Int) -> Unit) {
    val stones = setup.setup.handicap
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton(onClick = { onHandicap(stones - 1) }, enabled = stones > 0) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.play_handicap_fewer))
        }
        Text(
            when (stones) {
                0 -> stringResource(R.string.play_handicap_none)
                1 -> stringResource(R.string.play_handicap_first)
                else -> pluralStringResource(R.plurals.play_handicap_stones, stones, stones)
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onHandicap(stones + 1) }, enabled = stones < setup.maxHandicap) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.play_handicap_more))
        }
    }
    Hint(R.string.play_handicap_text)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColourChoice(setup: SetupUi, onColour: (Stone) -> Unit) {
    if (!setup.canChooseColour) {
        Hint(R.string.play_colour_handicap)
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Stone.BLACK to R.string.black, Stone.WHITE to R.string.white).forEach { (stone, name) ->
            FilterChip(
                selected = setup.setup.learner == stone,
                onClick = { onColour(stone) },
                label = { Text(stringResource(name)) },
                leadingIcon = { StoneDot(stone) },
            )
        }
    }
}

/** The teacher or the engine at full strength, each with a sentence about how it plays. */
@Composable
internal fun OpponentChoice(chosen: Opponent, onOpponent: (Opponent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OpponentOption(R.string.play_opponent_teacher, R.string.play_opponent_teacher_text, chosen == Opponent.TEACHER) { onOpponent(Opponent.TEACHER) }
        OpponentOption(R.string.play_opponent_full, R.string.play_opponent_full_text, chosen == Opponent.FULL_STRENGTH) { onOpponent(Opponent.FULL_STRENGTH) }
    }
}

@Composable
private fun OpponentOption(name: Int, about: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The whole row is the button; the circle only shows which one is chosen.
            RadioButton(selected = selected, onClick = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(about), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Hint(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
