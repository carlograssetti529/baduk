package com.baduklens.app

import android.content.res.Configuration
import com.baduklens.app.data.AppLanguage
import com.baduklens.app.data.SettingsRepository
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Shows the app in the language chosen on the Settings screen instead of the phone's.
 * Used by [MainActivity]: a window cannot change its language once it exists, so the choice has to
 * be known before the first screen is built.
 */
internal object ChosenLanguage {

    /**
     * The language chosen in the settings. This waits for the settings file - a few milliseconds
     * when the app starts, nothing afterwards (the settings are kept in memory).
     */
    fun read(settings: SettingsRepository): AppLanguage = runBlocking { settings.settings.first().language }

    /**
     * The locale a window shows [language] in; `null` = the phone decides. If the phone itself is set
     * to a regional kind of that language (Mexican Spanish), that one is used: it has the same texts,
     * and it knows how numbers are written there.
     */
    fun localeFor(language: AppLanguage, phone: List<Locale>): Locale? {
        val chosen = language.locale ?: return null
        return phone.firstOrNull { it.language == chosen.language } ?: chosen
    }

    /**
     * What a window adds to the phone's configuration to show [language]: the language and nothing
     * else, so that dark mode, font size and rotation still follow the phone. `null` = nothing to add.
     */
    fun configurationFor(language: AppLanguage, phone: Configuration): Configuration? {
        val phoneLocales = List(phone.locales.size()) { phone.locales[it] }
        return localeFor(language, phoneLocales)?.let { locale -> Configuration().apply { setLocale(locale) } }
    }
}
