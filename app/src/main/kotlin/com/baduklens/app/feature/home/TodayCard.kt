package com.baduklens.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.DayGoal

/**
 * The learner's day on the home screen: today's exercises against the daily goal, the days in a
 * row, and the button that starts the daily training.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayCard(today: TodayUi, actions: HomeActions, modifier: Modifier = Modifier) {
    var choosingGoal by rememberSaveable { mutableStateOf(false) }
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Today, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.today_title), style = MaterialTheme.typography.titleLarge)
            }
            DayGoal(today.solved, today.goal, today.streak)
            Text(
                when {
                    !today.canTrain -> stringResource(R.string.today_locked)
                    today.waiting > 0 -> pluralStringResource(R.plurals.today_waiting, today.waiting, today.waiting)
                    else -> stringResource(R.string.today_nothing_due)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The button stands out while exercises wait; training ahead is an offer, not a task.
                if (today.canTrain && today.waiting > 0) {
                    Button(onClick = actions.onTrain) { TrainLabel() }
                } else if (today.canTrain) {
                    OutlinedButton(onClick = actions.onTrain) { TrainLabel() }
                }
                TextButton(onClick = { choosingGoal = true }) { Text(stringResource(R.string.today_goal, today.goal)) }
            }
        }
    }
    if (choosingGoal) {
        GoalDialog(
            current = today.goal,
            goals = today.goals,
            onChoose = { goal ->
                choosingGoal = false
                actions.onGoal(goal)
            },
            onDismiss = { choosingGoal = false },
        )
    }
}

@Composable
private fun TrainLabel() {
    Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(R.string.today_train))
}
