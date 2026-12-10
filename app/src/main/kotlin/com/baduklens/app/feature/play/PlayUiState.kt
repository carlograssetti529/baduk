package com.baduklens.app.feature.play

import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.core.model.Board
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameSetup
import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineState

/** What the play screen shows. [PlayUi] builds it from the saved game and from what the engine is doing. */
data class PlayUiState(
    val stage: PlayStage = PlayStage.LOADING,
    val engine: EngineState = EngineState.Stopped,
    /** `false` if the APK was built without any neural network: there is nobody to play against. */
    val hasNetworks: Boolean = true,
    /** While a new game is set up. */
    val setup: SetupUi? = null,
    /** While a game is played. */
    val game: GameUi? = null,
    /** After a game. */
    val result: ResultUi? = null,
    val notice: PlayNotice? = null,
) {
    val engineReady: Boolean
        get() = engine is EngineState.Ready
}

enum class PlayStage {
    /** The phone is asked for the game of last time. */
    LOADING,
    SETUP,
    PLAYING,
    OVER,
}

/** A short message to show once. */
enum class PlayNotice { NOT_ALLOWED }

/** The game the learner is about to start. Every value of [setup] is in its range. */
data class SetupUi(
    val setup: GameSetup,
    val sizes: List<Int> = GameSetup.SIZES,
    /** The largest handicap on a board of the chosen size. */
    val maxHandicap: Int = GameSetup.maxHandicap(setup.size),
) {
    /** With a handicap the learner plays Black: there is nothing to choose. */
    val canChooseColour: Boolean
        get() = setup.handicap == 0
}

/** A game while it is played. */
data class GameUi(
    val board: Board,
    val decorations: BoardDecorations,
    val learner: Stone,
    /** The number of the move that is played next, counted from 1. */
    val moveNumber: Int,
    /** `false` while the engine chooses its move. */
    val yourTurn: Boolean,
    /** The engine has just passed: it thinks the game is over. */
    val enginePassed: Boolean,
    /** How far the engine is with its move, 0 to 1; `null` when it is not thinking. */
    val progress: Float?,
    val canUndo: Boolean,
    /** A search of the engine failed: the game waits. */
    val failure: SearchFailure? = null,
)

/** Why a search ended without an answer, if the engine said so, and its own technical text (English, may be empty). */
data class SearchFailure(val failure: EngineFailure?, val detail: String = "")

enum class Outcome {
    WON,
    LOST,
    DRAW,

    /** The game ended by passes, and the engine has not counted it yet. */
    COUNTING,
}

/** A finished game: who won, and what the learner can learn from it. */
data class ResultUi(
    val outcome: Outcome,
    /** By how many points; `null` after a resignation, and while the game is counted. */
    val margin: Double?,
    /** The game ended because one side gave up. */
    val resigned: Boolean,
    /** The final board. Once the game is counted, its areas are shaded in the colour of their owner. */
    val board: Board,
    val decorations: BoardDecorations,
    /** The engine has counted the board: [decorations] shows whose area is whose. */
    val counted: Boolean,
    val review: ReviewUi,
    val failure: SearchFailure? = null,
)

/** The review of the game: `done` once the engine has looked through the learner's moves. */
data class ReviewUi(val done: Boolean, val mistakes: List<MistakeUi> = emptyList())

/** One of the learner's biggest mistakes, as a small picture: their move crossed, the engine's move ringed. */
data class MistakeUi(
    /** The number of the learner's move in the game, counted from 1. */
    val moveNumber: Int,
    /** About how many points it lost. */
    val lost: Double,
    /** The learner passed: there is no cross in the picture. */
    val passed: Boolean,
    val board: Board,
    val decorations: BoardDecorations,
    val window: BoardWindow,
)
