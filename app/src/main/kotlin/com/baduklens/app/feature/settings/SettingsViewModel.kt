package com.baduklens.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.AppSettings
import com.baduklens.app.data.EngineController
import com.baduklens.app.data.SettingsRepository
import com.baduklens.engine.EngineModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the settings screen shows. */
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    /** The neural networks inside the APK. */
    val models: List<EngineModel> = emptyList(),
    /** The network in use: the chosen one, or the app's default. */
    val activeModel: EngineModel? = null,
)

/** Reads the settings for the screen and saves every change at once. */
class SettingsViewModel(
    private val repository: SettingsRepository,
    private val models: List<EngineModel>,
    private val engineController: EngineController,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = repository.settings
        .map { SettingsUiState(it, models, engineController.modelFor(it.modelId)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(models = models))

    /** Changes the settings: [change] gets the current ones and returns the new ones. */
    fun change(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.update(change) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                SettingsViewModel(container.settings, container.engine.models, container.engineController)
            }
        }
    }
}
