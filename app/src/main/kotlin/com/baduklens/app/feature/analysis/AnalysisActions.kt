package com.baduklens.app.feature.analysis

import com.baduklens.core.model.Point

/** Everything the user can do on the analysis screen. The screen's parts call these; nothing else. */
class AnalysisActions(
    /** Leaves the screen, back to the home screen. */
    val onBack: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onBoardTap: (Point) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onPass: () -> Unit = {},
    val onSwitchPlayer: () -> Unit = {},
    /** Starts editing with a tool, or ends editing with `null`. */
    val onEditTool: (EditTool?) -> Unit = {},
    /** Empties the board; the number is the new board size. */
    val onClearBoard: (Int) -> Unit = {},
    val onThinkDeeper: () -> Unit = {},
    /** The number is the place of the move in the list, starting at 0. */
    val onCandidateTap: (Int) -> Unit = {},
    val onPlayCandidate: (Int) -> Unit = {},
    val onRetryEngine: () -> Unit = {},
    val onNoticeShown: () -> Unit = {},
)
