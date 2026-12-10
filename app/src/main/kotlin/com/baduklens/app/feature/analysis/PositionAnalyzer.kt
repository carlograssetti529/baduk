package com.baduklens.app.feature.analysis

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Everything that decides what a search looks for. A new key means a new search. */
internal data class SearchKey(
    val record: GameRecord,
    val game: GameSettings,
    val maxVisits: Int,
    val withOwnership: Boolean,
    /** `false` while there is nothing to do: the engine is not ready, or the board is being edited. */
    val active: Boolean,
    /** Also ask who will own each point after every candidate move. The explanations need it. */
    val withMoveOwnership: Boolean = false,
    /** When set, the first move is chosen among these only (`null` = pass). See `explain/OpponentFirst.kt`. */
    val firstMoveAmong: List<Point?>? = null,
)

/** Runs one search of the engine and reports how it goes. */
internal class PositionAnalyzer(private val engine: AnalysisEngine) {

    /** How many moves of each expected continuation the engine reports. */
    private val variationLength = 12

    /** Searches the position of [key]. The flow ends when the search is over; cancelling it stops the search. */
    fun search(key: SearchKey): Flow<SearchState> = flow {
        if (!key.active || key.record.current.board.isEmpty) {
            emit(SearchState.Idle)
            return@flow
        }
        emit(SearchState.Running(result = null, maxVisits = key.maxVisits))
        var newest: AnalysisResult? = null
        try {
            engine.analyze(requestFor(key)).collect { result ->
                newest = result
                emit(if (result.isFinal) SearchState.Finished(result, key.maxVisits) else SearchState.Running(result, key.maxVisits))
            }
        } catch (e: EngineException) {
            emit(SearchState.Failed(e.failure, e.detail))
            return@flow
        }
        // The engine may end a search without a last report; then the newest one is the answer.
        val last = newest
        if (last == null) emit(SearchState.Failed(failure = null)) else if (!last.isFinal) emit(SearchState.Finished(last, key.maxVisits))
    }

    private fun requestFor(key: SearchKey) = AnalysisRequest(
        position = key.record.current,
        settings = key.game,
        maxVisits = key.maxVisits,
        includeOwnership = key.withOwnership,
        maxVariationLength = variationLength,
        history = key.record.history(),
        includeMoveOwnership = key.withMoveOwnership,
        firstMoveAmong = key.firstMoveAmong,
    )
}
