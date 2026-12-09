package com.baduklens.app.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.AppSettings
import com.baduklens.app.data.EngineController
import com.baduklens.app.data.GameStore
import com.baduklens.app.data.SettingsRepository
import com.baduklens.app.feature.analysis.explain.OpponentFirst
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

/**
 * The logic of the analysis screen: it watches the position, the settings and the engine,
 * runs a search whenever one of them changes, and turns it all into one [AnalysisUiState].
 * The search only runs while the screen is visible.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalysisViewModel(
    private val engine: AnalysisEngine,
    private val engineController: EngineController,
    settings: SettingsRepository,
    private val gameStore: GameStore,
) : ViewModel() {

    /** State that exists only on this screen. [preview] and [deeper] belong to one position each. */
    private data class Local(
        val editTool: EditTool? = null,
        val preview: Pair<GameRecord, Int>? = null,
        val deeper: Pair<GameRecord, Int>? = null,
        val notice: Notice? = null,
    )

    private val local = MutableStateFlow(Local())
    private val analyzer = PositionAnalyzer(engine)

    /** One search per [SearchKey]; a new key cancels the running search and starts the next. */
    private val searches =
        combine(gameStore.record, settings.settings, engine.state, local) { record, settings, engineState, local ->
            SearchKey(
                record = record,
                game = settings.gameSettings,
                maxVisits = local.deeper?.takeIf { it.first == record }?.second ?: usualVisits(settings, engineState),
                withOwnership = settings.showOwnership,
                active = engineState is EngineState.Ready && local.editTool == null,
                withMoveOwnership = true,
            )
        }
            .distinctUntilChanged()
            .transformLatest { key -> emitAll(analyzer.search(key).map { key to it }) }

    /** The screen's state without the comparison search of an explanation, which depends on it. */
    private val base: StateFlow<AnalysisUiState> =
        combine(searches, settings.settings, engine.state, local) { (key, search), settings, engineState, local ->
            AnalysisUiState(
                record = key.record,
                settings = settings,
                engine = engineState,
                hasNetworks = engine.models.isNotEmpty(),
                search = search,
                editTool = local.editTool,
                previewed = local.preview?.takeIf { it.first == key.record }?.second,
                notice = local.notice,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), AnalysisUiState(gameStore.record.value))

    /**
     * While a suggested move is explained: the search of "what if the opponent moves there first?".
     * It starts when the main search is done, and stops as soon as the question changes.
     */
    private val comparisons: Flow<Pair<SearchKey?, SearchState>> =
        base.map { OpponentFirst.keyFor(it) }
            .distinctUntilChanged()
            .transformLatest<SearchKey?, Pair<SearchKey?, SearchState>> { key ->
                if (key == null) emit(null to SearchState.Idle) else emitAll(analyzer.search(key).map { key to it })
            }

    val state: StateFlow<AnalysisUiState> =
        combine(base, comparisons) { ui, (key, comparison) ->
            // A comparison belongs to one move of one position. Never show it together with another.
            if (key != null && key == OpponentFirst.keyFor(ui)) ui.copy(otherwise = comparison) else ui
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), base.value)

    /** A tap on the board: a move in normal use, a stone placed or removed while editing. */
    fun onBoardTap(point: Point) {
        val record = gameStore.record.value
        val tool = local.value.editTool
        if (tool != null) {
            gameStore.set(GameRecord.startingFrom(BoardEditor.apply(record.current, point, tool)))
            return
        }
        val next = record.play(point)
        if (next == null) local.update { it.copy(notice = Notice.ILLEGAL_MOVE) } else gameStore.set(next)
    }

    fun onUndo() = gameStore.set(gameStore.record.value.undo())

    fun onPass() = gameStore.set(gameStore.record.value.pass())

    /** Gives the move to the other player (the photo does not tell whose turn it is). */
    fun onSwitchPlayer() {
        val current = gameStore.record.value.current
        gameStore.set(GameRecord.startingFrom(Position(current.board, current.toPlay.opponent)))
    }

    /** Starts editing with [tool], or ends it with `null`. */
    fun onEditTool(tool: EditTool?) = local.update { it.copy(editTool = tool) }

    /** Replaces the game with an empty board of [size] lines. */
    fun onClearBoard(size: Int) = gameStore.set(GameRecord.startingFrom(Position.empty(size)))

    /** Searches the same position again with four times the playouts. */
    fun onThinkDeeper() {
        val finished = state.value.search as? SearchState.Finished ?: return
        val visits = (finished.maxVisits * DEEPER_FACTOR).coerceAtMost(MAX_VISITS)
        local.update { it.copy(deeper = state.value.record to visits) }
    }

    /** Explains a suggested move and shows its expected continuation on the board, or hides both again. */
    fun onCandidateTap(index: Int) {
        val record = state.value.record
        local.update { it.copy(preview = (record to index).takeIf { new -> new != it.preview }) }
    }

    fun onPlayCandidate(index: Int) {
        val candidate = state.value.candidates.getOrNull(index) ?: return
        val record = gameStore.record.value
        val next = if (candidate.move == null) record.pass() else record.play(candidate.move)
        if (next != null) gameStore.set(next)
    }

    fun onRetryEngine() = engineController.retry()

    fun onNoticeShown() = local.update { it.copy(notice = null) }

    private fun usualVisits(settings: AppSettings, engineState: EngineState): Int =
        settings.maxVisits ?: (engineState as? EngineState.Ready)?.model?.recommendedVisits ?: FALLBACK_VISITS

    companion object {
        private const val STOP_AFTER_MS = 5_000L
        private const val DEEPER_FACTOR = 4
        private const val MAX_VISITS = 20_000
        private const val FALLBACK_VISITS = 100

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                AnalysisViewModel(container.engine, container.engineController, container.settings, container.gameStore)
            }
        }
    }
}
