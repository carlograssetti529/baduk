package com.baduklens.app.feature.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * The verdict on the learner's answer: "Right!" or "Not quite", the lesson's words about it, and
 * after a mistake the ways to go on. Green for right, red for wrong - and a word and a sign, for
 * those who do not tell the colours apart.
 */
@Composable
internal fun FeedbackPanel(feedback: Feedback, actions: LessonActions, modifier: Modifier = Modifier, shape: Shape = RectangleShape) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (feedback.isRight) colors.primaryContainer else colors.errorContainer,
        contentColor = if (feedback.isRight) colors.onPrimaryContainer else colors.onErrorContainer,
        shape = shape,
        // A screen reader reads the verdict out when it appears.
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (feedback.isRight) Icons.Filled.CheckCircle else Icons.Filled.Cancel, contentDescription = null)
                Text(
                    stringResource(if (feedback.isRight) R.string.lesson_right else R.string.lesson_wrong),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (feedback.text.isNotEmpty()) Text(feedback.text, style = MaterialTheme.typography.bodyMedium)
            if (feedback.canRetry || feedback.canShowAnswer) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (feedback.canRetry) {
                        Button(onClick = actions.onRetry, colors = ButtonDefaults.buttonColors(colors.error, colors.onError)) {
                            Text(stringResource(R.string.lesson_try_again))
                        }
                    }
                    if (feedback.canShowAnswer) {
                        TextButton(onClick = actions.onShowAnswer) {
                            Text(stringResource(R.string.lesson_show_answer), color = colors.onErrorContainer)
                        }
                    }
                }
            }
        }
    }
}

/**
 * "Back" and "Next". "Next" wakes up when the step is done; on the last step it is called "Finish".
 * A question of an exam has "I don't know" in place of "Back".
 */
@Composable
internal fun StepButtons(step: StepUi, actions: LessonActions, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (step.canGoBack) {
            OutlinedButton(onClick = actions.onPrevious) { Text(stringResource(R.string.lesson_previous)) }
        }
        if (step.canSkip) {
            OutlinedButton(onClick = actions.onSkip) { Text(stringResource(R.string.exam_skip)) }
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = actions.onNext, enabled = step.canGoOn) {
            Text(stringResource(if (step.isLast) R.string.lesson_finish else R.string.lesson_next))
        }
    }
}
