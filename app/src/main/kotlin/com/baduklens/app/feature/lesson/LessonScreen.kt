package com.baduklens.app.feature.lesson

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.ui.text.courseLanguage

/**
 * One lesson of the course, step by step.
 * This function only connects [LessonViewModel] to [LessonContent], which draws everything.
 *
 * @param onOpenLesson opens the lesson with this id in place of the one on the screen.
 */
@Composable
fun LessonScreen(
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onAllLessons: () -> Unit,
    viewModel: LessonViewModel = viewModel(factory = LessonViewModel.Factory),
) {
    val language = courseLanguage()
    LaunchedEffect(viewModel, language) { viewModel.onLanguage(language) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenLesson, onAllLessons) {
        LessonActions(
            onBack = onBack,
            onBoardTap = viewModel::onBoardTap,
            onChoose = viewModel::onChoose,
            onHint = viewModel::onHint,
            onRetry = viewModel::onRetry,
            onShowAnswer = viewModel::onShowAnswer,
            onPrevious = viewModel::onPrevious,
            onNext = viewModel::onNext,
            onOpenLesson = onOpenLesson,
            onAllLessons = onAllLessons,
        )
    }
    LessonContent(state, actions)
}
