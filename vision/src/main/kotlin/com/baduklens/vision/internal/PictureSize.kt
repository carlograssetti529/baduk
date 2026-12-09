package com.baduklens.vision.internal

import kotlin.math.max
import kotlin.math.roundToInt

/** Sizes for scaling pictures down. Plain arithmetic, so it can be tested without a phone. */
internal object PictureSize {

    /**
     * The sizes to scale a [width] x [height] picture through until its longer side is at most [maxSide].
     * Each step shrinks by at most a half: shrinking further in one go makes the thin lines of a
     * Go board flicker or vanish. Empty if the picture is small enough already.
     */
    fun stepsDown(width: Int, height: Int, maxSide: Int): List<Pair<Int, Int>> {
        val steps = ArrayList<Pair<Int, Int>>()
        var w = width
        var h = height
        while (max(w, h) > maxSide) {
            val factor = max(0.5, maxSide.toDouble() / max(w, h))
            w = max(1, (w * factor).roundToInt())
            h = max(1, (h * factor).roundToInt())
            steps += w to h
        }
        return steps
    }

    /**
     * The "inSampleSize" for decoding a picture whose longer side is [longSide] pixels: the largest
     * power of two that still leaves the longer side at [maxSide] pixels or more.
     */
    fun sampleSize(longSide: Int, maxSide: Int): Int {
        var sample = 1
        while (longSide / (sample * 2) >= maxSide) sample *= 2
        return sample
    }
}
