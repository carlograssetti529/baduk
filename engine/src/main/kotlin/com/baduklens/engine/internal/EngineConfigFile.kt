package com.baduklens.engine.internal

import com.baduklens.engine.EngineOptions
import java.io.File

/**
 * Writes the configuration file KataGo is started with.
 * The meaning of every key is explained in third_party/KataGo/cpp/configs/analysis_example.cfg.
 */
internal object EngineConfigFile {

    /** More threads than this make a short search worse rather than better, and heat the phone. */
    private const val MAX_AUTOMATIC_THREADS = 4

    /** Writes `analysis.cfg` into [directory] and returns it. Blocking - call it on an IO thread. */
    fun write(directory: File, options: EngineOptions): File {
        val home = File(directory, "home").apply { mkdirs() }
        return File(directory, "analysis.cfg").apply { writeText(text(searchThreads(options), home.absolutePath)) }
    }

    /** The number of search threads: the user's choice, or one per CPU core up to [MAX_AUTOMATIC_THREADS]. */
    fun searchThreads(options: EngineOptions, cpuCores: Int = Runtime.getRuntime().availableProcessors()): Int =
        if (options.searchThreads > 0) options.searchThreads else cpuCores.coerceIn(1, MAX_AUTOMATIC_THREADS)

    fun text(searchThreads: Int, homeDirectory: String): String =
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

        # A folder KataGo may write to.
        homeDataDir = $homeDirectory
        """.trimIndent() + "\n"
}
