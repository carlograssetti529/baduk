package com.baduklens.engine

/**
 * What went wrong with the engine. The app has a sentence for each of these in every language
 * (`app/.../ui/text/EngineFailureText.kt`); the engine's own words stay technical and English.
 */
enum class EngineFailure {
    /** The network or the config file could not be written to the phone - for example, the storage is full. */
    FILES,

    /** The engine's native library does not load on this device. */
    NATIVE_LIBRARY,

    /** KataGo did not start, or it ended while it was loading the network. */
    START,

    /** KataGo ended by itself after it had been running. */
    STOPPED,

    /** A search was asked for while no engine is running. */
    NOT_RUNNING,

    /** KataGo refused one search; the engine itself goes on. */
    REQUEST,
}
