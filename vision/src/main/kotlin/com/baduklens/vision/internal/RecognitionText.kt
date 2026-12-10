package com.baduklens.vision.internal

/** What the C++ recogniser answered, still in its own terms. */
internal data class NativeRecognition(
    /** "ok", or "failed:" followed by the reason. */
    val status: String,
    val boardSize: Int,
    val confidence: Double,
    /** Which of the recogniser's methods found the grid; starts with "user" when the corners were given. */
    val source: String,
    /** x0, y0, ... x3, y3 of the grid's corners in the picture's pixels, or `null` if no grid was found. */
    val corners: List<Double>?,
    /** The board, top row first: '.' empty, 'B' black, 'W' white. */
    val rows: List<String>,
) {
    val isOk: Boolean get() = status == "ok"

    /** The grid was found, but the recogniser did not trust its reading of the stones. */
    val isUnsure: Boolean get() = status == "failed:low_confidence"

    /**
     * The recogniser fitted a grid and then gave up on it: it was not sure of the board size, or
     * stones seemed to lie on lines beyond the grid. The grid is in [corners] and [boardSize]; no stones were read.
     */
    val isDoubted: Boolean get() = !isOk && !isUnsure && corners != null

    /** The reason of a failure, without the "failed:" in front. */
    val failureReason: String get() = status.removePrefix("failed:").trim().ifEmpty { "unknown" }
}

/** Reads the text the C++ side sends back. The format is described in `cpp/jni/recognition_text.h`. */
internal object RecognitionText {

    fun parse(text: String): NativeRecognition {
        var status = "failed:no_answer"
        var boardSize = 0
        var confidence = 0.0
        var source = ""
        var corners: List<Double>? = null
        val rows = ArrayList<String>()

        for (line in text.lineSequence()) {
            val separator = line.indexOf('=')
            if (separator < 0) continue
            val value = line.substring(separator + 1)
            when (line.substring(0, separator)) {
                "status" -> status = value
                "size" -> boardSize = value.toIntOrNull() ?: 0
                "confidence" -> confidence = finiteOrNull(value) ?: 0.0
                "source" -> source = value
                "corners" -> corners = cornersOrNull(value)
                "row" -> rows += value
            }
        }
        return NativeRecognition(status, boardSize, confidence, source, corners, rows)
    }

    private fun cornersOrNull(value: String): List<Double>? {
        val numbers = value.split(',').map { finiteOrNull(it) ?: return null }
        return numbers.takeIf { it.size == 8 }
    }

    private fun finiteOrNull(text: String): Double? = text.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
}
