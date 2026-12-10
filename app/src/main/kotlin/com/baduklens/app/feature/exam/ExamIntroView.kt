package com.baduklens.app.feature.exam

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** Before the first question: what the exam is about, how it works, and the button that starts it. */
@Composable
internal fun ExamIntroView(intro: ExamIntro, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.Quiz, contentDescription = null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
            if (intro.isLevelTest) stringResource(R.string.exam_level_test_about) else intro.about,
            modifier = Modifier.widthIn(max = 480.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Card(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val count = if (intro.isLevelTest) R.string.exam_intro_questions_up_to else R.string.exam_intro_questions
                Fact(stringResource(count, intro.questions))
                if (intro.needed > 0) Fact(stringResource(R.string.exam_intro_needed, intro.needed))
                Fact(stringResource(R.string.exam_intro_rules))
                intro.best?.let { best ->
                    val words = if (best.passed) R.string.exam_intro_passed else R.string.exam_intro_best
                    Text(stringResource(words, best.right, best.of), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Button(onClick = onStart, Modifier.widthIn(min = 220.dp)) { Text(stringResource(R.string.exam_start)) }
    }
}

@Composable
private fun Fact(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium)
}
