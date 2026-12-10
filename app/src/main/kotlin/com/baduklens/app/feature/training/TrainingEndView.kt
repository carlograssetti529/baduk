package com.baduklens.app.feature.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.DayGoal

/** After the last exercise: how the session went, the learner's day, and what still waits. */
@Composable
internal fun TrainingEndView(end: TrainingEnd, actions: TrainingActions) {
    Page(Icons.Filled.CheckCircle, stringResource(R.string.training_done_title)) {
        Words(stringResource(R.string.training_first_try, end.right, end.of))
        DayGoal(end.today, end.goal, end.streak, Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(vertical = 8.dp))
        Words(
            if (end.waiting > 0) pluralStringResource(R.plurals.training_waiting, end.waiting, end.waiting)
            else stringResource(R.string.training_all_done),
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = actions.onBack, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.training_done)) }
        OutlinedButton(onClick = actions.onAgain, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.training_again)) }
    }
}

/** For a learner who has not finished a lesson yet: why there is nothing here, and the way to the lessons. */
@Composable
internal fun TrainingEmptyView(onLessons: () -> Unit) {
    Page(Icons.Filled.School, stringResource(R.string.training_empty_title)) {
        Words(stringResource(R.string.training_empty_text))
        Spacer(Modifier.height(8.dp))
        Button(onClick = onLessons, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.training_to_lessons)) }
    }
}

private val BUTTON_WIDTH = 220.dp

/** A page with a large sign and a headline in the middle of the screen. */
@Composable
private fun Page(sign: ImageVector, title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(sign, contentDescription = null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        content()
    }
}

@Composable
private fun Words(text: String) {
    Text(
        text,
        modifier = Modifier.widthIn(max = 480.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
