package com.baduklens.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.BrandMark

/**
 * Everything the home screen shows, as cards: the learner's day, the course, the teaching game
 * and the analysis. They are one above the other on an upright phone, and in two columns where
 * the screen is wide enough.
 */
@Composable
internal fun HomeContent(state: HomeUiState, actions: HomeActions) {
    BoxWithConstraints {
        val onItsSide = maxWidth > maxHeight
        val sideBySide = onItsSide && maxWidth >= 600.dp
        Scaffold(topBar = { HomeTopBar(actions.onSettings, slim = onItsSide) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                val scroll = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
                if (sideBySide) {
                    Row(Modifier.widthIn(max = 1000.dp).then(scroll), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { LearningCards(state, actions) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { BoardCards(state, actions) }
                    }
                } else {
                    Column(Modifier.widthIn(max = 640.dp).then(scroll), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        LearningCards(state, actions)
                        BoardCards(state, actions)
                    }
                }
            }
        }
    }
}

/**
 * The learner's day and the course. The day comes first once there is something to train;
 * before that the course does, because the first thing to do is a lesson.
 */
@Composable
private fun LearningCards(state: HomeUiState, actions: HomeActions) {
    val today = state.today
    if (today != null && today.canTrain) TodayCard(today, actions)
    CourseCard(state, actions)
    if (today != null && !today.canTrain) TodayCard(today, actions)
}

/** What is done on a whole board: a game against the engine, and the analysis of a real game. */
@Composable
private fun BoardCards(state: HomeUiState, actions: HomeActions) {
    state.play?.let { PlayCard(it, actions) }
    AnalyseCard(actions)
}

/** The bar at the top: logo, name and settings. [slim] saves height when the phone lies on its side. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(onSettings: () -> Unit, slim: Boolean) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = if (slim) 28.dp else 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
        },
        actions = {
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.analysis_settings))
            }
        },
        expandedHeight = if (slim) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
    )
}
