package com.baduklens.engine.internal

import com.baduklens.engine.EngineOptions
import java.io.File
import java.io.IOException

/**
 * Writes the configuration file KataGo is started with.
 * The meaning of every key is explained in third_party/KataGo/cpp/configs/analysis_example.cfg.
 */
internal object EngineConfigFile {

    /** More threads than this make a short search worse rather than better, and heat the phone. */
    private const val MAX_AUTOMATIC_THREADS = 4

    private const val FILE_NAME = "analysis.cfg"
    private const val BOARD_SIZE_KEY = "maxBoardSizeForNNBuffer"

    /**
     * Writes `analysis.cfg` into [directory] and returns it. Blocking - call it on an IO thread.
     * [boardSize] is the largest board KataGo will be able to search (see [BoardFit]).
     */
    fun write(directory: File, options: EngineOptions, boardSize: Int): File {
        val home = File(directory, "home").apply { mkdirs() }
        return File(directory, FILE_NAME).apply { writeText(text(searchThreads(options), home.absolutePath, boardSize)) }
    }

    /** The board size of the last start, read from the file that start wrote; `null` if there is none. Blocking. */
    fun lastBoardSize(directory: File): Int? =
        try {
            boardSizeIn(File(directory, FILE_NAME).readText())
        } catch (e: IOException) {
            null
        }

    fun boardSizeIn(text: String): Int? =
        text.lineSequence().firstOrNull { it.startsWith("$BOARD_SIZE_KEY ") }?.substringAfter('=')?.trim()?.toIntOrNull()

    /** The number of search threads: the user's choice, or one per CPU core up to [MAX_AUTOMATIC_THREADS]. */
    fun searchThreads(options: EngineOptions, cpuCores: Int = Runtime.getRuntime().availableProcessors()): Int =
        if (options.searchThreads > 0) options.searchThreads else cpuCores.coerceIn(1, MAX_AUTOMATIC_THREADS)

    fun text(searchThreads: Int, homeDirectory: String, boardSize: Int): String =
        """
        # Written by the app at every engine start (EngineConfigFile.kt). Do not edit by hand.

        # Log to the app (logcat tag "KataGo") and not to files.
        logToStderr = true

        # Always report winrates, scores and territory from Black's side.
        reportAnalysisWinratesAs = BLACK

        # One position at a time, searched by several threads.
        numAnalysisThreads = 1
        numSearchThreadsPerAnalysisThread = $searchThreads

        # Memory for remembered positions: 2^16 entries is plenty for a phone.
        nnCacheSizePowerOfTwo = 16
        nnMutexPoolSizePowerOfTwo = 12

        # Look at each position in a random orientation; slightly better results on average.
        nnRandomize = true

        # The largest board the network is laid out for (BoardFit.kt). A search on a smaller board
        # costs as much as one on this size; a larger board ends KataGo.
        $BOARD_SIZE_KEY = $boardSize

        # A folder KataGo may write to.
        homeDataDir = $homeDirectory
        """.trimIndent() + "\n"
}
