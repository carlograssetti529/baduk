package com.baduklens.app.feature.lesson

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * Everything the lesson screen shows. An upright phone has the board above the text and the
 * buttons at the bottom; a phone on its side has the board on the left (see `StepLayouts.kt`).
 */
@Composable
internal fun LessonContent(state: LessonUiState, actions: LessonActions) {
    BoxWithConstraints {
        val wide = maxWidth > maxHeight
        // After the last step the page "lesson complete" takes the place of the steps.
        val step = state.step.takeIf { state.end == null }
        Scaffold(
            topBar = { LessonTopBar(state, actions.onBack, slim = wide) },
            bottomBar = { if (!wide && step != null) StepFooter(step, actions) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.status == LessonStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.end != null -> LessonEndView(state.end, actions)
                    step == null -> LessonMissing(Modifier.align(Alignment.Center))
                    // Every step starts at its top: what was scrolled belongs to the step before.
                    else -> key(state.stepNumber) {
                        if (wide) WideStep(step, actions) else TallStep(step, actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonMissing(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.lesson_missing),
        modifier = modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
