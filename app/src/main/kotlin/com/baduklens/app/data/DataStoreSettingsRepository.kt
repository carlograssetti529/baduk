package com.baduklens.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** One settings file for the whole app, kept in the app's private storage. */
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** [SettingsRepository] that keeps the settings in a Jetpack DataStore file. */
internal class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    override val settings: Flow<AppSettings> = context.settingsStore.data
        // An unreadable file must not break the app: fall back to the defaults.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(SettingsKeys::read)
        .distinctUntilChanged()

    override suspend fun update(change: (AppSettings) -> AppSettings) {
        context.settingsStore.edit { stored ->
            SettingsKeys.write(change(SettingsKeys.read(stored)), stored)
        }
    }
}
