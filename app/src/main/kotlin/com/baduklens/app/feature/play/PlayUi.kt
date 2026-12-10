package com.baduklens.app.feature.play

import com.baduklens.app.data.AppSettings
import com.baduklens.app.data.play.SavedGame
import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameEnding
import com.baduklens.core.play.GameReview
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.Mistake
import com.baduklens.core.play.Opponent
import com.baduklens.core.play.TeachingGame
import com.baduklens.engine.EngineState

/** The game the learner asks for on the setup page, as they tapped it. [PlayUi] puts every value into its range. */
internal data class SetupWish(val size: Int, val handicap: Int, val learner: Stone, val opponent: Opponent) {
    constructor(setup: GameSetup) : this(setup.size, setup.handicap, setup.learner, setup.opponent)
}

/** Puts the saved game, the engine's work and the learner's choices together into what the play screen shows. */
internal object PlayUi {

    /**
     * @param thinking what the engine is doing for the game as it is now.
     * @param wish the game the learner is choosing; `null` = one like the last game.
     * @param choosing the learner asked for a new game after a finished one.
     */
    fun of(
        saved: SavedGame?,
        thinking: Thinking,
        wish: SetupWish?,
        choosing: Boolean,
        notice: PlayNotice?,
        settings: AppSettings,
        engine: EngineState,
        hasNetworks: Boolean,
    ): PlayUiState {
        val base = PlayUiState(engine = engine, hasNetworks = hasNetworks, notice = notice)
        val game = (saved ?: return base).game
        return when {
            game == null || (game.isOver && choosing) ->
                base.copy(stage = PlayStage.SETUP, setup = setupOf(wish ?: game?.setup?.let(::SetupWish), settings))
            game.isOver -> base.copy(stage = PlayStage.OVER, result = resultOf(game, thinking, settings))
            else -> base.copy(stage = PlayStage.PLAYING, game = gameOf(game, thinking, settings))
        }
    }

    /** The learner's wish with every value in its range, and with the rules and komi of the settings. */
    private fun setupOf(wish: SetupWish?, settings: AppSettings): SetupUi {
        val asked = wish ?: SetupWish(GameSetup())
        return SetupUi(GameSetup.of(asked.size, asked.handicap, asked.learner, asked.opponent, settings.gameSettings))
    }

    private fun gameOf(game: TeachingGame, thinking: Thinking, settings: AppSettings) = GameUi(
        board = game.record.current.board,
        decorations = BoardDecorations(lastMove = game.record.lastMove, showCoordinates = settings.showCoordinates),
        learner = game.learner,
        moveNumber = game.record.moves.size + 1,
        yourTurn = game.learnerToMove,
        enginePassed = game.enginePassed,
        progress = (thinking as? Thinking.Moving)?.progress.takeIf { game.engineToMove },
        canUndo = game.canUndo,
        failure = failureOf(thinking),
    )

    private fun resultOf(game: TeachingGame, thinking: Thinking, settings: AppSettings): ResultUi {
        val result = game.result
        val territory = when (thinking) {
            is Thinking.Reviewing -> thinking.territory
            is Thinking.Reviewed -> thinking.territory
            else -> null
        }
        val reviewed = GameReview.isDone(game)
        return ResultUi(
            outcome = when {
                result == null -> Outcome.COUNTING
                result.winner == null -> Outcome.DRAW
                result.winner == game.learner -> Outcome.WON
                else -> Outcome.LOST
            },
            margin = result?.margin,
            resigned = game.ending is GameEnding.Resigned,
            board = game.record.current.board,
            decorations = BoardDecorations(ownership = territory, showCoordinates = settings.showCoordinates),
            counted = territory != null,
            review = ReviewUi(reviewed, if (reviewed) GameReview.mistakes(game).map(::mistakeOf) else emptyList()),
            failure = failureOf(thinking),
        )
    }

    private fun mistakeOf(mistake: Mistake) = MistakeUi(
        moveNumber = mistake.moveNumber,
        lost = mistake.lost,
        passed = mistake.played == null,
        board = mistake.position.board,
        decorations = MistakePictures.answered(mistake),
        window = MistakePictures.window(mistake),
    )

    private fun failureOf(thinking: Thinking): SearchFailure? =
        (thinking as? Thinking.Failed)?.let { SearchFailure(it.failure, it.detail) }
}
