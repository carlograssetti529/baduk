package com.baduklens.vision

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.baduklens.vision.internal.PhotoDecoder
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads a picture the user chose (camera file, gallery, shared from another app) as an upright [Bitmap].
 *
 * CONTRACT - the app is written against this object; keep the signatures.
 */
object PhotoLoader {

    private const val TAG = "BadukLens"

    /**
     * Reads the picture at [uri], turns it upright (EXIF orientation) and scales it down so that its
     * longer side is at most [maxSide] pixels. Returns `null` if it cannot be read as a picture.
     * Suspends; the work happens on a background thread.
     */
    suspend fun load(context: Context, uri: Uri, maxSide: Int = 2048): Bitmap? = withContext(Dispatchers.IO) {
        try {
            PhotoDecoder(context.contentResolver).decode(uri, maxSide)
        } catch (e: IOException) {
            unreadable(e)
        } catch (e: SecurityException) { // the other app took its permission back
            unreadable(e)
        } catch (e: OutOfMemoryError) {
            unreadable(e)
        }
    }

    private fun unreadable(cause: Throwable): Bitmap? {
        Log.w(TAG, "Cannot load the picture", cause)
        return null
    }
}
