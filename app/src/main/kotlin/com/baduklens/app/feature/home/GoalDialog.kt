package com.baduklens.app.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** "How many exercises a day?" - the learner picks one of [goals]; [current] is marked. */
@Composable
internal fun GoalDialog(current: Int, goals: List<Int>, onChoose: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.today_goal_title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                Text(stringResource(R.string.today_goal_text), style = MaterialTheme.typography.bodyMedium)
                goals.forEachIndexed { place, goal ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = goal == current, role = Role.RadioButton, onClick = { onChoose(goal) })
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = goal == current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            GOAL_NAMES.getOrNull(place)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
                            Text(
                                stringResource(R.string.today_goal_choice, goal),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The names of the goals, smallest first (the goals themselves: `TrainingStats.GOALS` in :core). */
private val GOAL_NAMES = listOf(R.string.today_goal_easy, R.string.today_goal_regular, R.string.today_goal_serious, R.string.today_goal_intense)
