package com.baduklens.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.data.AppSettings
import com.baduklens.engine.EngineModel

/** Settings of the engine: which neural network, how long to think, how many processor threads. */
@Composable
internal fun EngineSettings(state: SettingsUiState, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    val settings = state.settings
    SettingsGroup(stringResource(R.string.settings_engine)) {
        state.models.forEach { model ->
            NetworkChoice(model, selected = model == state.activeModel) { onChange { it.copy(modelId = model.id) } }
        }

        val recommended = state.activeModel?.recommendedVisits
        SettingLabel(stringResource(R.string.settings_playouts), stringResource(R.string.settings_playouts_help))
        ChoiceChips<Int?>(
            choices = listOf<Int?>(null) + AppSettings.VISIT_CHOICES,
            selected = settings.maxVisits,
            label = { visits ->
                when {
                    visits != null -> visits.toString()
                    recommended != null -> stringResource(R.string.settings_auto_with_value, recommended)
                    else -> stringResource(R.string.settings_auto)
                }
            },
            onChoose = { visits -> onChange { it.copy(maxVisits = visits) } },
        )

        SettingLabel(stringResource(R.string.settings_threads), stringResource(R.string.settings_threads_help))
        ChoiceChips(
            choices = listOf(0, 1, 2, 3, 4, 6, 8),
            selected = settings.searchThreads,
            label = { threads -> if (threads == 0) stringResource(R.string.settings_auto) else threads.toString() },
            onChoose = { threads -> onChange { it.copy(searchThreads = threads) } },
        )
    }
}

@Composable
private fun NetworkChoice(model: EngineModel, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        SettingLabel(
            name = ModelNames.title(model),
            explanation = stringResource(R.string.settings_network_line, ModelNames.summary(model), model.sizeBytes / 1_000_000),
            modifier = Modifier.weight(1f),
        )
    }
}
