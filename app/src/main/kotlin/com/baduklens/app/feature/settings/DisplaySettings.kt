package com.baduklens.app.feature.settings

import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.data.AppSettings
import kotlin.math.roundToInt

/** Settings of what is drawn on the board. */
@Composable
internal fun DisplaySettings(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsGroup(stringResource(R.string.settings_display)) {
        SettingLabel(stringResource(R.string.settings_suggestions, settings.suggestionCount), stringResource(R.string.settings_suggestions_help))
        Slider(
            value = settings.suggestionCount.toFloat(),
            onValueChange = { value -> onChange { it.copy(suggestionCount = value.roundToInt()) } },
            valueRange = 1f..AppSettings.MAX_SUGGESTIONS.toFloat(),
            steps = AppSettings.MAX_SUGGESTIONS - 2,
        )
        SwitchSetting(
            stringResource(R.string.settings_territory),
            stringResource(R.string.settings_territory_help),
            settings.showOwnership,
        ) { on -> onChange { it.copy(showOwnership = on) } }
        SwitchSetting(
            stringResource(R.string.settings_coordinates),
            stringResource(R.string.settings_coordinates_help),
            settings.showCoordinates,
        ) { on -> onChange { it.copy(showCoordinates = on) } }
    }
}
