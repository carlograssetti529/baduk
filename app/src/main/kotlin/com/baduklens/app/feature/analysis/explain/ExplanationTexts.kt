package com.baduklens.app.feature.analysis.explain

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.Formats
import com.baduklens.core.model.Point
import kotlin.math.abs

/** A move as it is named inside a sentence: its coordinate, or the word for a pass. */
@Composable
internal fun moveName(move: Point?, coordinate: String): String =
    if (move == null) stringResource(R.string.explain_move_pass) else coordinate

/** The headline of an explanation. */
@Composable
internal fun explanationTitle(explanation: MoveExplanation): String {
    val candidate = explanation.candidate
    return when {
        candidate.move == null ->
            stringResource(if (explanation.isBest) R.string.explain_title_pass_best else R.string.explain_title_pass_other)
        explanation.isBest -> stringResource(R.string.explain_title_best, candidate.coordinate)
        else -> stringResource(R.string.explain_title_other, candidate.coordinate)
    }
}

/** The engine's forecast after the move, in one sentence. */
@Composable
internal fun outlookText(explanation: MoveExplanation): String {
    val candidate = explanation.candidate
    val lead = candidate.scoreLead
    val sentence = when {
        abs(lead) < 0.05 -> R.string.explain_outlook_even
        lead > 0 -> R.string.explain_outlook_ahead
        else -> R.string.explain_outlook_behind
    }
    return stringResource(
        sentence,
        moveName(candidate.move, candidate.coordinate),
        playerName(explanation.mover),
        Formats.percent(candidate.winrate),
        Formats.points(lead),
    )
}
