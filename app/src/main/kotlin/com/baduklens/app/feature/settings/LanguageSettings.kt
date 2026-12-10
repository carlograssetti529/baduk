package com.baduklens.app.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.data.AppLanguage
import com.baduklens.app.data.AppSettings

/**
 * The language of the app's texts: the phone's, or one of the languages the app is translated into.
 * `MainActivity` sees the change and builds the window again in the new language.
 */
@Composable
internal fun LanguageSettings(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsGroup(stringResource(R.string.settings_language)) {
        ChoiceChips(
            choices = AppLanguage.entries,
            selected = settings.language,
            // Every language is named in its own words, so that everybody can find their own.
            label = { language -> language.ownName ?: stringResource(R.string.settings_language_system) },
            onChoose = { language -> onChange { it.copy(language = language) } },
        )
    }
}
