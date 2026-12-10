package com.baduklens.app.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.ui.text.courseLanguage

/**
 * The first screen: the learner's day, their course, and the way to the analysis of their own games.
 * This function only connects [HomeViewModel] to [HomeContent], which draws everything.
 */
@Composable
fun HomeScreen(
    onOpenLesson: (String) -> Unit,
    onLearn: () -> Unit,
    onLevelTest: () -> Unit,
    onTrain: () -> Unit,
    onScan: () -> Unit,
    onBoard: () -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val language = courseLanguage()
    LaunchedEffect(viewModel, language) { viewModel.onLanguage(language) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenLesson, onLearn, onLevelTest, onTrain, onScan, onBoard, onSettings) {
        HomeActions(
            onLevel = viewModel::onLevel,
            onOpenLesson = onOpenLesson,
            onLearn = onLearn,
            onLevelTest = onLevelTest,
            onTrain = onTrain,
            onGoal = viewModel::onGoal,
            onScan = onScan,
            onBoard = onBoard,
            onSettings = onSettings,
        )
    }
    HomeContent(state, actions)
}
