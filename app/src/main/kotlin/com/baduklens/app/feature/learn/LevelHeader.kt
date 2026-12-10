package com.baduklens.app.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.ProgressLine
import com.baduklens.core.course.CourseLevel

/** The top of the list: the levels to choose from, a sentence about the chosen one, and how far the learner is in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LevelHeader(state: LearnUiState, onLevel: (CourseLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.learn_your_level),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.levels.forEach { choice ->
                FilterChip(
                    selected = choice.level == state.level,
                    onClick = { onLevel(choice.level) },
                    label = { Text(choice.name) },
                )
            }
        }
        if (state.about.isNotEmpty()) {
            Text(state.about, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ProgressLine(state.done, state.total, stringResource(R.string.learn_progress, state.done, state.total))
    }
}
