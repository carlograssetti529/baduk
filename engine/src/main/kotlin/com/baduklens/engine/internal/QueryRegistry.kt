package com.baduklens.engine.internal

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.engine.EngineException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel

/** A search that was sent to the engine. Its results arrive on [results]; the channel closes when it is over. */
internal class OpenQuery(val id: String, val results: ReceiveChannel<AnalysisResult>)

/**
 * Remembers the searches the engine is working on, so that every answer line finds its way to the
 * code that asked. Safe to use from several threads.
 *
 * The life of a search: [open] -> results through [deliver] -> the last one closes it.
 * A search nobody waits for any more is [abandon]ed; it stays known until the engine's last answer,
 * so that this answer can still be read (and is then thrown away).
 */
internal class QueryRegistry {

    private class Entry(val request: AnalysisRequest, val results: Channel<AnalysisResult>) {
        var abandoned = false
    }

    private val entries = HashMap<String, Entry>()
    private var lastNumber = 0
    private var failure: EngineException? = null

    /**
     * Registers a new search and gives it an id.
     * @throws EngineException if the engine has already stopped (see [failAll]).
     */
    @Synchronized
    fun open(request: AnalysisRequest): OpenQuery {
        failure?.let { throw it }
        val id = "q${++lastNumber}"
        // Only the newest report matters, so a slow reader skips the ones in between.
        val results = Channel<AnalysisResult>(Channel.CONFLATED)
        entries[id] = Entry(request, results)
        return OpenQuery(id, results)
    }

    @Synchronized
    fun requestOf(id: String): AnalysisRequest? = entries[id]?.request

    /** A result for search [id] arrived. A final result, or `null` ("stopped without a result"), ends the search. */
    @Synchronized
    fun deliver(id: String, result: AnalysisResult?) {
        val entry = entries[id] ?: return
        if (result != null && !entry.abandoned) entry.results.trySend(result)
        if (result == null || result.isFinal) {
            entries.remove(id)
            entry.results.close()
        }
    }

    /** The engine rejected search [id]. */
    @Synchronized
    fun fail(id: String, error: EngineException) {
        entries.remove(id)?.results?.close(error)
    }

    /**
     * Nobody waits for search [id] any more.
     * Returns `true` if the search is still running - the caller should then tell the engine to stop it.
     */
    @Synchronized
    fun abandon(id: String): Boolean {
        val entry = entries[id] ?: return false
        entry.abandoned = true
        return true
    }

    /** The engine has stopped: every search fails with [error], and so does every later [open]. */
    @Synchronized
    fun failAll(error: EngineException) {
        failure = error
        entries.values.forEach { it.results.close(error) }
        entries.clear()
    }
}
