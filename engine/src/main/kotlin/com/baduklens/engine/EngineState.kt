package com.baduklens.engine

/** What the engine is doing. */
sealed interface EngineState {

    /** No network is loaded. */
    data object Stopped : EngineState

    /** A network is being prepared. */
    data class Starting(val model: EngineModel, val stage: Stage) : EngineState {
        enum class Stage {
            /** First use of this network: copying it out of the APK. */
            UNPACKING_NETWORK,

            /** KataGo is reading the network into memory. */
            LOADING_NETWORK,
        }
    }

    /** Ready to analyse. [version] is KataGo's version text. */
    data class Ready(val model: EngineModel, val version: String) : EngineState

    /**
     * The engine could not start, or it stopped by itself. [failure] says which; [detail] is the
     * engine's own technical text (English, may be empty).
     */
    data class Failed(val failure: EngineFailure, val detail: String) : EngineState
}
