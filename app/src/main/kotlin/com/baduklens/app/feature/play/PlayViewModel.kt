package com.baduklens.app.feature.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.EngineController
import com.baduklens.app.data.GameStore
import com.baduklens.app.data.SettingsRepository
import com.baduklens.app.data.play.MistakeBook
import com.baduklens.app.data.play.TeachingGameStore
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Opponent
import com.baduklens.core.play.TeachingGame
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
 * The logic of the play screen: a teaching game against the engine. It watches the saved game,
 * lets the engine work on it (see [GameThinker]) and turns it all into one [PlayUiState].
 * The engine only works while the screen is visible; the game itself is kept in [games].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModel(
    private val engine: AnalysisEngine,
    private val engineController: EngineController,
    settings: SettingsRepository,
    private val games: TeachingGameStore,
    book: MistakeBook,
    /** The board of the analysis screen: a mistake is put there to be studied. */
    private val analysisBoard: GameStore,
    private val now: () -> Long,
) : ViewModel() {

    /** State that exists only on this screen. */
    private data class Local(
        val wish: SetupWish? = null,
        /** The learner asked for a new game after a finished one. */
        val choosing: Boolean = false,
        val notice: PlayNotice? = null,
        /** Counts the learner's "try again" after a search failed. */
        val attempt: Int = 0,
    )

    private val local = MutableStateFlow(Local())
    private val thinker = GameThinker(engine, games, book)

    /** The engine's work for the game: one piece per [Work]. New work stops the search that is running. */
    private val thinking: Flow<Pair<Work?, Thinking>> =
        combine(games.saved, settings.settings, engine.state, local.map { it.attempt }.distinctUntilChanged()) { saved, settings, engineState, attempt ->
            val game = saved?.game
            val model = (engineState as? EngineState.Ready)?.model
            if (game == null || model == null) {
                null
            } else {
                Work(game.id, game.setup, game.record, game.ending, GameSearch.visits(settings.maxVisits ?: model.recommendedVisits), attempt)
            }
        }
            .distinctUntilChanged()
            .transformLatest<Work?, Pair<Work?, Thinking>> { work ->
                if (work == null) emit(null to Thinking.Quiet) else emitAll(thinker.work(work).map { work to it })
            }

    val state: StateFlow<PlayUiState> =
        combine(games.saved, thinking, local, settings.settings, engine.state) { saved, (work, thinking), local, settings, engineState ->
            // What the engine reports belongs to one state of one game. Never show it together with another.
            val fits = saved?.game?.let { work?.fits(it) } == true
            PlayUi.of(
                saved = saved,
                thinking = if (fits) thinking else Thinking.Quiet,
                wish = local.wish,
                choosing = local.choosing,
                notice = local.notice,
                settings = settings,
                engine = engineState,
                hasNetworks = engine.models.isNotEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), PlayUiState())

    // --- Setting up a game ---

    fun onSize(size: Int) = wish { it.copy(size = size) }

    fun onHandicap(handicap: Int) = wish { it.copy(handicap = handicap) }

    fun onColour(learner: Stone) = wish { it.copy(learner = learner) }

    fun onOpponent(opponent: Opponent) = wish { it.copy(opponent = opponent) }

    /** Changes the game the learner asks for, starting from the one on the setup page. */
    private fun wish(change: (SetupWish) -> SetupWish) {
        val shown = state.value.setup?.setup ?: return
        local.update { it.copy(wish = change(SetupWish(shown))) }
    }

    /** Starts the game that is on the setup page. It takes the place of the last game. */
    fun onStart() {
        val setup = state.value.setup?.setup ?: return
        games.set(TeachingGame.start(setup, now()))
        local.update { it.copy(wish = null, choosing = false) }
    }

    /** After a game: back to the setup page, for the next one. */
    fun onNewGame() = local.update { it.copy(wish = null, choosing = true) }

    // --- Playing ---

    /** A tap on the board: the learner's move. */
    fun onBoardTap(point: Point) {
        val game = games.saved.value?.game?.takeIf { it.learnerToMove } ?: return
        val next = game.play(point)
        if (next == null) local.update { it.copy(notice = PlayNotice.NOT_ALLOWED) } else games.set(next)
    }

    fun onPass() = games.update { if (it.learnerToMove) it.pass() else it }

    /** Takes back the learner's last move, with the engine's answer. Also while the engine is still thinking about it. */
    fun onUndo() = games.update { if (it.canUndo) it.undo() else it }

    /** The learner gives up the game. */
    fun onResign() = games.update { it.resign(it.learner) }

    /** Asks the engine again after a search of the game failed. */
    fun onRetry() = local.update { it.copy(attempt = it.attempt + 1) }

    /** Starts the engine again after it failed. */
    fun onRetryEngine() = engineController.retry()

    fun onNoticeShown() = local.update { it.copy(notice = null) }

    // --- After the game ---

    /** Puts the position in which the learner made move [moveNumber] on the analysis board, to study it there. */
    fun onStudy(moveNumber: Int) {
        val game = games.saved.value?.game ?: return
        if (moveNumber in 1..game.record.moves.size) analysisBoard.set(game.recordAt(moveNumber - 1))
    }

    companion object {
        private const val STOP_AFTER_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                PlayViewModel(
                    engine = container.engine,
                    engineController = container.engineController,
                    settings = container.settings,
                    games = container.teachingGame,
                    book = container.mistakes,
                    analysisBoard = container.gameStore,
                    now = container.now,
                )
            }
        }
    }
}
