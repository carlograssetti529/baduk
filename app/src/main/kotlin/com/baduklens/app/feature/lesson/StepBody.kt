package com.baduklens.app.feature.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.StoneDot
import com.baduklens.core.model.Stone

/** The words of a step: a page's text, or an exercise's question with everything the learner needs to answer it. */
@Composable
internal fun StepBody(step: StepUi, actions: LessonActions, modifier: Modifier = Modifier) {
    val solved = step.feedback?.isRight == true
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        step.title?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
        Paragraphs(step.text, isQuestion = step.kind != StepKind.PAGE)
        if (step.options.isNotEmpty()) QuizOptions(step.options, actions.onChoose)
        // A problem is answered once per try; a point can be tapped again and again until it is the right one.
        if (step.feedback == null || (step.kind == StepKind.TAP && !solved)) HowToAnswer(step)
        if (step.moveNotAllowed) {
            Text(
                stringResource(R.string.lesson_not_allowed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Hint(step, actions.onHint)
    }
}

/** The lesson files separate paragraphs with an empty line. */
@Composable
private fun Paragraphs(text: String, isQuestion: Boolean) {
    val style = MaterialTheme.typography.bodyLarge
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        text.split("\n\n").filter { it.isNotBlank() }.forEach { paragraph ->
            Text(paragraph.trim(), style = if (isQuestion) style.copy(fontWeight = FontWeight.Medium) else style)
        }
    }
}

/** One line that says what a tap on the board does in this step. Pages and quizzes need none. */
@Composable
private fun HowToAnswer(step: StepUi) {
    val text = when {
        step.answerShown && step.kind == StepKind.PLAY -> R.string.lesson_answer_play
        step.answerShown -> R.string.lesson_answer_tap
        step.learnerPlays == Stone.BLACK -> R.string.lesson_you_play_black
        step.learnerPlays == Stone.WHITE -> R.string.lesson_you_play_white
        step.kind == StepKind.TAP -> R.string.lesson_tap_board
        else -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val colour = MaterialTheme.colorScheme.onSurfaceVariant
        if (step.learnerPlays != null) StoneDot(step.learnerPlays) else Icon(Icons.Filled.TouchApp, null, Modifier.size(18.dp), colour)
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = colour)
    }
}

/** The step's hint - or, while the learner has not asked for it, the button that shows it. */
@Composable
private fun Hint(step: StepUi, onHint: () -> Unit) {
    if (step.hint != null) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Lightbulb, contentDescription = stringResource(R.string.lesson_hint), Modifier.size(20.dp))
                Text(step.hint, style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else if (step.canAskForHint) {
        TextButton(onClick = onHint) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, Modifier.size(18.dp))
            Text(stringResource(R.string.lesson_hint), Modifier.padding(start = 8.dp))
        }
    }
}
