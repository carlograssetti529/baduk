package com.baduklens.engine

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * The Go engine that runs inside the app. Everything happens on the device: the engine code and the
 * neural networks are packed into the APK, and nothing is sent over the network.
 *
 * Get one with [AnalysisEngines.create]. Use a single instance for the whole app.
 *
 * CONTRACT - the app is written against this interface; keep the signatures.
 */
interface AnalysisEngine {

    /** What the engine is doing right now. */
    val state: StateFlow<EngineState>

    /** The neural networks packed into this APK, in the order of `models.json`. The first is the default. */
    val models: List<EngineModel>

    /**
     * Loads [model] and gets the engine ready. If another network (or the same one with other [options])
     * is loaded, the engine is stopped first. Does nothing if exactly this is already loaded.
     * Returns when [state] is [EngineState.Ready] or [EngineState.Failed]; it does not throw.
     */
    suspend fun start(model: EngineModel, options: EngineOptions = EngineOptions())

    /**
     * Analyses one position. The flow emits better and better results while the search runs; the last
     * one has `isFinal = true`, then the flow completes. Cancelling the collection stops the search.
     *
     * A board of any size up to 19 lines can be asked at any time. The first search after a change
     * of board size takes a second or two longer: the engine prepares itself for the new size
     * ([state] stays Ready through that). A search that is running then starts over; its results
     * begin again with few playouts.
     *
     * The flow fails with [EngineException] if the engine is not ready or stops unexpectedly.
     */
    fun analyze(request: AnalysisRequest): Flow<AnalysisResult>

    /** Stops any search, unloads the network and frees its memory. */
    suspend fun stop()

    /** The engine's most recent log lines, oldest first. For a diagnostics view. */
    fun recentLog(): List<String>
}

/**
 * The engine could not do what was asked. [failure] says what went wrong; [detail] is the engine's
 * own technical text (English, may be empty), for logs and diagnostics.
 */
class EngineException(val failure: EngineFailure, val detail: String = "") :
    Exception(if (detail.isEmpty()) failure.name else failure.name + ": " + detail)
