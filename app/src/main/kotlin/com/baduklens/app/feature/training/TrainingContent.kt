package com.baduklens.app.feature.training

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.feature.lesson.ProgressTopBar
import com.baduklens.app.feature.lesson.StepFooter
import com.baduklens.app.feature.lesson.TallStep
import com.baduklens.app.feature.lesson.WideStep

/**
 * Everything the training screen shows: exercise after exercise, then the result. An exercise is
 * drawn by the same parts as a step of a lesson (see `feature/lesson/StepLayouts.kt`).
 */
@Composable
internal fun TrainingContent(state: TrainingUiState, actions: TrainingActions) {
    BoxWithConstraints {
        val wide = maxWidth > maxHeight
        val exercise = state.exercise.takeIf { state.status == TrainingStatus.EXERCISES }?.let { ownGameWords(it, state.own) }
        Scaffold(
            topBar = {
                ProgressTopBar(
                    title = stringResource(R.string.training_title),
                    counter = if (exercise != null) stringResource(R.string.training_exercise, state.number, state.count) else null,
                    reached = if (state.count > 0) state.number.toFloat() / state.count else null,
                    onBack = actions.onBack,
                    slim = wide,
                )
            },
            bottomBar = { if (!wide && exercise != null) StepFooter(exercise, actions.exercise) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.status == TrainingStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.end != null -> TrainingEndView(state.end, actions)
                    // Every exercise starts at its top: what was scrolled belongs to the one before.
                    exercise != null -> key(state.number) {
                        if (wide) WideStep(exercise, actions.exercise) else TallStep(exercise, actions.exercise)
                    }
                    else -> TrainingEmptyView(actions.onLessons)
                }
            }
        }
    }
}
