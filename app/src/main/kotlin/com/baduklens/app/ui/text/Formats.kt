package com.baduklens.app.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * How numbers are written: the way of the language the app is shown in ([shownLocale]).
 * English and Korean write "52.3%" and "+1.5", Spain writes "52,3 %" and "+1,5".
 *
 * The screens use the functions without a locale; the ones with a locale do the work.
 */
internal object Formats {

    /** 0.523 -> "52.3%" */
    @Composable
    @ReadOnlyComposable
    fun percent(share: Double): String = percent(share, shownLocale())

    /** 1.23 -> "+1.2", -0.5 -> "-0.5" */
    @Composable
    @ReadOnlyComposable
    fun signedPoints(points: Double): String = signedPoints(points, shownLocale())

    /** -1.23 -> "1.2" (the sign is said in words) */
    @Composable
    @ReadOnlyComposable
    fun points(points: Double): String = points(points, shownLocale())

    /** 6.5 -> "6.5", -0.5 -> "-0.5": a number that keeps its sign, like the komi */
    @Composable
    @ReadOnlyComposable
    fun number(value: Double): String = number(value, shownLocale())

    fun percent(share: Double, locale: Locale): String {
        // The language decides more than the decimal sign: Spanish puts a space before the "%".
        val format = NumberFormat.getPercentInstance(locale)
        format.minimumFractionDigits = 1
        format.maximumFractionDigits = 1
        format.roundingMode = RoundingMode.HALF_UP
        return format.format(share)
    }

    fun signedPoints(points: Double, locale: Locale): String = String.format(locale, "%+.1f", points)

    fun points(points: Double, locale: Locale): String = String.format(locale, "%.1f", abs(points))

    fun number(value: Double, locale: Locale): String = String.format(locale, "%.1f", value)
}
