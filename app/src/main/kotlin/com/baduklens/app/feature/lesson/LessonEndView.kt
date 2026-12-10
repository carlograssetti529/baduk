package com.baduklens.app.feature.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** After the last step: "lesson complete", and the way to the next lesson. */
@Composable
internal fun LessonEndView(end: LessonEnd, actions: LessonActions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.lesson_complete), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Words(stringResource(R.string.lesson_complete_text, end.lessonTitle))
        end.newLevel?.let { Words(stringResource(R.string.lesson_level_complete, it)) }
        Spacer(Modifier.height(8.dp))

        if (end.nextId != null) {
            Text(
                stringResource(R.string.lesson_next_lesson),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(end.nextTitle, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Button(onClick = { actions.onOpenLesson(end.nextId) }, Modifier.widthIn(min = BUTTON_WIDTH)) {
                Text(stringResource(R.string.lesson_start_next))
            }
        } else {
            Words(stringResource(R.string.lesson_course_complete))
        }
        OutlinedButton(onClick = actions.onAllLessons, Modifier.widthIn(min = BUTTON_WIDTH)) {
            Text(stringResource(R.string.lesson_all_lessons))
        }
    }
}

private val BUTTON_WIDTH = 220.dp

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
