package com.baduklens.app.data

import kotlinx.coroutines.flow.Flow

/** Reads and saves the user's [AppSettings]. */
interface SettingsRepository {

    /** The current settings. Emits again after every change. */
    val settings: Flow<AppSettings>

    /** Changes the settings: [change] receives the current ones and returns the new ones. */
    suspend fun update(change: (AppSettings) -> AppSettings)
}
