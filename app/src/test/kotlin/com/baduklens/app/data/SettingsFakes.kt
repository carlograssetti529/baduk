package com.baduklens.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The settings for tests: they live as long as the test. */
internal class FakeSettings(start: AppSettings = AppSettings()) : SettingsRepository {
    val now = MutableStateFlow(start)
    override val settings: Flow<AppSettings> = now

    override suspend fun update(change: (AppSettings) -> AppSettings) = now.update(change)
}
