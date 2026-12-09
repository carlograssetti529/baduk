package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.board.GoBoardView

/**
 * The whole analysis screen, drawn from [state]. It has two arrangements:
 * upright (board on top, advice below, actions in a bottom bar) and
 * lying on its side (board on the left, everything else on the right).
 */
@Composable
fun AnalysisContent(state: AnalysisUiState, actions: AnalysisActions) {
    val snackbar = remember { SnackbarHostState() }
    val illegalMove = stringResource(R.string.analysis_illegal_move)
    LaunchedEffect(state.notice) {
        if (state.notice == Notice.ILLEGAL_MOVE) {
            actions.onNoticeShown()
            snackbar.showSnackbar(illegalMove)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        Scaffold(
            topBar = { AnalysisTopBar(actions, slim = wide) },
            bottomBar = { if (!wide) AnalysisBottomBar(state, actions) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            if (wide) WideLayout(state, actions, Modifier.padding(padding)) else TallLayout(state, actions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun TallLayout(state: AnalysisUiState, actions: AnalysisActions, modifier: Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Board(state, actions, Modifier.fillMaxWidth().padding(8.dp))
        AnalysisPanel(state, actions, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 16.dp))
    }
}

@Composable
private fun WideLayout(state: AnalysisUiState, actions: AnalysisActions, modifier: Modifier) {
    Row(modifier.fillMaxSize()) {
        Board(state, actions, Modifier.fillMaxHeight().padding(8.dp))
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 12.dp, bottom = 12.dp)) {
            BoardActionsRow(state, actions)
            AnalysisPanel(state, actions, Modifier)
        }
    }
}

@Composable
private fun Board(state: AnalysisUiState, actions: AnalysisActions, modifier: Modifier) {
    GoBoardView(
        board = state.position.board,
        modifier = modifier,
        decorations = BoardMarks.of(state),
        onPointTap = actions.onBoardTap,
    )
}
