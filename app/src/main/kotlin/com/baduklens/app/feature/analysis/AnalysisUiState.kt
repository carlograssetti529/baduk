package com.baduklens.app.feature.analysis

import com.baduklens.app.data.AppSettings
import com.baduklens.app.feature.analysis.explain.ExplanationBuilder
import com.baduklens.app.feature.analysis.explain.MoveExplanation
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Position
import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineState

/** What the engine is doing with the position on the board. */
sealed interface SearchState {
    /** Nothing to search: the engine is not ready, the board is empty, or the board is being edited. */
    data object Idle : SearchState

    /** Searching. [result] is the newest report; `null` until the first one arrives. */
    data class Running(val result: AnalysisResult?, val maxVisits: Int) : SearchState

    data class Finished(val result: AnalysisResult, val maxVisits: Int) : SearchState

    /**
     * The search ended without an answer. [failure] says why, if the engine said so;
     * [detail] is the engine's own technical text (English, may be empty).
     */
    data class Failed(val failure: EngineFailure?, val detail: String = "") : SearchState
}

/** What a tap on the board does while the board is being edited. */
enum class EditTool { BLACK, WHITE, ERASE }

/** A short message to show once. */
enum class Notice { ILLEGAL_MOVE }

/** Everything the analysis screen shows. Built by [AnalysisViewModel]. */
data class AnalysisUiState(
    val record: GameRecord,
    val settings: AppSettings = AppSettings(),
    val engine: EngineState = EngineState.Stopped,
    /** `false` if the APK was built without any neural network. */
    val hasNetworks: Boolean = true,
    val search: SearchState = SearchState.Idle,
    /** The tool in use while editing; `null` when not editing. */
    val editTool: EditTool? = null,
    /** Index (into [candidates]) of the move whose expected continuation is shown on the board. */
    val previewed: Int? = null,
    val notice: Notice? = null,
    /**
     * While a move is previewed: the engine's search of "what if the opponent moves there first?"
     * (see `explain/OpponentFirst.kt`). Idle at all other times.
     */
    val otherwise: SearchState = SearchState.Idle,
) {
    val position: Position get() = record.current
    val isEditing: Boolean get() = editTool != null

    /** The newest answer of the engine for this position, if there is one. */
    val result: AnalysisResult? = when (search) {
        is SearchState.Running -> search.result
        is SearchState.Finished -> search.result
        else -> null
    }

    /** The moves to offer, best first. */
    val candidates: List<CandidateMove> = result?.let { Candidates.from(it, settings.suggestionCount) }.orEmpty()

    /** Why the previewed move is good, with pictures; `null` while no move is previewed. */
    internal val explanation: MoveExplanation? by lazy {
        previewed?.let { ExplanationBuilder.build(position, candidates, it, otherwise) }
    }
}
