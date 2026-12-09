package com.baduklens.engine.internal

/**
 * The doorway to the C++ side (`libkatago_jni.so`, see `engine/src/main/cpp/katago_jni.cpp`).
 *
 * KataGo's analysis engine runs on its own native thread inside this process and talks in text lines:
 * requests go in with [send], answers come out of [readResponse]. Text crosses as UTF-8 bytes.
 * Only one engine can run at a time.
 *
 * The function names and parameter types must match the C++ file exactly.
 */
internal object KataGoNative {

    init {
        System.loadLibrary("katago_jni")
    }

    /** Starts the engine. Returns `false` if one is already running. Returns at once; loading continues on the engine thread. */
    external fun start(configPath: ByteArray, modelPath: ByteArray): Boolean

    /** Sends one request line. Returns `false` if the engine is not running. */
    external fun send(line: ByteArray): Boolean

    /** Waits for the next response line. Returns `null` once the engine has stopped and everything was read. */
    external fun readResponse(): ByteArray?

    /** Waits for the next log line. Returns `null` once the engine has stopped and everything was read. */
    external fun readLog(): ByteArray?

    /** Asks the engine to stop. It finishes on its own thread; [readResponse] then returns `null`. */
    external fun requestStop()

    external fun isRunning(): Boolean

    /** Why the last run ended: empty after a normal stop, otherwise the error text. */
    external fun lastError(): ByteArray
}
