package com.baduklens.vision.internal

import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.round

/** For one colour channel: the brightness (0..255) of the darkest and of the brightest parts of the board. */
internal data class ChannelLevels(val dark: Int, val bright: Int)

/**
 * Repairs a washed-out picture of the board. In a hazy or overexposed photo (typical: a photo of a
 * screen) the white stones fade into the wood and the reader no longer sees them. The repair
 * stretches each colour channel so that the darkest parts of the board become black and the
 * brightest white. It can also darken the middle tones, which pulls pale wood and white stones apart.
 *
 * On good photos the repair does harm, so it is only a second opinion: [BestReading] decides which
 * reading to believe. What was measured is written down in vision/README.md.
 */
internal object ContrastRepair {

    /** The strengths that are tried: 1.0 only stretches the contrast, larger numbers also darken the middle tones. */
    val CURVES: List<Double> = listOf(1.0, 1.5, 2.0, 3.0)

    /** The darkest 1 % of the board count as "black" ... */
    private const val DARK_SHARE = 0.01

    /** ... and the brightest 0.5 % as "white". */
    private const val BRIGHT_SHARE = 0.005

    private const val LEVELS = 256

    /** The dark and bright level of each channel (blue, green, red), measured without the picture's outer rim. */
    fun levelsOf(board: FlatBoard): List<ChannelLevels> {
        val rim = FlatBoard.PAD / 2
        val histograms = Array(FlatBoard.CHANNELS) { IntArray(LEVELS) }
        for (y in rim until board.side - rim) {
            var index = (y * board.side + rim) * FlatBoard.CHANNELS
            repeat(board.side - 2 * rim) {
                for (channel in 0 until FlatBoard.CHANNELS) histograms[channel][board.bytes[index++].toInt() and 0xFF]++
            }
        }
        return histograms.map(::levelsOf)
    }

    /** A copy of [board] with every channel stretched between its [levels] and bent by [curve]. */
    fun repair(board: FlatBoard, levels: List<ChannelLevels>, curve: Double): FlatBoard {
        val tables = levels.map { tableFor(it, curve) }
        val repaired = ByteArray(board.bytes.size)
        for (index in repaired.indices) {
            repaired[index] = tables[index % FlatBoard.CHANNELS][board.bytes[index].toInt() and 0xFF]
        }
        return FlatBoard(repaired, board.boardSize)
    }

    private fun levelsOf(histogram: IntArray): ChannelLevels {
        val total = histogram.sum()
        val counts = histogram.asList()
        val dark = firstLevelReaching(counts, ceil(total * DARK_SHARE).toInt())
        val bright = LEVELS - 1 - firstLevelReaching(counts.asReversed(), ceil(total * BRIGHT_SHARE).toInt())
        return ChannelLevels(dark, maxOf(bright, dark + 1))
    }

    /** The first position at which the running sum of [counts] reaches [wanted]. */
    private fun firstLevelReaching(counts: List<Int>, wanted: Int): Int {
        var sum = 0
        counts.forEachIndexed { level, count ->
            sum += count
            if (sum >= wanted) return level
        }
        return counts.lastIndex
    }

    /** What every brightness 0..255 becomes. */
    private fun tableFor(levels: ChannelLevels, curve: Double): ByteArray = ByteArray(LEVELS) { value ->
        val stretched = ((value - levels.dark).toDouble() / (levels.bright - levels.dark)).coerceIn(0.0, 1.0)
        round(255.0 * stretched.pow(curve)).toInt().toByte()
    }
}
