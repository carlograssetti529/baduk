package com.baduklens.app.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** One chapter: its name, and its lessons as rows to tap. */
@Composable
internal fun ChapterCard(chapter: ChapterUi, onOpenLesson: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(chapter.name, style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            chapter.lessons.forEachIndexed { index, lesson ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LessonRowView(lesson, onClick = { onOpenLesson(lesson.id) })
            }
        }
    }
}

@Composable
private fun LessonRowView(lesson: LessonRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LessonBadge(lesson)
        Column(Modifier.weight(1f)) {
            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
            if (lesson.about.isNotEmpty()) {
                Text(lesson.about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (lesson.isNext) NextLabel()
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A finished lesson has a check mark; the others show their number. The lesson to take next stands out. */
@Composable
private fun LessonBadge(lesson: LessonRow) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(32.dp)
            .background(if (lesson.done) colors.primary else Color.Transparent, CircleShape)
            .border(1.5.dp, if (lesson.done || lesson.isNext) colors.primary else colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (lesson.done) {
            Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.learn_done), Modifier.size(18.dp), tint = colors.onPrimary)
        } else {
            Text(
                lesson.number.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (lesson.isNext) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NextLabel() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = CircleShape,
    ) {
        Text(
            stringResource(R.string.learn_next),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
