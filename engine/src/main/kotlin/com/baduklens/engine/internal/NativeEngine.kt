package com.baduklens.engine.internal

/**
 * KataGo's analysis engine as the Kotlin side sees it: it runs on its own thread and talks in text
 * lines (UTF-8 bytes). Requests go in with [send], answers come out of [readResponse].
 * Only one engine can run at a time.
 *
 * [KataGoNative] is the real one. The tests put a scripted engine in its place.
 */
internal interface NativeEngine {

    /** Starts the engine. Returns `false` if one is already running. Returns at once; loading continues on the engine thread. */
    fun start(configPath: ByteArray, modelPath: ByteArray): Boolean

    /** Sends one request line. Returns `false` if the engine is not running. */
    fun send(line: ByteArray): Boolean

    /** Waits for the next response line. Returns `null` once the engine has stopped and everything was read. */
    fun readResponse(): ByteArray?

    /** Waits for the next log line. Returns `null` once the engine has stopped and everything was read. */
    fun readLog(): ByteArray?

    /** Asks the engine to stop. It finishes on its own thread; [readResponse] then returns `null`. */
    fun requestStop()

    fun isRunning(): Boolean

    /** Why the last run ended: empty after a normal stop, otherwise the error text. */
    fun lastError(): ByteArray
}
