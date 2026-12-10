package com.baduklens.app.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.BrandMark
import com.baduklens.app.ui.text.sentence
import com.baduklens.engine.EngineState

/** Logo, name, version and the one sentence that matters: it all runs on the phone. */
@Composable
internal fun AboutHeader(appVersion: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandMark(size = 64.dp)
        Column {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.about_version, appVersion), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text(stringResource(R.string.about_offline))
}

/** Which engine and network are running right now. */
@Composable
internal fun EngineInfo(engine: EngineState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.about_engine), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        val line = when (engine) {
            is EngineState.Ready -> stringResource(R.string.about_engine_ready, engine.version, engine.model.fileName)
            is EngineState.Starting -> stringResource(R.string.about_engine_starting, engine.model.fileName)
            is EngineState.Failed -> stringResource(engine.failure.sentence())
            EngineState.Stopped -> stringResource(R.string.about_engine_stopped)
        }
        Text(line)
        // The engine's own words: technical, always English.
        if (engine is EngineState.Failed && engine.detail.isNotBlank()) {
            Text(engine.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
