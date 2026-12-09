package com.baduklens.app.feature.about

import android.content.res.AssetManager
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** One piece of software inside the app. [file] is its licence text in `assets/licenses/`. */
data class License(val name: String, val usedFor: String, val file: String)

/**
 * Reads the licences packed into the app. They are listed in `assets/licenses/index.json`;
 * to add one, put its text file into that folder and add an entry to the list.
 */
class LicenseStore(private val assets: AssetManager) {

    suspend fun list(): List<License> = withContext(Dispatchers.IO) {
        try {
            val entries = JSONObject(read("index.json")).getJSONArray("licenses")
            (0 until entries.length()).map { index ->
                val entry = entries.getJSONObject(index)
                License(entry.getString("name"), entry.getString("usedFor"), entry.getString("file"))
            }
        } catch (e: IOException) {
            emptyList()
        } catch (e: JSONException) {
            emptyList()
        }
    }

    suspend fun textOf(license: License): String = withContext(Dispatchers.IO) {
        try {
            read(license.file)
        } catch (e: IOException) {
            ""
        }
    }

    private fun read(name: String): String = assets.open("licenses/$name").bufferedReader().use { it.readText() }
}
