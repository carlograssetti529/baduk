package com.baduklens.app.feature.lesson

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * The bar at the top of a lesson: the way out, the lesson's title, "step 3 of 7", and a line that
 * fills up as the learner goes on. [slim] saves height when the phone lies on its side.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonTopBar(state: LessonUiState, onBack: () -> Unit, slim: Boolean) {
    Column {
        TopAppBar(
            title = {
                Column {
                    Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (state.stepCount > 0 && state.end == null) {
                        Text(
                            stringResource(R.string.lesson_step, state.stepNumber, state.stepCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            expandedHeight = if (slim) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
        )
        if (state.stepCount > 0) {
            val reached = if (state.end != null) 1f else state.stepNumber.toFloat() / state.stepCount
            val shown by animateFloatAsState(reached, label = "lesson progress")
            LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
        }
    }
}
