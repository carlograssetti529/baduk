package com.baduklens.app.feature.about

import android.content.res.AssetManager
import com.baduklens.app.ui.text.Translated
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/**
 * One piece of software inside the app. [usedFor] says in a line what it does;
 * [file] is its licence text in `assets/licenses/` (a legal text: it is never translated).
 */
data class License(val name: Translated, val usedFor: Translated, val file: String)

/**
 * Reads the licences packed into the app. They are listed in `assets/licenses/index.json`;
 * to add one, put its text file into that folder and add an entry to the list.
 *
 * In the list, "name" and "usedFor" are English; "name_es", "usedFor_ko" and so on are the same
 * in another language. What is missing is shown in English.
 */
class LicenseStore(private val assets: AssetManager) {

    suspend fun list(): List<License> = withContext(Dispatchers.IO) {
        try {
            val entries = JSONObject(read("index.json")).getJSONArray("licenses")
            (0 until entries.length()).map { index ->
                val entry = entries.getJSONObject(index)
                License(translated(entry, "name"), translated(entry, "usedFor"), entry.getString("file"))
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

    /** The value of [key] with its translations: the values of "[key]_es", "[key]_ko" ... */
    private fun translated(entry: JSONObject, key: String): Translated {
        val prefix = key + "_"
        val others = entry.keys().asSequence()
            .filter { it.startsWith(prefix) }
            .associate { it.removePrefix(prefix) to entry.getString(it) }
        return Translated(entry.getString(key), others)
    }

    private fun read(name: String): String = assets.open("licenses/$name").bufferedReader().use { it.readText() }
}
