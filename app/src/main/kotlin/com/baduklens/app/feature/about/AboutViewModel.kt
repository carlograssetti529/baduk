package com.baduklens.app.feature.about

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the About screen shows. */
data class AboutUiState(
    val appVersion: String = "",
    val engine: EngineState = EngineState.Stopped,
    /** The software inside the app and its licences. */
    val licenses: List<License> = emptyList(),
    /** The licence whose full text is open, if any. */
    val openLicense: OpenLicense? = null,
    /** The engine's newest log lines, oldest first. */
    val engineLog: List<String> = emptyList(),
)

/** A licence the user has opened, with its text. */
data class OpenLicense(val license: License, val text: String)

class AboutViewModel(
    private val engine: AnalysisEngine,
    private val licenseStore: LicenseStore,
    appVersion: String,
) : ViewModel() {

    private val local = MutableStateFlow(AboutUiState(appVersion = appVersion, engineLog = engine.recentLog()))

    val state: StateFlow<AboutUiState> = combine(local, engine.state) { local, engineState -> local.copy(engine = engineState) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

    init {
        viewModelScope.launch {
            val licenses = licenseStore.list()
            local.update { it.copy(licenses = licenses) }
        }
    }

    fun onOpenLicense(license: License) {
        viewModelScope.launch {
            val text = licenseStore.textOf(license)
            local.update { it.copy(openLicense = OpenLicense(license, text)) }
        }
    }

    fun onCloseLicense() = local.update { it.copy(openLicense = null) }

    /** Reads the engine's log again. */
    fun onRefreshLog() = local.update { it.copy(engineLog = engine.recentLog()) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                AboutViewModel(appContainer().engine, LicenseStore(application.assets), versionOf(application))
            }
        }

        private fun versionOf(context: Context): String =
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
}
