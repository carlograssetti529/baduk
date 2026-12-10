package com.baduklens.app.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsKeysTest {

    @Test
    fun `settings come back as they were stored`() {
        val settings = AppSettings(komi = 0.5, maxVisits = 400, showOwnership = false, language = AppLanguage.KOREAN)
        val stored = mutablePreferencesOf()

        SettingsKeys.write(settings, stored)

        assertEquals(settings, SettingsKeys.read(stored))
    }

    @Test
    fun `with nothing stored the app follows the phone's language`() {
        assertEquals(AppLanguage.SYSTEM, SettingsKeys.read(emptyPreferences()).language)
    }

    @Test
    fun `a language this version does not know is the phone's language`() {
        val stored = preferencesOf(stringPreferencesKey("language") to "KLINGON")

        assertEquals(AppLanguage.SYSTEM, SettingsKeys.read(stored).language)
    }
}
