package com.baduklens.app.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.R
import com.baduklens.app.ui.text.courseLanguage
import com.baduklens.core.course.CourseLevel

/** The lessons of one level, chapter by chapter, with the learner's progress, and the level's exam at the end. */
@Composable
fun LearnScreen(
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenExam: (String) -> Unit,
    viewModel: LearnViewModel = viewModel(factory = LearnViewModel.Factory),
) {
    val language = courseLanguage()
    LaunchedEffect(viewModel, language) { viewModel.onLanguage(language) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    LearnContent(state, onBack, viewModel::onLevel, onOpenLesson, onOpenExam)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LearnContent(
    state: LearnUiState,
    onBack: () -> Unit,
    onLevel: (CourseLevel) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenExam: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.learn_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (state.status) {
                LearnStatus.LOADING -> CircularProgressIndicator(Modifier.padding(top = 48.dp))
                LearnStatus.MISSING -> Text(
                    stringResource(R.string.learn_unavailable),
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LearnStatus.READY -> Column(
                    Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    LevelHeader(state, onLevel)
                    state.chapters.forEach { chapter -> ChapterCard(chapter, onOpenLesson) }
                    state.exam?.let { ExamCard(it, onOpenExam) }
                }
            }
        }
    }
}
