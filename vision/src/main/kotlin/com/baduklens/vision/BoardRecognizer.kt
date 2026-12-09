package com.baduklens.vision

import android.graphics.Bitmap

/**
 * Reads a Go position from a photo of a real board. Runs on the device, no network.
 *
 * Get one with [BoardRecognizers.create].
 *
 * CONTRACT - the app is written against this interface; keep the signatures.
 */
interface BoardRecognizer {

    /**
     * Finds the board in [photo] and reads its stones.
     * Takes about a second or more; it suspends and does the work on a background thread.
     */
    suspend fun recognize(photo: Bitmap): RecognitionResult

    /**
     * Reads the stones when the user has placed the four corners of the grid by hand.
     * [corners] are in the pixels of [photo]. [boardSize] is 9, 13 or 19, or [ANY_SIZE] to let the
     * recogniser decide. If nothing fits the corners, it searches the area around them by itself.
     */
    suspend fun recognizeWithCorners(photo: Bitmap, corners: BoardCorners, boardSize: Int): RecognitionResult

    companion object {
        /** For [recognizeWithCorners]: the board size is not known. */
        const val ANY_SIZE = 0
    }
}
