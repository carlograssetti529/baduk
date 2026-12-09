package com.baduklens.vision.internal

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads the JSON text that [RecognizerNative.readStones] returns. It is written by the recogniser's
 * own `stones_stage_json` (cpp/gobanrecog/gr_stones.cpp) and looks like this:
 *
 *     {"stage": "stones", "board_size": 9, ..., "rows": [".........", "..B......", ...],
 *      "confidence": 0.54, "confidence_legacy": 0.02, "margins": [[1, 0.93, ...], ...]}
 */
internal object StoneReadingText {

    /** Lenient, because the C++ side may write NaN or Infinity as bare words. */
    private val json = Json { isLenient = true }

    /** The reading in [text], or `null` if it is not a complete reading of a [boardSize] x [boardSize] board. */
    fun parse(text: String, boardSize: Int): StoneReading? = try {
        val fields = json.parseToJsonElement(text).jsonObject
        val rows = fields.getValue("rows").jsonArray.map { it.jsonPrimitive.content }
        val certainty = fields.getValue("margins").jsonArray.map { row ->
            row.jsonArray.map { cleaned(it.jsonPrimitive.double) }.toDoubleArray()
        }
        val wellFormed = rows.size == boardSize && rows.all { it.length == boardSize } &&
            certainty.size == boardSize && certainty.all { it.size == boardSize }
        if (wellFormed) StoneReading(rows, number(fields, "confidence"), number(fields, "confidence_legacy"), certainty) else null
    } catch (e: RuntimeException) {
        // Not JSON, a field is missing, or a field has the wrong type: all the same to the caller.
        null
    }

    private fun number(fields: JsonObject, name: String): Double = cleaned(fields.getValue(name).jsonPrimitive.double)

    /** A certainty is a number from 0 to 1; anything else (NaN ...) counts as "not sure at all". */
    private fun cleaned(value: Double): Double = if (value.isNaN()) 0.0 else value.coerceIn(0.0, 1.0)
}
