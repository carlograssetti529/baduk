package com.baduklens.app.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** The exam at the end of a level: what it asks, the learner's best result, and the button that opens it. */
@Composable
internal fun ExamCard(exam: ExamRow, onOpenExam: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val passed = exam.best?.passed == true
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.learn_exam), style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = if (passed) colors.primary else colors.onSurfaceVariant)
                    Text(exam.title, style = MaterialTheme.typography.titleSmall)
                }
                if (exam.about.isNotEmpty()) Text(exam.about, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(
                    stringResource(R.string.learn_exam_questions, exam.questions, exam.needed),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                exam.best?.let { best ->
                    val words = if (best.passed) R.string.learn_exam_passed else R.string.learn_exam_best
                    Text(stringResource(words, best.right, best.of), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
                // Once the exam is passed the button steps back: the learner's way goes on to the next level.
                if (passed) {
                    OutlinedButton(onClick = { onOpenExam(exam.id) }) { Text(stringResource(R.string.learn_exam_again)) }
                } else {
                    Button(onClick = { onOpenExam(exam.id) }) { Text(stringResource(if (exam.best == null) R.string.learn_exam_take else R.string.learn_exam_again)) }
                }
            }
        }
    }
}
