package com.baduklens.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * The learner's day: the exercises solved today against the daily goal, as a bar, and under it
 * the days in a row on which the goal was reached. The home screen and the end of a training show it.
 */
@Composable
fun DayGoal(solved: Int, goal: Int, streak: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val label = if (solved >= goal) stringResource(R.string.today_goal_reached, solved) else stringResource(R.string.today_progress, solved, goal)
        ProgressLine(minOf(solved, goal), goal, label)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val colors = MaterialTheme.colorScheme
            Icon(
                Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (streak > 0) colors.tertiary else colors.onSurfaceVariant,
            )
            Text(
                when {
                    streak <= 0 -> stringResource(R.string.today_no_streak)
                    solved >= goal -> pluralStringResource(R.plurals.today_streak, streak, streak)
                    // The days up to yesterday: they only go on counting if today's goal is reached too.
                    else -> pluralStringResource(R.plurals.today_streak_open, streak, streak)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (streak > 0) colors.onSurface else colors.onSurfaceVariant,
            )
        }
    }
}
