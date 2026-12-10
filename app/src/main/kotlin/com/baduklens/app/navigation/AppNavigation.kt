package com.baduklens.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.baduklens.app.data.SharedPhotoInbox
import com.baduklens.app.feature.about.AboutScreen
import com.baduklens.app.feature.analysis.AnalysisScreen
import com.baduklens.app.feature.exam.ExamPapers
import com.baduklens.app.feature.exam.ExamScreen
import com.baduklens.app.feature.home.HomeScreen
import com.baduklens.app.feature.learn.LearnScreen
import com.baduklens.app.feature.lesson.LessonScreen
import com.baduklens.app.feature.play.PlayScreen
import com.baduklens.app.feature.scan.ScanScreen
import com.baduklens.app.feature.settings.SettingsScreen
import com.baduklens.app.feature.training.TrainingScreen

/**
 * Which screen is shown, and how the screens lead to each other.
 * To add a screen: add its name to [Routes] and a `composable(...)` block here.
 */
@Composable
fun AppNavigation(sharedPhotos: SharedPhotoInbox) {
    val navController = rememberNavController()

    // A picture shared from another app opens the scan screen, which then picks the picture up.
    val sharedPhoto by sharedPhotos.pending.collectAsStateWithLifecycle()
    LaunchedEffect(sharedPhoto) {
        if (sharedPhoto != null) navController.open(Routes.SCAN)
    }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenLesson = { id -> navController.open(Routes.lesson(id)) },
                onLearn = { navController.open(Routes.LEARN) },
                onLevelTest = { navController.open(Routes.exam(ExamPapers.LEVEL_TEST)) },
                onTrain = { navController.open(Routes.TRAINING) },
                onPlay = { navController.open(Routes.PLAY) },
                onScan = { navController.open(Routes.SCAN) },
                onBoard = { navController.open(Routes.ANALYSIS) },
                onSettings = { navController.open(Routes.SETTINGS) },
            )
        }
        courseScreens(navController)
        composable(Routes.PLAY) {
            PlayScreen(
                onBack = { navController.goBack() },
                // "See why": the mistake is on the analysis board by now. "Back" there leads to the review again.
                onStudy = { navController.open(Routes.ANALYSIS) },
                onTrain = { navController.open(Routes.TRAINING) },
            )
        }
        composable(Routes.ANALYSIS) {
            AnalysisScreen(
                onBack = { navController.goBack() },
                onScan = { navController.open(Routes.SCAN) },
                onSettings = { navController.open(Routes.SETTINGS) },
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(
                // The position that was read is shown on the analysis screen, whichever screen the camera was opened from.
                onFinished = {
                    navController.navigate(Routes.ANALYSIS) {
                        popUpTo(Routes.SCAN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = { navController.goBack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.goBack() },
                onAbout = { navController.open(Routes.ABOUT) },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.goBack() })
        }
    }
}

/** The list of lessons, a lesson, an exam and the daily training. */
private fun NavGraphBuilder.courseScreens(navController: NavHostController) {
    composable(Routes.LEARN) {
        LearnScreen(
            onBack = { navController.goBack() },
            onOpenLesson = { id -> navController.open(Routes.lesson(id)) },
            onOpenExam = { id -> navController.open(Routes.exam(id)) },
        )
    }
    composable(Routes.LESSON) {
        LessonScreen(
            onBack = { navController.goBack() },
            // The next lesson takes the place of the finished one: "back" leads to where the learner came from.
            onOpenLesson = { id ->
                navController.navigate(Routes.lesson(id)) { popUpTo(Routes.LESSON) { inclusive = true } }
            },
            onAllLessons = { navController.openLessonList() },
        )
    }
    composable(Routes.EXAM) {
        ExamScreen(
            onBack = { navController.goBack() },
            onOpenLesson = { id -> navController.open(Routes.lesson(id)) },
            onAllLessons = { navController.openLessonList() },
        )
    }
    composable(Routes.TRAINING) {
        TrainingScreen(
            onBack = { navController.goBack() },
            onLessons = { navController.openLessonList() },
        )
    }
}

/** Shows the list of lessons with nothing but the home screen behind it. */
private fun NavHostController.openLessonList() {
    navigate(Routes.LEARN) {
        popUpTo(Routes.HOME)
        launchSingleTop = true
    }
}

/** Opens a screen; a quick second tap does not open it twice. */
private fun NavHostController.open(route: String) {
    navigate(route) { launchSingleTop = true }
}

/** Goes back one screen; never leaves the app with an empty window. */
private fun NavHostController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
