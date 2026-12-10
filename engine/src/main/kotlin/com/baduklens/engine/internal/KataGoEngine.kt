package com.baduklens.engine.internal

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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
 *
 * KataGo runs for one board size. When a search needs another one it is started again first
 * ([sessionFor], and [BoardFit] for the rule). The state stays Ready through that: nobody has to
 * know, the search just waits a little longer.
 */
internal class KataGoEngine(
    private val directory: File,
    override val models: List<EngineModel>,
    private val networks: NetworkFiles,
    /** The native side. Only asked for at a start, so that a library that does not load is a failed start. */
    private val native: () -> NativeEngine,
) : AnalysisEngine {

    private val log = LogBuffer()

    private val _state = MutableStateFlow<EngineState>(EngineState.Stopped)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    /** Lets only one start, stop or change of board run at a time. */
    private val lifecycle = Mutex()

    /** Guards the three below and the step to Ready or Failed, which two threads can attempt at once. */
    private val sessionLock = Any()
    private var session: EngineSession? = null
    private var loaded: Pair<EngineModel, EngineOptions>? = null

    /** One entry for every search somebody is waiting for. */
    private val searching = HashSet<Any>()

    override suspend fun start(model: EngineModel, options: EngineOptions) = lifecycle.withLock {
        if (_state.value is EngineState.Ready && loaded == model to options) return@withLock
        try {
            restart(model, options)
        } catch (e: CancellationException) {
            withContext(NonCancellable) { stopSession() }
            _state.value = EngineState.Stopped
            throw e
        }
    }

    override fun analyze(request: AnalysisRequest): Flow<AnalysisResult> = flow {
        val search = Any()
        try {
            do {
                val current = sessionFor(request, search)
                // Whoever asked may have gone away while the engine was started again: then nothing is sent.
                currentCoroutineContext().ensureActive()
                var startedAgain = false
                emitAll(
                    current.analyze(request).catch { e ->
                        // KataGo was started again for another board in the middle of this search: ask the new one.
                        if (e !is EngineException || !current.replaced || e.failure == EngineFailure.REQUEST) throw e
                        startedAgain = true
                    },
                )
            } while (startedAgain)
        } finally {
            synchronized(sessionLock) { searching.remove(search) }
        }
    }

    override suspend fun stop() = lifecycle.withLock {
        stopSession()
        _state.value = EngineState.Stopped
    }

    override fun recentLog(): List<String> = log.snapshot()

    /**
     * The running engine for [request]. From here on [search] counts as a running search.
     * If KataGo runs for another board than it should, it is started again for the right one first.
     */
    private suspend fun sessionFor(request: AnalysisRequest, search: Any): EngineSession = lifecycle.withLock {
        val now = synchronized(sessionLock) {
            val running = session.takeIf { _state.value is EngineState.Ready } ?: throw notRunning()
            val (model, options) = loaded ?: throw notRunning()
            val othersSearching = searching.any { it !== search }
            searching.add(search)
            Running(running, model, options, BoardFit.wanted(running.boardSize, request.position.board.size, othersSearching))
        }
        if (now.wanted == now.session.boardSize) return@withLock now.session
        log.add("app: starting the engine again for a board of ${now.wanted} lines (it ran for ${now.session.boardSize})")
        // Whoever asked may go away in the meantime; the engine must not be left half started for that.
        withContext(NonCancellable) { restart(now.model, now.options, anotherBoard = now.wanted) }
        synchronized(sessionLock) { session } ?: throw notRunning()
    }

    /** What [sessionFor] finds: the running engine, what it was started with, and the board size it should run for. */
    private class Running(val session: EngineSession, val model: EngineModel, val options: EngineOptions, val wanted: Int)

    /** Why a search cannot run: the failure the state shows, or simply "no engine". */
    private fun notRunning(): EngineException =
        (_state.value as? EngineState.Failed)?.let { EngineException(it.failure, it.detail) }
            ?: EngineException(EngineFailure.NOT_RUNNING)

    /**
     * Stops KataGo if it runs and starts it with [model]. Ends in Ready or Failed.
     * [anotherBoard]: the start is only a change of board size and stays out of the state;
     * without it the engine starts for the board of its last start.
     */
    private suspend fun restart(model: EngineModel, options: EngineOptions, anotherBoard: Int? = null) {
        val quiet = anotherBoard != null
        try {
            val version = withContext(Dispatchers.IO) {
                if (!quiet) _state.value = EngineState.Starting(model, firstStage(model))
                stopSession(forAnotherBoard = quiet)
                val boardSize = anotherBoard ?: BoardFit.atStart(EngineConfigFile.lastBoardSize(directory))
                startSession(model, options, boardSize, quiet)
            }
            becomeReady(model, options, version)
        } catch (e: IOException) {
            fail(EngineFailure.FILES, e.message.orEmpty())
        } catch (e: EngineException) {
            // Whatever ended it (it refused to start, or it stopped while loading): the engine did not start.
            fail(EngineFailure.START, e.detail)
        } catch (e: LinkageError) {
            fail(EngineFailure.NATIVE_LIBRARY, e.message.orEmpty())
        }
    }

    /** Unpacks the network if needed, starts KataGo and waits until it is ready. Returns KataGo's version. */
    private suspend fun startSession(model: EngineModel, options: EngineOptions, boardSize: Int, quiet: Boolean): String {
        val modelFile = networks.install(model)
        val configFile = EngineConfigFile.write(directory, options, boardSize)

        if (!quiet) _state.value = EngineState.Starting(model, EngineState.Starting.Stage.LOADING_NETWORK)
        val newSession = EngineSession(native(), log, boardSize, ::onSessionStopped)
        synchronized(sessionLock) { session = newSession }
        newSession.start(configFile, modelFile)
        return newSession.awaitReady()
    }

    /** The network has to be copied out of the APK only the first time it is used. */
    private fun firstStage(model: EngineModel): EngineState.Starting.Stage =
        if (networks.isInstalled(model)) EngineState.Starting.Stage.LOADING_NETWORK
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
    private suspend fun stopSession(forAnotherBoard: Boolean = false) {
        val old = synchronized(sessionLock) {
            loaded = null
            session.also { session = null }
        } ?: return
        withContext(Dispatchers.IO) { old.stopAndWait(forAnotherBoard) }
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
