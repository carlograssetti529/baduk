package com.baduklens.core.analysis

/** One line that the engine sent back. Produced by [KataGoProtocol.parseResponse]. */
sealed interface KataGoMessage {
    /** The id of the request this line answers, when the engine reported one. */
    val id: String?

    /**
     * Search results for the analysis request [id].
     * [result] is `null` when the search was stopped before it produced anything ("noResults").
     */
    data class Analysis(override val id: String, val result: AnalysisResult?) : KataGoMessage

    /** Answer to a version request. */
    data class Version(override val id: String?, val version: String, val gitHash: String?) : KataGoMessage

    /** The engine confirms an action such as "terminate" or "clear_cache". */
    data class ActionDone(override val id: String?, val action: String) : KataGoMessage

    /** The engine rejected a request. [field] names the faulty part of the request when known. */
    data class Error(override val id: String?, val field: String?, val message: String) : KataGoMessage

    /** The engine accepted a request but complains about part of it. */
    data class Warning(override val id: String?, val field: String?, val message: String) : KataGoMessage

    /** A line this app does not understand. Kept so it can be logged. */
    data class Unknown(override val id: String?, val line: String) : KataGoMessage
}
