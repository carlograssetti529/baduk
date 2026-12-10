package com.baduklens.app.feature.play

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.feature.lesson.ProgressTopBar
import com.baduklens.app.ui.components.NoticeEffect

/**
 * The whole play screen, drawn from [state]. It is one of three pages: the choice of a game
 * ([SetupPage]), the game ([GamePage]) and its result with the review ([ResultPage]).
 */
@Composable
fun PlayContent(state: PlayUiState, actions: PlayActions) {
    val snackbar = remember { SnackbarHostState() }
    NoticeEffect(
        wanted = state.notice == PlayNotice.NOT_ALLOWED,
        message = stringResource(R.string.analysis_illegal_move),
        host = snackbar,
        onShown = actions.onNoticeShown,
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val game = state.game.takeIf { state.stage == PlayStage.PLAYING }
        Scaffold(
            topBar = {
                ProgressTopBar(
                    title = stringResource(R.string.play_title),
                    counter = game?.let { stringResource(R.string.play_move, it.moveNumber) },
                    reached = null,
                    onBack = actions.onBack,
                    slim = wide,
                )
            },
            // Upright phones have the game's buttons at the bottom; on its side they are beside the board.
            bottomBar = { if (game != null && !wide) GameBottomBar(game, actions) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            val modifier = Modifier.padding(padding)
            when (state.stage) {
                // The phone answers within a moment: an empty page is calmer than a sign that flashes by.
                PlayStage.LOADING -> Unit
                PlayStage.SETUP -> state.setup?.let { SetupPage(it, state, actions, modifier) }
                PlayStage.PLAYING -> game?.let { GamePage(it, state, actions, wide, modifier) }
                PlayStage.OVER -> state.result?.let { ResultPage(it, state, actions, wide, modifier) }
            }
        }
    }
}
