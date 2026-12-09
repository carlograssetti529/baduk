package com.baduklens.core.analysis

import com.baduklens.core.notation.GtpCoordinates
import com.baduklens.core.notation.stoneFromLetter
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Turns the engine's analysis answer into an [AnalysisResult]. The parts that are read:
 *
 *     "moveInfos": [{"move":"D17","order":0,"visits":29,"winrate":0.49,"scoreLead":-0.1,"prior":0.3,"pv":["D17","R6"]}, ...]
 *                  (each move may carry its own "ownership", in the form described below)
 *     "rootInfo":  {"currentPlayer":"W","winrate":0.49,"scoreLead":-0.1,"visits":103, ...}
 *     "ownership": [0.02, -0.4, ...]        one number per point, row by row from the top-left
 *
 * All winrates, scores and ownership values are from Black's side, because the engine is configured
 * with `reportAnalysisWinratesAs = BLACK`.
 */
internal object AnalysisResultReader {

    /** `null` if the answer lacks the numbers every result needs. */
    fun read(json: JsonObject, request: AnalysisRequest): AnalysisResult? {
        val boardSize = request.position.size
        val suggestions = json.arrayOrNull("moveInfos").orEmpty()
            .mapNotNull { suggestionFrom(it, boardSize) }
            .sortedBy { it.order }
        val root = json.objectOrNull("rootInfo")
        val best = suggestions.firstOrNull()

        // Old engine versions have no rootInfo; the best move's numbers are the closest thing then.
        val winrate = root?.doubleOrNull("winrate") ?: best?.blackWinrate ?: return null
        val scoreLead = root?.doubleOrNull("scoreLead") ?: best?.blackScoreLead ?: return null
        val ownership = json.arrayOrNull("ownership")?.floatsOrNull()

        return AnalysisResult(
            boardSize = boardSize,
            toPlay = root?.textOrNull("currentPlayer")?.let { stoneFromLetter(it) } ?: request.position.toPlay,
            suggestions = suggestions,
            blackWinrate = winrate,
            blackScoreLead = scoreLead,
            visits = root?.intOrNull("visits") ?: suggestions.sumOf { it.visits },
            ownership = ownership?.takeIf { it.size == boardSize * boardSize },
            isFinal = json.booleanOrNull("isDuringSearch") != true,
        )
    }

    /** One entry of "moveInfos"; `null` if it is incomplete or names a point outside the board. */
    private fun suggestionFrom(element: JsonElement, boardSize: Int): MoveSuggestion? {
        val info = element as? JsonObject ?: return null
        val move = info.textOrNull("move") ?: return null
        val variation = info.arrayOrNull("pv").orEmpty().map { (it as? JsonPrimitive)?.content ?: return null }
        return try {
            MoveSuggestion(
                move = GtpCoordinates.parse(move, boardSize),
                order = info.intOrNull("order") ?: return null,
                visits = info.intOrNull("visits") ?: return null,
                blackWinrate = info.doubleOrNull("winrate") ?: return null,
                blackScoreLead = info.doubleOrNull("scoreLead") ?: return null,
                prior = info.doubleOrNull("prior") ?: 0.0,
                variation = variation.map { GtpCoordinates.parse(it, boardSize) },
                ownership = info.arrayOrNull("ownership")?.floatsOrNull()?.takeIf { it.size == boardSize * boardSize },
            )
        } catch (e: IllegalArgumentException) { // a coordinate that is not on this board
            null
        }
    }
}
