package com.baduklens.app.feature.exam

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

private val BUTTON_WIDTH = 220.dp
private val TEXT_WIDTH = 480.dp

/** After the last question: how it went, which lessons to look at again, and where to go from here. */
@Composable
internal fun ExamResultView(result: ExamResultUi, actions: ExamActions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        if (result.level != null) LevelFound(result.level) else Graded(result)
        RepeatList(result.repeat, allRight = result.right == result.of, actions.onOpenLesson)
        when {
            result.level != null -> {
                Button(onClick = actions.onAcceptLevel, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.exam_level_start)) }
                OutlinedButton(onClick = actions.onBack, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.exam_level_keep)) }
            }
            result.passed == true -> {
                Button(onClick = actions.onAllLessons, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.lesson_all_lessons)) }
                OutlinedButton(onClick = actions.onStart, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.exam_again)) }
            }
            else -> {
                Button(onClick = actions.onStart, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.exam_again)) }
                OutlinedButton(onClick = actions.onAllLessons, Modifier.widthIn(min = BUTTON_WIDTH)) { Text(stringResource(R.string.lesson_all_lessons)) }
            }
        }
    }
}

/** The result of a level's exam: passed or not, and the score. */
@Composable
private fun Graded(result: ExamResultUi) {
    val passed = result.passed == true
    val colors = MaterialTheme.colorScheme
    Icon(Icons.Filled.EmojiEvents, contentDescription = null, Modifier.size(72.dp), tint = if (passed) colors.primary else colors.outline)
    Text(stringResource(if (passed) R.string.exam_passed else R.string.exam_failed), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(stringResource(R.string.exam_score, result.right, result.of), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Words(stringResource(R.string.exam_needed, result.needed))
    Words(stringResource(if (passed) R.string.exam_passed_text else R.string.exam_failed_text))
}

/** The result of the level test: the level that fits, and the right answers level by level. */
@Composable
private fun LevelFound(level: LevelAdvice) {
    Icon(Icons.Filled.School, contentDescription = null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
    Text(stringResource(R.string.exam_level_result, level.name), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        level.rows.forEach { row ->
            Text(
                stringResource(R.string.exam_level_row, row.name, row.right, row.of),
                style = MaterialTheme.typography.titleMedium,
                color = if (row.enough) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Words(stringResource(if (level.topOfCourse) R.string.exam_level_all else R.string.exam_level_text))
}

@Composable
internal fun Words(text: String) {
    Text(
        text,
        modifier = Modifier.widthIn(max = TEXT_WIDTH),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
