package com.baduklens.app.feature.exam

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.feature.lesson.LessonActions
import com.baduklens.app.ui.text.courseLanguage

/**
 * An exam: the test at the end of a level, or the level test.
 * This function only connects [ExamViewModel] to [ExamContent], which draws everything.
 */
@Composable
fun ExamScreen(
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onAllLessons: () -> Unit,
    viewModel: ExamViewModel = viewModel(factory = ExamViewModel.Factory),
) {
    val language = courseLanguage()
    LaunchedEffect(viewModel, language) { viewModel.onLanguage(language) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenLesson, onAllLessons) {
        ExamActions(
            onBack = onBack,
            onStart = viewModel::onStart,
            question = LessonActions(
                onBoardTap = viewModel::onBoardTap,
                onChoose = viewModel::onChoose,
                onSkip = viewModel::onSkip,
                onNext = viewModel::onNext,
            ),
            onOpenLesson = onOpenLesson,
            onAllLessons = onAllLessons,
            onAcceptLevel = {
                viewModel.onAcceptLevel()
                onAllLessons()
            },
        )
    }
    ExamContent(state, actions)
}
