package com.baduklens.app.data

import com.baduklens.core.model.Position
import com.baduklens.core.sgf.Sgf
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps one position in a small SGF text file. Used by [GameStore]. */
internal class PositionFile(private val file: File) {

    /** The saved position, or `null` if there is none or it cannot be read. */
    suspend fun read(): Position? = withContext(Dispatchers.IO) {
        try {
            if (file.isFile) Sgf.read(file.readText())?.position else null
        } catch (e: IOException) {
            null
        }
    }

    /** Saves [position]. A failure is ignored: the saved position is only a convenience for next time. */
    suspend fun write(position: Position) = withContext(Dispatchers.IO) {
        try {
            // Write a new file first and swap it in, so a crash cannot leave half a file behind.
            val fresh = File(file.parentFile, file.name + ".new")
            fresh.writeText(Sgf.write(position))
            if (!fresh.renameTo(file)) {
                file.delete()
                fresh.renameTo(file)
            }
        } catch (e: IOException) {
            // Nothing to do.
        }
    }
}
