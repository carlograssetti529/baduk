package com.baduklens.app.feature.exam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.feature.lesson.ProgressTopBar
import com.baduklens.app.feature.lesson.StepFooter
import com.baduklens.app.feature.lesson.TallStep
import com.baduklens.app.feature.lesson.WideStep

/**
 * Everything the exam screen shows: the introduction, then question after question, then the
 * result. A question is drawn by the same parts as a step of a lesson.
 */
@Composable
internal fun ExamContent(state: ExamUiState, actions: ExamActions) {
    val sitting = state.status == ExamStatus.QUESTIONS
    // In the middle of a sitting the way out asks first: the answers so far would be lost.
    var askToLeave by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = sitting) { askToLeave = true }

    BoxWithConstraints {
        val wide = maxWidth > maxHeight
        val question = state.question.takeIf { sitting }
        Scaffold(
            topBar = { ExamTopBar(state, onBack = { if (sitting) askToLeave = true else actions.onBack() }, slim = wide) },
            bottomBar = { if (!wide && question != null) StepFooter(question, actions.question) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    state.status == ExamStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.intro != null && state.status == ExamStatus.INTRO -> ExamIntroView(state.intro, actions.onStart)
                    state.result != null && state.status == ExamStatus.RESULT -> ExamResultView(state.result, actions)
                    // Every question starts at its top: what was scrolled belongs to the question before.
                    question != null -> key(state.questionNumber) {
                        if (wide) WideStep(question, actions.question) else TallStep(question, actions.question)
                    }
                    else -> ExamMissing(Modifier.align(Alignment.Center))
                }
            }
        }
    }
    if (askToLeave && sitting) {
        LeaveDialog(
            onLeave = {
                askToLeave = false
                actions.onBack()
            },
            onStay = { askToLeave = false },
        )
    }
}

/** The exam's title, "question 3 of 15" during a sitting, and a line that fills up. */
@Composable
private fun ExamTopBar(state: ExamUiState, onBack: () -> Unit, slim: Boolean) {
    val sitting = state.status == ExamStatus.QUESTIONS && state.questionCount > 0
    ProgressTopBar(
        title = if (state.isLevelTest) stringResource(R.string.exam_level_test_title) else state.title,
        counter = when {
            !sitting -> null
            // The level test stops when the questions get too hard, so it does not say how many there are.
            state.isLevelTest -> stringResource(R.string.exam_question_number, state.questionNumber)
            else -> stringResource(R.string.exam_question, state.questionNumber, state.questionCount)
        },
        reached = when {
            sitting -> state.questionNumber.toFloat() / state.questionCount
            state.status == ExamStatus.RESULT -> 1f
            else -> null
        },
        onBack = onBack,
        slim = slim,
    )
}

@Composable
private fun LeaveDialog(onLeave: () -> Unit, onStay: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.exam_leave_title)) },
        text = { Text(stringResource(R.string.exam_leave_text)) },
        confirmButton = { TextButton(onClick = onLeave) { Text(stringResource(R.string.exam_leave)) } },
        dismissButton = { TextButton(onClick = onStay) { Text(stringResource(R.string.exam_stay)) } },
    )
}

@Composable
private fun ExamMissing(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.exam_missing),
        modifier = modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
