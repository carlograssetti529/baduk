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
@Composable
internal fun LessonTopBar(state: LessonUiState, onBack: () -> Unit, slim: Boolean) {
    val inSteps = state.stepCount > 0 && state.end == null
    ProgressTopBar(
        title = state.title,
        counter = if (inSteps) stringResource(R.string.lesson_step, state.stepNumber, state.stepCount) else null,
        reached = when {
            state.stepCount == 0 -> null
            state.end != null -> 1f
            else -> state.stepNumber.toFloat() / state.stepCount
        },
        onBack = onBack,
        slim = slim,
    )
}

/**
 * A top bar with a way out, a [title], a small [counter] under it ("step 3 of 7") and a line that
 * is filled up to [reached] (0 to 1). The counter and the line are left out when they are `null`.
 * Lessons and exams share it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressTopBar(title: String, counter: String?, reached: Float?, onBack: () -> Unit, slim: Boolean) {
    Column {
        TopAppBar(
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (counter != null) {
                        Text(counter, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        if (reached != null) {
            val shown by animateFloatAsState(reached, label = "progress")
            LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
        }
    }
}
