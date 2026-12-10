package com.baduklens.app.feature.lesson

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baduklens.app.ui.board.GoBoardView
import kotlinx.coroutines.flow.collectLatest

/** A board is not drawn wider than this, and a line of text not longer: both stay easy to take in on a tablet. */
private val MAX_BOARD = 560.dp
private val MAX_TEXT = 640.dp

/** Upright: the board above the text. The verdict and the buttons are below, in [StepFooter]. */
@Composable
internal fun TallStep(step: StepUi, actions: LessonActions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        step.board?.let { StepBoard(it, step, actions, Modifier.widthIn(max = MAX_BOARD).fillMaxWidth().padding(8.dp)) }
        StepBody(step, actions, Modifier.widthIn(max = MAX_TEXT).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
    }
}

/** Upright: the verdict on the learner's answer and the buttons "back" and "next", always in view. */
@Composable
internal fun StepFooter(step: StepUi, actions: LessonActions) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        // The colour goes on under the phone's own buttons; what can be tapped stays above them.
        Column(Modifier.windowInsetsPadding(BottomAppBarDefaults.windowInsets)) {
            step.feedback?.let { FeedbackPanel(it, actions) }
            StepButtons(step, actions)
        }
    }
}

/** On its side: the board on the left, as high as the screen; text, verdict and buttons on the right. */
@Composable
internal fun WideStep(step: StepUi, actions: LessonActions) {
    Row(Modifier.fillMaxSize()) {
        step.board?.let { StepBoard(it, step, actions, Modifier.fillMaxHeight().padding(8.dp)) }
        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            val scroll = rememberScrollState()
            // There is little height here: the verdict is brought into view when it appears.
            LaunchedEffect(step.feedback != null) {
                if (step.feedback != null) snapshotFlow { scroll.maxValue }.collectLatest { scroll.animateScrollTo(it) }
            }
            Column(Modifier.weight(1f).widthIn(max = MAX_TEXT).fillMaxWidth().verticalScroll(scroll)) {
                StepBody(step, actions, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                step.feedback?.let {
                    FeedbackPanel(it, actions, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), RoundedCornerShape(12.dp))
                }
            }
            StepButtons(step, actions, Modifier.widthIn(max = MAX_TEXT))
        }
    }
}

/** The step's board. In an exercise a tap on it is the learner's answer. */
@Composable
private fun StepBoard(board: LessonBoard, step: StepUi, actions: LessonActions, modifier: Modifier = Modifier) {
    val answersByTap = step.kind == StepKind.PLAY || step.kind == StepKind.TAP
    GoBoardView(
        board = board.board,
        modifier = modifier,
        decorations = board.decorations,
        onPointTap = if (answersByTap) actions.onBoardTap else null,
        window = board.window,
    )
}
