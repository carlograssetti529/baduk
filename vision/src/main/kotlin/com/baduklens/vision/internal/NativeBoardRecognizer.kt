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

    private val secondLook = SecondLook(NativeStoneReader)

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

    /** Lets the recogniser find the board by itself, in the whole photo or in [area]. */
    private fun search(photo: Bitmap, area: Area?): RecognitionResult {
        val image = BgrImages.from(photo, area)
        val answer = RecognizerNative.recognize(image.bytes, image.width, image.height)
        return resultOf(answer, image, gridMayMove = true)
    }

    /** Reads the stones of the grid whose corners the user placed. */
    private fun fit(photo: Bitmap, corners: BoardCorners, boardSize: Int): RecognitionResult {
        val image = BgrImages.from(photo)
        val answer = RecognizerNative.recognizeWithCorners(
            image.bytes, image.width, image.height, image.placement.toPicture(corners), boardSize,
        )
        return resultOf(answer, image, gridMayMove = false) // the user put the corners there: they stay
    }

    /**
     * Reads the recogniser's [answer]. If it found a grid: first makes sure the grid is the whole
     * board and lies on the lines of the picture (only if [gridMayMove]), then takes the second look
     * at the stones.
     */
    private fun resultOf(answer: ByteArray?, image: BgrImage, gridMayMove: Boolean): RecognitionResult {
        if (answer == null) return RecognitionResult.NotFound("out_of_memory", corners = null)
        val seen = RecognitionText.parse(String(answer, Charsets.UTF_8))
        val found = if (gridMayMove) wholeBoard(seen, image) else seen
        val wasGrown = found.boardSize != seen.boardSize
        val grid = found.corners
            ?.takeIf { RecognitionMapper.hasReadableGrid(found) }
            ?.let { if (gridMayMove) GridRepair.check(image, it, found.boardSize) else GridRepair.keep(it) }
        val recognition = if (grid != null) found.copy(corners = grid.corners) else found
        val look = grid?.let { secondLook.at(image, it.corners, recognition.boardSize) }
        Log.i(
            TAG,
            "recogniser: ${seen.status}, size ${seen.boardSize}, confidence ${seen.confidence}" +
                (if (wasGrown) "; the lines go on: board grown to ${found.boardSize}" else "") +
                (grid?.let { "; grid ${if (it.wasRepaired) "moved onto the lines" else "kept"} (line fit ${it.fitBefore.toInt()} -> ${it.fitAfter.toInt()})" } ?: "") +
                (look?.let { "; second look: confidence ${it.reading.confidence}, ${it.reading.unsurePoints.size} doubtful points, repaired picture ${it.fromRepairedPicture}, ${it.falseWhites} false white stones removed" } ?: "; no second look"),
        )
        return RecognitionMapper.toResult(recognition, look, image.placement, gridWasMoved = wasGrown || grid?.wasRepaired == true)
    }

    /** [seen] with a bigger grid, if the grid the recogniser found is only a part of the board ([GridGrow]). */
    private fun wholeBoard(seen: NativeRecognition, image: BgrImage): NativeRecognition {
        val corners = seen.corners?.takeIf { RecognitionMapper.hasReadableGrid(seen) } ?: return seen
        val whole = GridGrow.check(image, corners, seen.boardSize)
        return if (whole.wasGrown) seen.copy(corners = whole.corners, boardSize = whole.boardSize) else seen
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
