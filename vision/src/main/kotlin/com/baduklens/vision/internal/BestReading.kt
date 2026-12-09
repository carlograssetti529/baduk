package com.baduklens.vision.internal

/**
 * Decides which reading of the stones to believe: the one from the picture as it is, or one from a
 * repaired picture ([ContrastRepair]). The rules were tuned on test pictures - good photos, and the
 * same photos made hazy, overexposed, blurred and noisy. The results are in vision/README.md.
 */
internal object BestReading {

    /** A repaired picture wins over the original only if it leaves at least this many fewer doubtful points. */
    private const val CLEARLY_FEWER = 2

    /** A repair that leaves more than this share of the points doubtful has made things worse: ignore it. */
    private const val MAX_UNSURE_SHARE = 0.03

    /**
     * [original] unless a reading from a [repaired] picture is clearly better; then the best of those.
     * "Better" means, in this order: not lopsided, fewer doubtful points, higher confidence.
     */
    fun choose(original: StoneReading, repaired: List<StoneReading>): StoneReading {
        val pointCount = original.rows.size * original.rows.size
        val best = repaired
            .filter { it.unsurePoints.size <= MAX_UNSURE_SHARE * pointCount }
            .minWithOrNull(compareBy<StoneReading>({ it.isLopsided }, { it.unsurePoints.size }, { -it.confidence }))
            ?: return original

        val curesLopsidedness = original.isLopsided && !best.isLopsided
        val clearlyFewerDoubts = best.isLopsided == original.isLopsided &&
            best.unsurePoints.size + CLEARLY_FEWER <= original.unsurePoints.size
        return if (curesLopsidedness || clearlyFewerDoubts) best else original
    }
}
