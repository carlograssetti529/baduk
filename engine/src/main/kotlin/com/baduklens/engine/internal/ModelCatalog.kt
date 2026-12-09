package com.baduklens.engine.internal

import android.content.res.AssetManager
import android.util.Log
import com.baduklens.engine.EngineModel
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

/**
 * Reads the list of neural networks from `assets/katago/models.json`.
 * Only networks whose file is really inside the APK are returned, so a build may leave one out.
 *
 * Good to know: Android's packaging unpacks every asset whose name ends in ".gz" and drops that
 * ending. The network "x.bin.gz" in the source folder is therefore the asset "x.bin" in the APK.
 * KataGo reads both forms, so nothing needs to be renamed by hand - see [packedName].
 */
internal object ModelCatalog {

    /** Asset folder that holds the network files. */
    const val MODELS_DIR = "katago/models"

    private const val INDEX_FILE = "katago/models.json"
    private const val TAG = "BadukLens"

    fun read(assets: AssetManager): List<EngineModel> =
        try {
            val packed = assets.list(MODELS_DIR).orEmpty().toSet()
            val entries = JSONObject(assets.open(INDEX_FILE).bufferedReader().use { it.readText() }).getJSONArray("models")
            (0 until entries.length())
                .map { entries.getJSONObject(it) }
                .mapNotNull { entry -> packedName(entry.getString("file"), packed)?.let { modelFrom(entry, it) } }
        } catch (e: IOException) {
            noModels(e)
        } catch (e: JSONException) {
            noModels(e)
        }

    /** The name under which the catalogue's [file] is inside the APK ([packed] lists what is there), or `null`. */
    fun packedName(file: String, packed: Set<String>): String? =
        listOf(file, file.removeSuffix(".gz")).firstOrNull { it in packed }

    private fun modelFrom(entry: JSONObject, packedName: String) = EngineModel(
        id = entry.getString("id"),
        title = entry.getString("title"),
        summary = entry.getString("summary"),
        fileName = packedName,
        sizeBytes = entry.getLong("bytes"),
        recommendedVisits = entry.getInt("recommendedVisits"),
    )

    /** A broken catalogue is a packaging mistake. The app still starts and says that it has no network. */
    private fun noModels(cause: Exception): List<EngineModel> {
        Log.e(TAG, "Cannot read $INDEX_FILE", cause)
        return emptyList()
    }
}
