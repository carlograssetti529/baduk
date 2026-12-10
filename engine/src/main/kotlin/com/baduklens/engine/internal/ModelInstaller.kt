package com.baduklens.engine.internal

import android.content.res.AssetManager
import com.baduklens.engine.EngineModel
import java.io.File
import java.io.IOException

/** Where the engine gets the file of a neural network from. [ModelInstaller] is the real one. */
internal interface NetworkFiles {

    /** `true` if the file of [model] is ready to be opened. */
    fun isInstalled(model: EngineModel): Boolean

    /**
     * Makes sure the file of [model] is in app storage and returns it. Blocking - call it on an IO thread.
     * @throws IOException if that fails, for example because the phone's storage is full.
     */
    fun install(model: EngineModel): File
}

/**
 * KataGo opens its neural network by file path, and a file inside the APK has no path.
 * So the network in use is copied once from the APK's assets to the app's own storage.
 * Only one network is kept there; switching networks replaces it.
 */
internal class ModelInstaller(private val assets: AssetManager, private val directory: File) : NetworkFiles {

    /**
     * A copy only gets its final name when it is complete (see [install]), and the name of a network
     * contains its unique training number, so the name alone is enough to check.
     */
    override fun isInstalled(model: EngineModel): Boolean = fileOf(model).isFile

    override fun install(model: EngineModel): File {
        val target = fileOf(model)
        if (isInstalled(model)) return target

        directory.mkdirs()
        directory.listFiles()?.forEach { it.delete() } // other networks and unfinished copies
        // Copy under another name and rename at the end, so a half-copied file is never taken for a network.
        val unfinished = File(directory, model.fileName + ".part")
        assets.open(assetPath(model)).use { input ->
            unfinished.outputStream().use { output -> input.copyTo(output, bufferSize = 1 shl 16) }
        }
        if (!unfinished.renameTo(target)) throw IOException("Cannot rename ${unfinished.name} to ${target.name}")
        return target
    }

    private fun fileOf(model: EngineModel) = File(directory, model.fileName)

    private fun assetPath(model: EngineModel) = "${ModelCatalog.MODELS_DIR}/${model.fileName}"
}
