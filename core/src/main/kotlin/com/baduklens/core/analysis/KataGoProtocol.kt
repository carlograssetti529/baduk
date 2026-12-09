package com.baduklens.core.analysis

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The text protocol of KataGo's analysis engine: one JSON object per line in each direction.
 * Reference: engine/third_party/KataGo/docs/Analysis_Engine.md
 *
 * The engine must be configured with `reportAnalysisWinratesAs = BLACK`
 * (the engine module's config writer does that), because [AnalysisResult] promises Black's point of view.
 *
 * The work is done in `KataGoRequestWriter` (requests) and `KataGoResponseReader` (answers).
 */
object KataGoProtocol {

    /** The request line that asks the engine to analyse [request]. Answers carry the same [id]. */
    fun analyzeRequest(id: String, request: AnalysisRequest): String = KataGoRequestWriter.analyze(id, request)

    /** The request line that stops the running analysis [targetId]. */
    fun terminateRequest(id: String, targetId: String): String =
        buildJsonObject {
            put("id", id)
            put("action", "terminate")
            put("terminateId", targetId)
        }.toString()

    /** The request line that asks for the engine's version. Its answer shows that the engine is ready. */
    fun versionRequest(id: String): String = actionRequest(id, KataGoResponseReader.ACTION_VERSION)

    /** The request line that empties the engine's cache of evaluated positions. */
    fun clearCacheRequest(id: String): String = actionRequest(id, "clear_cache")

    /**
     * Understands one response line.
     *
     * [requestOf] returns the request that was sent with a given id (or `null` if unknown); it is needed
     * to turn the engine's text coordinates back into points. Never throws: a line that cannot be
     * understood becomes [KataGoMessage.Unknown].
     */
    fun parseResponse(line: String, requestOf: (id: String) -> AnalysisRequest?): KataGoMessage =
        KataGoResponseReader.read(line, requestOf)

    private fun actionRequest(id: String, action: String): String =
        buildJsonObject {
            put("id", id)
            put("action", action)
        }.toString()
}
