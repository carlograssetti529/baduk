package com.baduklens.app.feature.play

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineModel
import com.baduklens.engine.EngineOptions
import com.baduklens.engine.EngineState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** A move a search of the [FakeEngine] finds: its name as players write it ("C3"; `null` is a pass), and Black's lead after it. */
internal data class Found(val move: String?, val blackLead: Double, val prior: Double = 0.2)

/**
 * An engine that answers from a book instead of thinking. A search takes two steps of [STEP_MS]:
 * after the first it reports half of its playouts, after the second it is finished.
 */
internal class FakeEngine : AnalysisEngine {

    override val state = MutableStateFlow<EngineState>(EngineState.Ready(MODEL, version = "test"))
    override val models: List<EngineModel> = listOf(MODEL)

    /**
     * What a search finds in the position after so many moves of the game, the first choice first.
     * In a position that is not in the book the engine passes, and the game is even.
     */
    val book = mutableMapOf<Int, List<Found>>()

    /**
     * What a search finds on the board after exactly these moves, whatever [book] says for their
     * number. For a board the game did not pass through: the review tries the engine's move
     * instead of the learner's.
     */
    val bookAfter = mutableMapOf<List<Point?>, List<Found>>()

    /** Every search that was asked for, in order. */
    val asked = mutableListOf<AnalysisRequest>()

    /** While this is set, every search fails with it. */
    var failure: EngineException? = null

    /** While this is `true`, a search ends without a report. */
    var silent = false

    /** How many times the position after [moves] moves was searched. */
    fun searchesOf(moves: Int): Int = asked.count { it.history?.moves?.size == moves }

    override fun analyze(request: AnalysisRequest): Flow<AnalysisResult> = flow {
        asked += request
        failure?.let { throw it }
        if (silent) return@flow
        val moves = request.history?.moves.orEmpty()
        val found = bookAfter[moves] ?: book[moves.size] ?: listOf(Found(null, 0.0))
        delay(STEP_MS)
        emit(report(request, found, visits = request.maxVisits / 2, isFinal = false))
        delay(STEP_MS)
        emit(report(request, found, visits = request.maxVisits, isFinal = true))
    }

    private fun report(request: AnalysisRequest, found: List<Found>, visits: Int, isFinal: Boolean): AnalysisResult {
        val size = request.position.size
        return AnalysisResult(
            boardSize = size,
            toPlay = request.position.toPlay,
            suggestions = found.mapIndexed { place, move ->
                MoveSuggestion(
                    move = move.move?.let { GtpCoordinates.parse(it, size) },
                    order = place,
                    visits = visits / found.size,
                    blackWinrate = 0.5,
                    blackScoreLead = move.blackLead,
                    prior = move.prior,
                    variation = emptyList(),
                )
            },
            blackWinrate = 0.5,
            blackScoreLead = found.first().blackLead,
            visits = visits,
            ownership = if (request.includeOwnership) List(size * size) { 0.5f } else null,
            isFinal = isFinal,
        )
    }

    override suspend fun start(model: EngineModel, options: EngineOptions) = Unit

    override suspend fun stop() = Unit

    override fun recentLog(): List<String> = emptyList()

    companion object {
        const val STEP_MS = 100L

        /** A whole search. */
        const val SEARCH_MS = 2 * STEP_MS

        /** A network that analyses with 60 playouts: a search of a game gets 20. */
        val MODEL = EngineModel("test", "Test", "", "test.bin.gz", sizeBytes = 1, recommendedVisits = 60)
    }
}
