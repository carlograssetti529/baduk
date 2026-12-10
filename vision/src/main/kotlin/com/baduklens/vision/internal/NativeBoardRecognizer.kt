package com.baduklens.vision.internal

import android.graphics.Bitmap
import android.util.Log
import com.baduklens.vision.BoardCorners
import com.baduklens.vision.BoardRecognizer
import com.baduklens.vision.RecognitionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [BoardRecognizer] backed by the C++ recogniser. */
internal class NativeBoardRecognizer : BoardRecognizer {

    /** The C++ code keeps state in global variables, so only one photo may be worked on at a time. */
    private val oneAtATime = Mutex()

    private val checks = AnswerChecks(SecondLook(NativeStoneReader)) { Log.i(TAG, it) }

    override suspend fun recognize(photo: Bitmap): RecognitionResult = inBackground { search(photo, area = null) }

    override suspend fun recognizeWithCorners(photo: Bitmap, corners: BoardCorners, boardSize: Int): RecognitionResult =
        inBackground {
            val fitted = fit(photo, corners, boardSize)
            if (fitted is RecognitionResult.Found) return@inBackground fitted
            // The corners did not fit a grid. Perhaps they only frame the board roughly: search inside them.
            val area = SearchArea.around(corners, photo.width, photo.height)
            val found = area?.let { search(photo, it) } as? RecognitionResult.Found
            found ?: fitted
        }

    /**
     * Lets the recogniser find the board by itself, in the whole photo or in [area]. If it finds none
     * and the picture has a plain margin - a diagram on a white page -, it looks once more at the
     * picture without the margin ([PlainMargin]).
     */
    private fun search(photo: Bitmap, area: Area?): RecognitionResult {
        val image = BgrImages.from(photo, area)
        val first = searchIn(image)
        if (first is RecognitionResult.Found) return first
        val inside = PlainMargin.inside(image)?.let { image.placement.toPhoto(it, photo.width, photo.height) } ?: return first
        Log.i(TAG, "no board found; looking again without the plain margin, at $inside")
        return searchIn(BgrImages.from(photo, inside)) as? RecognitionResult.Found ?: first
    }

    private fun searchIn(image: BgrImage): RecognitionResult =
        checks.resultOf(RecognizerNative.recognize(image.bytes, image.width, image.height), image, gridMayMove = true)

    /** Reads the stones of the grid whose corners the user placed. */
    private fun fit(photo: Bitmap, corners: BoardCorners, boardSize: Int): RecognitionResult {
        val image = BgrImages.from(photo)
        val answer = RecognizerNative.recognizeWithCorners(
            image.bytes, image.width, image.height, image.placement.toPicture(corners), boardSize,
        )
        return checks.resultOf(answer, image, gridMayMove = false) // the user put the corners there: they stay
    }

    /** Runs [work] on a background thread, one call at a time. Problems of the device become "not found". */
    private suspend fun inBackground(work: () -> RecognitionResult): RecognitionResult =
        oneAtATime.withLock {
            withContext(Dispatchers.Default) {
                try {
                    work()
                } catch (e: OutOfMemoryError) {
                    RecognitionResult.NotFound("out_of_memory", corners = null)
                } catch (e: LinkageError) {
                    RecognitionResult.NotFound("native_library_missing: ${e.message}", corners = null)
                }
            }
        }

    private companion object {
        /** The name under which this class writes to the phone's log (`adb logcat -s BadukLensVision`). */
        const val TAG = "BadukLensVision"
    }
}
