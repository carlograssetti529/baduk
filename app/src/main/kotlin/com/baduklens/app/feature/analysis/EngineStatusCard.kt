package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.text.sentence
import com.baduklens.engine.EngineState

/** Tells the user why there is no advice yet: the engine is still loading, or it failed. */
@Composable
internal fun EngineStatusCard(engine: EngineState, hasNetworks: Boolean, onRetry: () -> Unit) {
    when {
        engine is EngineState.Failed -> EngineFailedCard(engine, onRetry)
        !hasNetworks -> BusyOrInfoCard(stringResource(R.string.engine_no_network), busy = false)
        engine is EngineState.Starting && engine.stage == EngineState.Starting.Stage.UNPACKING_NETWORK ->
            BusyOrInfoCard(stringResource(R.string.engine_unpacking), busy = true)
        else -> BusyOrInfoCard(stringResource(R.string.engine_loading), busy = true)
    }
}

@Composable
private fun BusyOrInfoCard(text: String, busy: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EngineFailedCard(failed: EngineState.Failed, onRetry: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(failed.failure.sentence()), style = MaterialTheme.typography.titleMedium)
            // The engine's own words: technical, always English.
            if (failed.detail.isNotBlank()) {
                Text(failed.detail, style = MaterialTheme.typography.bodySmall, maxLines = 6, overflow = TextOverflow.Ellipsis)
            }
            Button(onClick = onRetry) { Text(stringResource(R.string.engine_retry)) }
        }
    }
}
