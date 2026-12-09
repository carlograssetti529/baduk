package com.baduklens.engine.internal

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.KataGoMessage
import com.baduklens.core.analysis.KataGoProtocol
import com.baduklens.engine.EngineException
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * One run of the native engine, from start to stop.
 *
 * Two background threads read what the engine prints: its answers and its log. They end by themselves
 * when the engine stops. A new run must not start before both have ended (the native side reuses its
 * queues) - [stopAndWait] takes care of that.
 *
 * [onStopped] is called on a background thread when the engine has ended, for whatever reason.
 */
internal class EngineSession(
    private val log: LogBuffer,
    private val onStopped: (session: EngineSession, reason: String) -> Unit,
) {
    private val queries = QueryRegistry()
    private val version = CompletableDeferred<String>()
    private var readers: List<Thread> = emptyList()

    /**
     * Starts the engine with a config file and a network file. Blocking - call it on an IO thread.
     * @throws EngineException if the native engine refuses to start.
     */
    fun start(configFile: File, modelFile: File) {
        val started = KataGoNative.start(utf8(configFile.absolutePath), utf8(modelFile.absolutePath))
        if (!started) throw EngineException("The engine could not be started. ${nativeError()}".trim())
        readers = listOf(
            thread(name = "katago-answers", isDaemon = true) { readAnswers() },
            thread(name = "katago-log", isDaemon = true) { readLog() },
        )
        // The engine answers this as soon as the network is loaded: that is the "ready" signal.
        send(KataGoProtocol.versionRequest(VERSION_QUERY_ID))
    }

    /** Waits until the engine is ready and returns KataGo's version. Fails with [EngineException] if it stops first. */
    suspend fun awaitReady(): String = version.await()

    /** See `AnalysisEngine.analyze`. */
    fun analyze(request: AnalysisRequest): Flow<AnalysisResult> = flow {
        val query = queries.open(request)
        try {
            send(KataGoProtocol.analyzeRequest(query.id, request))
            for (result in query.results) emit(result)
        } finally {
            // Reached early when the collector goes away or sending failed: stop the search in the engine.
            if (queries.abandon(query.id)) {
                KataGoNative.send(utf8(KataGoProtocol.terminateRequest("stop-${query.id}", query.id)))
            }
        }
    }

    /** Stops the engine and waits until it has ended completely. Blocking - call it on an IO thread. */
    fun stopAndWait() {
        KataGoNative.requestStop()
        readers.forEach { it.join() }
    }

    private fun send(line: String) {
        if (!KataGoNative.send(utf8(line))) throw EngineException("The engine is not running")
    }

    private fun readAnswers() {
        while (true) {
            val bytes = KataGoNative.readResponse() ?: break
            handle(String(bytes, Charsets.UTF_8))
        }
        // No more answers: the engine has ended, either because it was asked to or because it failed.
        val reason = nativeError().ifEmpty { "The engine has stopped" }
        val error = EngineException(reason)
        queries.failAll(error)
        version.completeExceptionally(error)
        onStopped(this, reason)
    }

    private fun readLog() {
        while (true) {
            val bytes = KataGoNative.readLog() ?: break
            log.add(String(bytes, Charsets.UTF_8))
        }
    }

    private fun handle(line: String) {
        when (val message = KataGoProtocol.parseResponse(line, queries::requestOf)) {
            is KataGoMessage.Analysis -> queries.deliver(message.id, message.result)
            is KataGoMessage.Version -> version.complete(message.version)
            is KataGoMessage.ActionDone -> Unit
            is KataGoMessage.Warning -> log.add("app: engine warning for ${message.id}: ${message.message}")
            is KataGoMessage.Error -> {
                log.add("app: engine error for ${message.id} (${message.field}): ${message.message}")
                message.id?.let { queries.fail(it, EngineException(message.message)) }
            }
            is KataGoMessage.Unknown -> log.add("app: ignored engine output: ${line.take(MAX_LOGGED_LINE)}")
        }
    }

    private fun nativeError(): String = String(KataGoNative.lastError(), Charsets.UTF_8)

    private fun utf8(text: String): ByteArray = text.toByteArray(Charsets.UTF_8)

    private companion object {
        const val VERSION_QUERY_ID = "version"
        const val MAX_LOGGED_LINE = 200
    }
}
