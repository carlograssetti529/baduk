package com.baduklens.engine

/** Settings that are fixed while a network is loaded. Changing them restarts the engine. */
data class EngineOptions(
    /** How many CPU threads search at the same time. 0 lets the engine choose from the phone's CPU. */
    val searchThreads: Int = 0,
)
