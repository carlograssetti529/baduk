package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** Upright phones: take back, pass and give up in a bar at the bottom. */
@Composable
internal fun GameBottomBar(game: GameUi, actions: PlayActions) {
    BottomAppBar {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { GameButtons(game, actions) }
    }
}

/** Phones on their side: the same buttons as a row beside the board. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameButtonsRow(game: GameUi, actions: PlayActions) {
    FlowRow(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { GameButtons(game, actions) }
}

/** The buttons carry their names: a learner should not have to guess what a sign means. */
@Composable
private fun GameButtons(game: GameUi, actions: PlayActions) {
    var givingUp by rememberSaveable { mutableStateOf(false) }
    GameButton(Icons.AutoMirrored.Filled.Undo, R.string.analysis_undo, actions.onUndo, enabled = game.canUndo)
    GameButton(Icons.Filled.SkipNext, R.string.analysis_pass, actions.onPass, enabled = game.yourTurn)
    GameButton(Icons.Filled.Flag, R.string.play_resign, onClick = { givingUp = true })
    if (givingUp) {
        ResignDialog(
            onResign = {
                givingUp = false
                actions.onResign()
            },
            onDismiss = { givingUp = false },
        )
    }
}

@Composable
private fun GameButton(icon: ImageVector, name: Int, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(name))
    }
}

/** Giving up ends the game for good, so the learner is asked once more. */
@Composable
private fun ResignDialog(onResign: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.play_resign_title)) },
        text = { Text(stringResource(R.string.play_resign_text)) },
        confirmButton = { TextButton(onClick = onResign) { Text(stringResource(R.string.play_resign)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.play_resign_no)) } },
    )
}
