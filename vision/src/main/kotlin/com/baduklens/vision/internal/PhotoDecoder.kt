package com.baduklens.vision.internal

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.IOException
import java.io.InputStream
import kotlin.math.max

/**
 * Decodes a picture file into an upright bitmap of a limited size. Blocking - call it on an IO thread.
 *
 * The file is opened three times (for its size, its pixels and its orientation), because a stream
 * from another app cannot be rewound.
 */
internal class PhotoDecoder(private val resolver: ContentResolver) {

    /**
     * @return `null` if [uri] is not a picture Android can decode.
     * @throws IOException or SecurityException if the file cannot be opened.
     */
    fun decode(uri: Uri, maxSide: Int): Bitmap? {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read(uri) { BitmapFactory.decodeStream(it, null, size) }
        if (size.outWidth <= 0 || size.outHeight <= 0) return null

        // First roughly, while decoding (this saves memory): by 2, 4, 8 ... but never below maxSide.
        val rough = BitmapFactory.Options().apply {
            inSampleSize = PictureSize.sampleSize(max(size.outWidth, size.outHeight), maxSide)
        }
        val decoded = read(uri) { BitmapFactory.decodeStream(it, null, rough) } ?: return null

        // Then exactly, together with turning the picture upright.
        val upright = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, uprightMatrix(uri, decoded, maxSide), true,
        )
        if (upright !== decoded) decoded.recycle()
        return upright
    }

    /** Scales to [maxSide] and undoes the camera's rotation, which a photo file only notes in its EXIF data. */
    private fun uprightMatrix(uri: Uri, decoded: Bitmap, maxSide: Int): Matrix {
        val matrix = Matrix()
        val longSide = max(decoded.width, decoded.height)
        if (longSide > maxSide) matrix.postScale(maxSide.toFloat() / longSide, maxSide.toFloat() / longSide)

        val exif = try {
            read(uri) { ExifInterface(it) }
        } catch (e: IOException) {
            null // no readable EXIF data: take the picture as it is
        }
        if (exif != null) {
            if (exif.isFlipped) matrix.postScale(-1f, 1f)
            matrix.postRotate(exif.rotationDegrees.toFloat())
        }
        return matrix
    }

    private fun <T> read(uri: Uri, block: (InputStream) -> T): T {
        val stream = resolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
        return stream.use(block)
    }
}
