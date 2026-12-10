package com.baduklens.app.feature.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.feature.lesson.LessonActions
import com.baduklens.app.ui.text.courseLanguage

/** Everything the learner can do on the training screen. The screen's parts call these; nothing else. */
class TrainingActions(
    /** Leaves the training. What was answered so far is remembered. */
    val onBack: () -> Unit = {},
    /** What the learner does with an exercise. It is drawn like a step of a lesson, so these are a lesson's actions. */
    val exercise: LessonActions = LessonActions(),
    /** Another session. */
    val onAgain: () -> Unit = {},
    /** Opens the list of lessons. */
    val onLessons: () -> Unit = {},
)

/**
 * The daily training: a handful of exercises from the lessons the learner has finished.
 * This function only connects [TrainingViewModel] to [TrainingContent], which draws everything.
 */
@Composable
fun TrainingScreen(
    onBack: () -> Unit,
    onLessons: () -> Unit,
    viewModel: TrainingViewModel = viewModel(factory = TrainingViewModel.Factory),
) {
    val language = courseLanguage()
    LaunchedEffect(viewModel, language) { viewModel.onLanguage(language) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onLessons) {
        TrainingActions(
            onBack = onBack,
            exercise = LessonActions(
                onBoardTap = viewModel::onBoardTap,
                onChoose = viewModel::onChoose,
                onHint = viewModel::onHint,
                onRetry = viewModel::onRetry,
                onShowAnswer = viewModel::onShowAnswer,
                onSkip = viewModel::onSkip,
                onNext = viewModel::onNext,
            ),
            onAgain = viewModel::onAgain,
            onLessons = onLessons,
        )
    }
    TrainingContent(state, actions)
}
