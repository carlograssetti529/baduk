package com.baduklens.app.feature.analysis.explain

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.feature.analysis.Formats
import com.baduklens.core.model.Stone
import kotlin.math.roundToInt

/** "Black" or "White": the player. */
@Composable
internal fun playerName(stone: Stone): String =
    stringResource(if (stone == Stone.BLACK) R.string.explain_player_black else R.string.explain_player_white)

/** "black" or "white": the colour of stones. */
@Composable
private fun colourName(stone: Stone): String =
    stringResource(if (stone == Stone.BLACK) R.string.explain_colour_black else R.string.explain_colour_white)

/** One [Reason] as a sentence. [mover] is the player whose move is explained. */
@Composable
internal fun reasonText(reason: Reason, mover: Stone): String {
    val me = playerName(mover)
    val you = playerName(mover.opponent)
    val mine = colourName(mover)
    val yours = colourName(mover.opponent)
    return when (reason) {
        is Reason.Captures -> pluralStringResource(R.plurals.explain_captures, reason.stones, reason.stones, yours)
        Reason.TakesKo -> stringResource(R.string.explain_takes_ko, you)
        is Reason.Rescues -> pluralStringResource(R.plurals.explain_rescues, reason.stones, reason.stones, mine)
        is Reason.Atari -> pluralStringResource(R.plurals.explain_atari, reason.stones, reason.stones, yours)
        is Reason.Joins -> stringResource(R.string.explain_joins, reason.groups, mine)
        is Reason.Cuts -> stringResource(R.string.explain_cuts, reason.groups, yours)
        Reason.Sacrifice -> stringResource(R.string.explain_sacrifice)
        is Reason.LineCaptures -> when {
            reason.byMover > 0 && reason.byOpponent > 0 ->
                stringResource(R.string.explain_line_both, me, reason.byMover, you, reason.byOpponent)
            reason.byMover > 0 -> pluralStringResource(R.plurals.explain_line_one_side, reason.byMover, reason.byMover, me)
            else -> pluralStringResource(R.plurals.explain_line_one_side, reason.byOpponent, reason.byOpponent, you)
        }
        is Reason.Kills -> pluralStringResource(R.plurals.explain_kills, reason.stones, reason.stones, yours, you)
        is Reason.Saves -> pluralStringResource(R.plurals.explain_saves, reason.stones, reason.stones, mine, you)
        is Reason.GainsArea -> stringResource(R.string.explain_gains_area, me, reason.points, you)
        is Reason.Worth -> {
            val points = reason.points.roundToInt()
            if (reason.points < 1.0) stringResource(R.string.explain_worth_little)
            else pluralStringResource(R.plurals.explain_worth, points, points)
        }
        is Reason.OpponentsMove ->
            if (reason.isSamePoint) stringResource(R.string.explain_opponent_same, you, reason.coordinate)
            else stringResource(R.string.explain_opponent_other, me, you, reason.coordinate)
        Reason.OpponentWouldPass -> stringResource(R.string.explain_opponent_would_pass, you)
        is Reason.NextBest -> gapText(
            reason.other.label, moveName(reason.other.move, reason.other.coordinate), reason.points, reason.winrate,
            both = R.string.explain_next_both, points = R.string.explain_next_points, winrate = R.string.explain_next_winrate,
        )
        is Reason.BestIsBetter -> gapText(
            reason.best.label, moveName(reason.best.move, reason.best.coordinate), reason.points, reason.winrate,
            both = R.string.explain_best_both, points = R.string.explain_best_points, winrate = R.string.explain_best_winrate,
        )
    }
}

/** A gap smaller than half a point and one percent is not worth a number. */
private const val CLEAR_POINTS = 0.5
private const val CLEAR_WINRATE = 0.01

/** The gap between two moves in words; which sentence is used depends on which of the two numbers is clear. */
@Composable
private fun gapText(label: String, move: String, pointsGap: Double, winrateGap: Double, both: Int, points: Int, winrate: Int): String {
    val pointsText = Formats.points(pointsGap)
    val winrateText = Formats.percent(winrateGap)
    return when {
        pointsGap >= CLEAR_POINTS && winrateGap >= CLEAR_WINRATE -> stringResource(both, label, move, pointsText, winrateText)
        pointsGap >= CLEAR_POINTS -> stringResource(points, label, move, pointsText)
        winrateGap >= CLEAR_WINRATE -> stringResource(winrate, label, move, winrateText)
        else -> stringResource(R.string.explain_about_as_good, label, move)
    }
}
