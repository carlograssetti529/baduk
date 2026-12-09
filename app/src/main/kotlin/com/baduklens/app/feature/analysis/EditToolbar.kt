package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.core.model.Board

/** The tools for setting up a position by hand: which stone a tap places, the board size, and "clear". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditToolbar(state: AnalysisUiState, actions: AnalysisActions) {
    // The size the user asked for; it empties the board, so it waits here until they confirm.
    var sizeToConfirm by rememberSaveable { mutableStateOf<Int?>(null) }
    fun clear(size: Int) = if (state.position.board.isEmpty) actions.onClearBoard(size) else sizeToConfirm = size

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.edit_hint), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolChip(EditTool.BLACK, R.string.edit_black, state, actions)
                ToolChip(EditTool.WHITE, R.string.edit_white, state, actions)
                ToolChip(EditTool.ERASE, R.string.edit_erase, state, actions)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Board.COMMON_SIZES.forEach { size ->
                    FilterChip(
                        selected = state.position.size == size,
                        onClick = { if (state.position.size != size) clear(size) },
                        label = { Text(stringResource(R.string.edit_size, size)) },
                    )
                }
                TextButton(onClick = { clear(state.position.size) }, enabled = !state.position.board.isEmpty) {
                    Text(stringResource(R.string.edit_clear))
                }
                TextButton(onClick = { actions.onEditTool(null) }) { Text(stringResource(R.string.edit_done)) }
            }
        }
    }

    sizeToConfirm?.let { size ->
        AlertDialog(
            onDismissRequest = { sizeToConfirm = null },
            title = { Text(stringResource(R.string.edit_clear_title)) },
            text = { Text(stringResource(R.string.edit_clear_text)) },
            confirmButton = {
                TextButton(onClick = { actions.onClearBoard(size); sizeToConfirm = null }) { Text(stringResource(R.string.edit_clear)) }
            },
            dismissButton = { TextButton(onClick = { sizeToConfirm = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ToolChip(tool: EditTool, label: Int, state: AnalysisUiState, actions: AnalysisActions) {
    FilterChip(selected = state.editTool == tool, onClick = { actions.onEditTool(tool) }, label = { Text(stringResource(label)) })
}
