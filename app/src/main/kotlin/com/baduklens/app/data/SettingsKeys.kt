package com.baduklens.app.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.baduklens.core.model.RuleSet

/**
 * How [AppSettings] are stored on the phone: one named value per setting.
 * Never rename a key that has been released - users would lose that setting.
 */
internal object SettingsKeys {
    private val RULES = stringPreferencesKey("rules")
    private val KOMI = doublePreferencesKey("komi")
    private val MODEL_ID = stringPreferencesKey("model_id")
    private val MAX_VISITS = intPreferencesKey("max_visits")
    private val SEARCH_THREADS = intPreferencesKey("search_threads")
    private val SUGGESTION_COUNT = intPreferencesKey("suggestion_count")
    private val SHOW_OWNERSHIP = booleanPreferencesKey("show_ownership")
    private val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
    private val LANGUAGE = stringPreferencesKey("language")

    /** Builds the settings from what is stored; anything missing or out of range gets its default. */
    fun read(stored: Preferences): AppSettings {
        val defaults = AppSettings()
        val rules = RuleSet.entries.firstOrNull { it.name == stored[RULES] } ?: defaults.rules
        return AppSettings(
            rules = rules,
            komi = (stored[KOMI] ?: rules.defaultKomi).coerceIn(AppSettings.MIN_KOMI, AppSettings.MAX_KOMI),
            modelId = stored[MODEL_ID],
            maxVisits = stored[MAX_VISITS]?.coerceAtLeast(1),
            searchThreads = (stored[SEARCH_THREADS] ?: defaults.searchThreads)
                .coerceIn(0, AppSettings.MAX_SEARCH_THREADS),
            suggestionCount = (stored[SUGGESTION_COUNT] ?: defaults.suggestionCount)
                .coerceIn(1, AppSettings.MAX_SUGGESTIONS),
            showOwnership = stored[SHOW_OWNERSHIP] ?: defaults.showOwnership,
            showCoordinates = stored[SHOW_COORDINATES] ?: defaults.showCoordinates,
            language = AppLanguage.entries.firstOrNull { it.name == stored[LANGUAGE] } ?: defaults.language,
        )
    }

    /** Stores every field of [settings] into [target]. */
    fun write(settings: AppSettings, target: MutablePreferences) {
        target[RULES] = settings.rules.name
        target[KOMI] = settings.komi
        target.setOrRemove(MODEL_ID, settings.modelId)
        target.setOrRemove(MAX_VISITS, settings.maxVisits)
        target[SEARCH_THREADS] = settings.searchThreads
        target[SUGGESTION_COUNT] = settings.suggestionCount
        target[SHOW_OWNERSHIP] = settings.showOwnership
        target[SHOW_COORDINATES] = settings.showCoordinates
        target[LANGUAGE] = settings.language.name
    }

    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }
}
