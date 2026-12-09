package com.baduklens.vision.internal

/**
 * The doorway to the C++ side (`libbaduk_vision_jni.so`, see the files in `vision/src/main/cpp/jni/`).
 *
 * A picture goes in as raw bytes: 3 bytes per pixel in the order blue, green, red, row after row
 * from the top, `width * height * 3` bytes in all. The answers of the two `recognize` functions come
 * back as UTF-8 text that [RecognitionText] reads (`null` only if the device is out of memory).
 *
 * NOT safe to call from two threads at once - [NativeBoardRecognizer] sees to that.
 * The function names and parameter types must match the C++ file exactly.
 */
internal object RecognizerNative {

    init {
        System.loadLibrary("baduk_vision_jni")
    }

    /** Finds the board in the picture and reads its stones. */
    external fun recognize(bgr: ByteArray, width: Int, height: Int): ByteArray?

    /**
     * Reads the stones of a board whose grid corners are known. [corners] are 8 numbers:
     * x and y of the top-left, top-right, bottom-right and bottom-left corner, in pixels of the picture.
     * [boardSize] is 9, 13 or 19; any other number lets the recogniser choose.
     */
    external fun recognizeWithCorners(bgr: ByteArray, width: Int, height: Int, corners: DoubleArray, boardSize: Int): ByteArray?

    /**
     * Cuts the board out of the picture and straightens it. [corners] as in [recognizeWithCorners];
     * [boardSize] is the number of lines. Returns the bytes of a [FlatBoard], or `null` if that fails.
     */
    external fun flatten(bgr: ByteArray, width: Int, height: Int, corners: DoubleArray, boardSize: Int): ByteArray?

    /**
     * Reads the stones of a [FlatBoard] with [boardSize] lines. Returns JSON text that
     * [StoneReadingText] reads, or `null` if that fails.
     */
    external fun readStones(flatBoard: ByteArray, boardSize: Int): ByteArray?
}
