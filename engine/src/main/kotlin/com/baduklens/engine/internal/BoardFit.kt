package com.baduklens.engine.internal

/**
 * Which board KataGo is started for.
 *
 * KataGo lays its network out for one board size when it starts. A smaller board works on it, but
 * every search then costs what the large board costs (a 9-line board takes more than twice as long
 * as it has to). A larger board does not work at all: KataGo ends, and the app with it.
 * So the engine is started for the board in use, and started again - that takes a second or two -
 * when a search on another board comes (`KataGoEngine.sessionFor`).
 */
internal object BoardFit {

    /** The sizes the engine is started for. A board in between runs on the next larger one. */
    val SIZES = listOf(9, 13, 19)

    /** The size the engine is started for to search a board of [boardSize] lines. */
    fun sizeFor(boardSize: Int): Int = SIZES.firstOrNull { it >= boardSize } ?: SIZES.last()

    /**
     * The size the engine should run for when a search on a board of [boardSize] lines arrives while
     * it runs for [running]. For a larger board it has to change. For a smaller one it changes only
     * while nobody else is searching: a little speed is not worth throwing their search away.
     */
    fun wanted(running: Int, boardSize: Int, othersSearching: Boolean): Int {
        val fit = sizeFor(boardSize)
        return if (fit > running || !othersSearching) fit else running
    }

    /** The size for a start that no search asked for: the one of the last start ([last]), else the largest. */
    fun atStart(last: Int?): Int = last?.takeIf { it in SIZES } ?: SIZES.last()
}
