package com.baduklens.app.feature.lesson

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The answers of a quiz, one large button each. The one the learner picked shows whether it was right. */
@Composable
internal fun QuizOptions(options: List<OptionUi>, onChoose: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option -> OptionButton(option, onClick = { onChoose(option.number) }) }
    }
}

@Composable
private fun OptionButton(option: OptionUi, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container = when (option.mark) {
        OptionMark.RIGHT -> colors.primaryContainer
        OptionMark.WRONG -> colors.errorContainer
        OptionMark.NONE -> colors.surfaceContainerLow
    }
    val content = when (option.mark) {
        OptionMark.RIGHT -> colors.onPrimaryContainer
        OptionMark.WRONG -> colors.onErrorContainer
        // Once the question is answered, the answers that were not picked step back.
        OptionMark.NONE -> if (option.enabled) colors.onSurface else colors.onSurfaceVariant
    }
    val edge = when (option.mark) {
        OptionMark.RIGHT -> colors.primary
        OptionMark.WRONG -> colors.error
        OptionMark.NONE -> colors.outlineVariant
    }
    Surface(
        onClick = onClick,
        enabled = option.enabled,
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, edge),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(option.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            when (option.mark) {
                OptionMark.RIGHT -> Icon(Icons.Filled.CheckCircle, contentDescription = null)
                OptionMark.WRONG -> Icon(Icons.Filled.Cancel, contentDescription = null)
                OptionMark.NONE -> Unit
            }
        }
    }
}
