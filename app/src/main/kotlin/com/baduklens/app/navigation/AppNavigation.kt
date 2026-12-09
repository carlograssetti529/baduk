package com.baduklens.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.baduklens.app.data.SharedPhotoInbox
import com.baduklens.app.feature.about.AboutScreen
import com.baduklens.app.feature.analysis.AnalysisScreen
import com.baduklens.app.feature.scan.ScanScreen
import com.baduklens.app.feature.settings.SettingsScreen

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

    NavHost(navController = navController, startDestination = Routes.ANALYSIS) {
        composable(Routes.ANALYSIS) {
            AnalysisScreen(
                onScan = { navController.open(Routes.SCAN) },
                onSettings = { navController.open(Routes.SETTINGS) },
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(
                onFinished = { navController.popBackStack(Routes.ANALYSIS, inclusive = false) },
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

/** Opens a screen; a quick second tap does not open it twice. */
private fun NavHostController.open(route: String) {
    navigate(route) { launchSingleTop = true }
}

/** Goes back one screen; never leaves the app with an empty window. */
private fun NavHostController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
