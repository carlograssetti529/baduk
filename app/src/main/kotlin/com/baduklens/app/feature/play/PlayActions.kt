package com.baduklens.app.feature.play

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Opponent

/** Everything the learner can do on the play screen. [PlayScreen] connects it to the view model and the navigation. */
data class PlayActions(
    val onBack: () -> Unit,
    // Setting up a game.
    val onSize: (Int) -> Unit,
    val onHandicap: (Int) -> Unit,
    val onColour: (Stone) -> Unit,
    val onOpponent: (Opponent) -> Unit,
    val onStart: () -> Unit,
    // Playing.
    val onBoardTap: (Point) -> Unit,
    val onPass: () -> Unit,
    val onUndo: () -> Unit,
    val onResign: () -> Unit,
    /** Asks the engine again after a search of the game failed. */
    val onRetry: () -> Unit,
    /** Starts the engine again after it failed to load. */
    val onRetryEngine: () -> Unit,
    val onNoticeShown: () -> Unit,
    // After the game.
    /** Opens the analysis with the position in which the learner made the move of this number. */
    val onStudy: (Int) -> Unit,
    val onTrain: () -> Unit,
    val onNewGame: () -> Unit,
)
