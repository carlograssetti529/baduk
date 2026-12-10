package com.baduklens.app.data.course

/** One sitting of an exam: [right] of [of] answers were right, and that did or did not pass it. */
data class ExamScore(val right: Int, val of: Int, val passed: Boolean) {

    /** A passed sitting beats one that was not; between two of a kind the larger share of right answers wins. */
    fun isBetterThan(other: ExamScore?): Boolean = when {
        other == null -> true
        passed != other.passed -> passed
        else -> right * other.of > other.right * of
    }

    companion object {
        /**
         * The scores as they are stored: one text per exam, "<exam id>=<right>/<of>/<p or f>".
         * A text that cannot be read is left out.
         */
        fun writeAll(scores: Map<String, ExamScore>): Set<String> =
            scores.map { (id, score) -> "$id=${score.right}/${score.of}/${if (score.passed) "p" else "f"}" }.toSet()

        fun readAll(stored: Set<String>): Map<String, ExamScore> = stored.mapNotNull { text ->
            val id = text.substringBefore('=', "").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val parts = text.substringAfter('=').split('/')
            val right = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val of = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 && right in 0..it } ?: return@mapNotNull null
            id to ExamScore(right, of, passed = parts.getOrNull(2) == "p")
        }.toMap()
    }
}
