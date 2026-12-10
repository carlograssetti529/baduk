package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.text.sentence

/**
 * A search of the game ended without an answer: [title] says what is missing, then comes the
 * engine's reason if it gave one, and the button that asks again.
 */
@Composable
internal fun SearchFailureCard(title: Int, failure: SearchFailure, onRetry: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            failure.failure?.let { Text(stringResource(it.sentence()), style = MaterialTheme.typography.bodyMedium) }
            // The engine's own words: technical, always English.
            if (failure.detail.isNotBlank()) {
                Text(failure.detail, style = MaterialTheme.typography.bodySmall, maxLines = 6, overflow = TextOverflow.Ellipsis)
            }
            Button(onClick = onRetry) { Text(stringResource(R.string.engine_retry)) }
        }
    }
}
