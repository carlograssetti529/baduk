package com.baduklens.engine.internal

import android.content.Context
import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineModel
import com.baduklens.engine.EngineOptions
import com.baduklens.engine.EngineState
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * [AnalysisEngine] backed by KataGo running inside the app.
 *
 * Starting and stopping happen one at a time ([lifecycle]). The engine can also end by itself
 * (it crashed, or its files are damaged); [onSessionStopped] turns that into [EngineState.Failed].
 */
internal class KataGoEngine(context: Context) : AnalysisEngine {

    private val directory = File(context.filesDir, "katago")
    private val installer = ModelInstaller(context.assets, File(directory, "models"))
    private val log = LogBuffer()

    private val _state = MutableStateFlow<EngineState>(EngineState.Stopped)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    override val models: List<EngineModel> = ModelCatalog.read(context.assets)

    /** Lets only one start or stop run at a time. */
    private val lifecycle = Mutex()

    /** Guards [session] and the step to Ready or Failed, which two threads can attempt at once. */
    private val sessionLock = Any()
    private var session: EngineSession? = null
    private var loaded: Pair<EngineModel, EngineOptions>? = null

    override suspend fun start(model: EngineModel, options: EngineOptions) = lifecycle.withLock {
        if (_state.value is EngineState.Ready && loaded == model to options) return@withLock
        try {
            val version = withContext(Dispatchers.IO) {
                _state.value = EngineState.Starting(model, firstStage(model))
                stopSession()
                startSession(model, options)
            }
            becomeReady(model, options, version)
        } catch (e: CancellationException) {
            withContext(NonCancellable) { stopSession() }
            _state.value = EngineState.Stopped
            throw e
        } catch (e: IOException) {
            fail(EngineFailure.FILES, e.message.orEmpty())
        } catch (e: EngineException) {
            // Whatever ended it (it refused to start, or it stopped while loading): the engine did not start.
            fail(EngineFailure.START, e.detail)
        } catch (e: LinkageError) {
            fail(EngineFailure.NATIVE_LIBRARY, e.message.orEmpty())
        }
    }

    override fun analyze(request: AnalysisRequest): Flow<AnalysisResult> = flow {
        val current = synchronized(sessionLock) { session.takeIf { _state.value is EngineState.Ready } }
            ?: throw EngineException(EngineFailure.NOT_RUNNING)
        emitAll(current.analyze(request))
    }

    override suspend fun stop() = lifecycle.withLock {
        stopSession()
        _state.value = EngineState.Stopped
    }

    override fun recentLog(): List<String> = log.snapshot()

    /** Unpacks the network if needed, starts KataGo and waits until it is ready. Returns KataGo's version. */
    private suspend fun startSession(model: EngineModel, options: EngineOptions): String {
        val modelFile = installer.install(model)
        val configFile = EngineConfigFile.write(directory, options)

        _state.value = EngineState.Starting(model, EngineState.Starting.Stage.LOADING_NETWORK)
        val newSession = EngineSession(log, ::onSessionStopped)
        synchronized(sessionLock) { session = newSession }
        newSession.start(configFile, modelFile)
        return newSession.awaitReady()
    }

    /** The network has to be copied out of the APK only the first time it is used. */
    private fun firstStage(model: EngineModel): EngineState.Starting.Stage =
        if (installer.isInstalled(model)) EngineState.Starting.Stage.LOADING_NETWORK
        else EngineState.Starting.Stage.UNPACKING_NETWORK

    private fun becomeReady(model: EngineModel, options: EngineOptions, version: String) {
        synchronized(sessionLock) {
            // If the engine ended in the meantime, onSessionStopped has already reported the failure.
            if (session == null) return
            loaded = model to options
            _state.value = EngineState.Ready(model, version)
        }
    }

    private suspend fun fail(failure: EngineFailure, detail: String) {
        stopSession()
        log.add("app: the engine failed ($failure) $detail".trim())
        _state.value = EngineState.Failed(failure, detail)
    }

    /** Stops the running engine, if any, and waits until it has ended. */
    private suspend fun stopSession() {
        val old = synchronized(sessionLock) {
            loaded = null
            session.also { session = null }
        } ?: return
        withContext(Dispatchers.IO) { old.stopAndWait() }
    }

    /** Called by a session when its engine has ended. Only an engine nobody asked to stop is a failure. */
    private fun onSessionStopped(stopped: EngineSession, detail: String) {
        synchronized(sessionLock) {
            if (session !== stopped) return
            session = null
            loaded = null
            log.add("app: the engine stopped by itself. $detail".trim())
            _state.value = EngineState.Failed(EngineFailure.STOPPED, detail)
        }
    }
}
