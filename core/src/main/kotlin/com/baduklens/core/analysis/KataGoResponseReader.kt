package com.baduklens.core.analysis

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Sorts one line from the engine into the kind of message it is. The kinds, by the field that marks them:
 *
 *     {"error": "...", "field": "...", "id": "..."}            the engine rejected a request
 *     {"warning": "...", "field": "...", "id": "..."}          accepted, with a complaint
 *     {"action": "query_version", "version": "1.18.2", ...}    answer to a version request
 *     {"action": "terminate", ...}                             any other action, confirmed
 *     {"id": "q1", "isDuringSearch": false, "moveInfos": ...}  analysis results (see AnalysisResultReader)
 */
internal object KataGoResponseReader {

    const val ACTION_VERSION = "query_version"

    fun read(line: String, requestOf: (id: String) -> AnalysisRequest?): KataGoMessage {
        val json = parse(line) ?: return KataGoMessage.Unknown(null, line)
        val id = json.textOrNull("id")
        val field = json.textOrNull("field")

        json.textOrNull("error")?.let { return KataGoMessage.Error(id, field, it) }
        json.textOrNull("warning")?.let { return KataGoMessage.Warning(id, field, it) }
        json.textOrNull("action")?.let { return actionMessage(id, it, json) }

        val isAnalysis = "isDuringSearch" in json || "moveInfos" in json
        if (!isAnalysis || id == null) return KataGoMessage.Unknown(id, line)
        if (json.booleanOrNull("noResults") == true) return KataGoMessage.Analysis(id, result = null)

        val request = requestOf(id) ?: return KataGoMessage.Unknown(id, line)
        val result = AnalysisResultReader.read(json, request) ?: return KataGoMessage.Unknown(id, line)
        return KataGoMessage.Analysis(id, result)
    }

    private fun actionMessage(id: String?, action: String, json: JsonObject): KataGoMessage {
        val version = json.textOrNull("version")
        return if (action == ACTION_VERSION && version != null) {
            KataGoMessage.Version(id, version, json.textOrNull("git_hash"))
        } else {
            KataGoMessage.ActionDone(id, action)
        }
    }

    /** The line as a JSON object; `null` if it is not one. */
    private fun parse(line: String): JsonObject? =
        try {
            Json.parseToJsonElement(line) as? JsonObject
        } catch (e: IllegalArgumentException) { // what the JSON library throws for malformed text
            null
        }
}
