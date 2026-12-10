package com.baduklens.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.ProgressLine

/**
 * The course on the home screen. A new learner is asked where to start ([LevelChoices]);
 * after that the card shows their progress and the lesson to take next.
 */
@Composable
internal fun CourseCard(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    // Without the course's files there is nothing to offer here; the analysis below still works.
    if (state.status == HomeStatus.NO_COURSE) return
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardTitle()
            when {
                state.status == HomeStatus.CHOOSE_LEVEL -> {
                    LevelChoices(state.levels, actions.onLevel)
                    if (state.hasLevelTest) {
                        TextButton(onClick = actions.onLevelTest) { Text(stringResource(R.string.home_level_test_offer)) }
                    }
                }
                state.place != null -> Place(state.place, state.hasLevelTest, actions)
                else -> Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
}

@Composable
private fun CardTitle() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.home_learn_title), style = MaterialTheme.typography.titleLarge)
    }
}

/** The learner's level with their progress in it, and the next lesson with the button that opens it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Place(place: LearnerPlace, hasLevelTest: Boolean, actions: HomeActions) {
    Text(place.levelName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    ProgressLine(place.done, place.total, stringResource(R.string.learn_progress, place.done, place.total))

    val next = place.next
    if (next == null) {
        Text(stringResource(R.string.home_course_done), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = actions.onLearn) { Text(stringResource(R.string.home_all_lessons)) }
        return
    }
    Column {
        Text(
            stringResource(R.string.home_next_lesson),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(next.title, style = MaterialTheme.typography.titleMedium)
        if (next.about.isNotEmpty()) Text(next.about, style = MaterialTheme.typography.bodyMedium)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { actions.onOpenLesson(next.id) }) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (place.done > 0) R.string.home_continue else R.string.home_start))
        }
        TextButton(onClick = actions.onLearn) { Text(stringResource(R.string.home_all_lessons)) }
        if (hasLevelTest) TextButton(onClick = actions.onLevelTest) { Text(stringResource(R.string.home_level_test)) }
    }
}
