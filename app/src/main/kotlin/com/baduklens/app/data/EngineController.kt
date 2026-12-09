package com.baduklens.app.data

import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineModel
import com.baduklens.engine.EngineOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Keeps the engine loaded with the neural network and thread count chosen in the settings.
 * When the user picks another network, the engine is restarted with it.
 */
class EngineController(
    private val engine: AnalysisEngine,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    /** The part of the settings the engine is started with. */
    private data class Choice(val modelId: String?, val searchThreads: Int)

    /** Counts the user's "try again" taps; a new number starts the engine once more. */
    private val retries = MutableStateFlow(0)
    private var job: Job? = null

    /** Starts the engine and keeps following the settings. Call once, when the app starts. */
    fun launch() {
        if (job != null) return
        job = scope.launch {
            settings.settings
                .map { Choice(it.modelId, it.searchThreads) }
                .distinctUntilChanged()
                .combine(retries) { choice, _ -> choice }
                .collectLatest { choice ->
                    // No network in the APK: the engine stays stopped and the screens say so.
                    val model = modelFor(choice.modelId) ?: return@collectLatest
                    engine.start(model, EngineOptions(searchThreads = choice.searchThreads))
                }
        }
    }

    /** Starts the engine again after it failed. */
    fun retry() {
        retries.update { it + 1 }
    }

    /** The network for the id saved in the settings; the app's default (the first one) if there is no such id. */
    fun modelFor(id: String?): EngineModel? = engine.models.firstOrNull { it.id == id } ?: engine.models.firstOrNull()
}
