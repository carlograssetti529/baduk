package com.baduklens.core.analysis

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates
import com.baduklens.core.notation.stoneLetter
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Writes the "analyse this position" request. Example of the result (one line):
 *
 *     {"id":"q1","initialStones":[["B","Q16"],["W","D4"]],"moves":[["B","Q3"]],"initialPlayer":"B",
 *      "rules":"korean","komi":6.5,"boardXSize":19,"boardYSize":19,"maxVisits":200,
 *      "includeOwnership":true,"analysisPVLen":14,"reportDuringSearchEvery":0.5}
 */
internal object KataGoRequestWriter {

    fun analyze(id: String, request: AnalysisRequest): String {
        // With a history the engine gets the starting stones plus the moves, so it can apply the ko
        // rule. Without one it gets the stones of the position itself and no moves.
        val start = request.history?.start ?: request.position
        val moves = request.history?.moves.orEmpty()
        return buildJsonObject {
            put("id", id)
            putJsonArray("initialStones") { addStones(start.board) }
            putJsonArray("moves") { addMoves(moves, firstPlayer = start.toPlay, boardSize = start.size) }
            put("initialPlayer", stoneLetter(start.toPlay))
            put("rules", request.settings.rules.kataGoName)
            put("komi", toHalfPoints(request.settings.komi))
            put("boardXSize", start.size)
            put("boardYSize", start.size)
            put("maxVisits", request.maxVisits.coerceAtLeast(1))
            put("includeOwnership", request.includeOwnership)
            // The engine counts the moves AFTER the first one; the app counts the whole line.
            put("analysisPVLen", (request.maxVariationLength - 1).coerceIn(1, 1000))
            if (request.reportEverySeconds > 0) put("reportDuringSearchEvery", request.reportEverySeconds)
            if (request.includeMoveOwnership) put("includeMovesOwnership", true)
            request.firstMoveAmong?.takeIf { it.isNotEmpty() }?.let { allowed ->
                putJsonArray("allowMoves") { addFirstMoveLimit(allowed, request.position.toPlay, start.size) }
            }
        }.toString()
    }

    /** `[{"player":"W","moves":["C3","pass"],"untilDepth":1}]`: only the very first move is limited. */
    private fun JsonArrayBuilder.addFirstMoveLimit(allowed: List<Point?>, player: Stone, boardSize: Int) {
        addJsonObject {
            put("player", stoneLetter(player))
            putJsonArray("moves") { allowed.forEach { add(GtpCoordinates.format(it, boardSize)) } }
            put("untilDepth", 1)
        }
    }

    /** Every stone as ["B", "Q16"]. */
    private fun JsonArrayBuilder.addStones(board: Board) {
        for (stone in Stone.entries) {
            for (point in board.points(stone)) add(playerAndPoint(stone, point, board.size))
        }
    }

    /** The moves as ["B", "Q16"] or ["W", "pass"]; the colours take turns, starting with [firstPlayer]. */
    private fun JsonArrayBuilder.addMoves(moves: List<Point?>, firstPlayer: Stone, boardSize: Int) {
        var player = firstPlayer
        for (move in moves) {
            add(playerAndPoint(player, move, boardSize))
            player = player.opponent
        }
    }

    private fun playerAndPoint(player: Stone, point: Point?, boardSize: Int): JsonArray =
        JsonArray(listOf(JsonPrimitive(stoneLetter(player)), JsonPrimitive(GtpCoordinates.format(point, boardSize))))

    /** The engine only accepts whole and half points of komi, between -150 and 150. */
    private fun toHalfPoints(komi: Double): Double {
        if (!komi.isFinite()) return 0.0
        return (komi.coerceIn(-MAX_KOMI, MAX_KOMI) * 2).roundToInt() / 2.0
    }

    private const val MAX_KOMI = 150.0
}
