package com.baduklens.engine.internal

/**
 * The doorway to the C++ side (`libkatago_jni.so`, see `engine/src/main/cpp/katago_jni.cpp`):
 * KataGo's analysis engine inside this process. What each function does is said in [NativeEngine].
 *
 * The function names and parameter types must match the C++ file exactly.
 */
internal object KataGoNative : NativeEngine {

    init {
        System.loadLibrary("katago_jni")
    }

    external override fun start(configPath: ByteArray, modelPath: ByteArray): Boolean

    external override fun send(line: ByteArray): Boolean

    external override fun readResponse(): ByteArray?

    external override fun readLog(): ByteArray?

    external override fun requestStop()

    external override fun isRunning(): Boolean

    external override fun lastError(): ByteArray
}
