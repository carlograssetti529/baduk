package com.baduklens.app.data.play

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.baduklens.core.play.Mistake
import com.baduklens.core.play.MistakeText
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The learner's mistakes from their own teaching games. The review of a game writes its biggest
 * mistakes in here, and the daily training asks them again as exercises.
 */
interface MistakeBook {

    /** The mistakes, those of the newest game first. Emits again after every change. */
    val mistakes: Flow<List<Mistake>>

    /** Writes down the mistakes of a game. A mistake that is in the book already is not written twice. */
    suspend fun add(found: List<Mistake>)
}

/** The book has its own file in the app's private storage. */
private val Context.mistakeStore: DataStore<Preferences> by preferencesDataStore(name = "mistakes")

/** [MistakeBook] that keeps the mistakes in a Jetpack DataStore file, one line of text each (see [MistakeText]). */
internal class DataStoreMistakeBook(private val context: Context) : MistakeBook {

    override val mistakes: Flow<List<Mistake>> = context.mistakeStore.data
        // An unreadable file must not break the app: the book starts empty again.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { stored -> MistakeLines.read(stored[LINES].orEmpty()) }
        .distinctUntilChanged()

    override suspend fun add(found: List<Mistake>) {
        if (found.isEmpty()) return
        context.mistakeStore.edit { stored ->
            val before = MistakeLines.read(stored[LINES].orEmpty())
            stored[LINES] = MistakeLines.write(MistakeLines.with(before, found))
        }
    }

    private companion object {
        val LINES = stringSetPreferencesKey("mistakes")
    }
}

/** How the book is kept: as a set of lines. Apart from the storage, so that it is tested without a phone. */
internal object MistakeLines {

    /**
     * The book keeps this many mistakes; the oldest make room. Three games a week fill it in two
     * months, and what was asked for two months has done its work.
     */
    const val KEPT = 60

    /** The mistakes of the newest game first; within a game the biggest first. Lines that cannot be read are left out. */
    fun read(lines: Set<String>): List<Mistake> = inOrder(lines.mapNotNull(MistakeText::read))

    fun write(mistakes: List<Mistake>): Set<String> = mistakes.map(MistakeText::write).toSet()

    /** [before] with the mistakes [found] in a game. One that is known (by its name) stays as it is. */
    fun with(before: List<Mistake>, found: List<Mistake>): List<Mistake> =
        inOrder((before + found).distinctBy { it.id }).take(KEPT)

    private fun inOrder(mistakes: List<Mistake>): List<Mistake> =
        mistakes.sortedWith(compareByDescending<Mistake> { it.gameId }.thenByDescending { it.lost }.thenBy { it.moveNumber })
}
