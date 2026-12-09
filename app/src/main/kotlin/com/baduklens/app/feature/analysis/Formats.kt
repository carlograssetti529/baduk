package com.baduklens.app.feature.analysis

import java.util.Locale
import kotlin.math.abs

/** How numbers are written on the analysis screen. */
internal object Formats {

    /** 0.523 -> "52.3%" */
    fun percent(share: Double): String = String.format(Locale.US, "%.1f%%", share * 100)

    /** 1.23 -> "+1.2", -0.5 -> "-0.5" */
    fun signedPoints(points: Double): String = String.format(Locale.US, "%+.1f", points)

    /** -1.23 -> "1.2" (the sign is said in words) */
    fun points(points: Double): String = String.format(Locale.US, "%.1f", abs(points))
}
