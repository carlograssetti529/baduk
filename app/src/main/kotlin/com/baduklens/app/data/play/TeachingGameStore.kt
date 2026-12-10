package com.baduklens.app.data.play

import com.baduklens.core.play.TeachingGame
import com.baduklens.core.play.TeachingGameText
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the phone has kept: the teaching game the learner is playing or has just finished; [game] is `null` if there is none. */
data class SavedGame(val game: TeachingGame?)

/**
 * The teaching game against the engine. It lives longer than the screen that shows it: the
 * learner can leave in the middle of a game - or the phone can close the app - and go on later.
 */
interface TeachingGameStore {

    /** `null` until the phone has been asked for the game of last time. */
    val saved: StateFlow<SavedGame?>

    /** Starts a new game, or puts the game away (`null`). */
    fun set(game: TeachingGame?)

    /** Changes the game in one step: [change] gets the game as it is at that moment. Nothing happens if there is no game. */
    fun update(change: (TeachingGame) -> TeachingGame)
}

/** [TeachingGameStore] that keeps the game in a small text file (see [TeachingGameText]). */
class FileTeachingGameStore(
    private val file: File,
    scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : TeachingGameStore {

    private val _saved = MutableStateFlow<SavedGame?>(null)
    override val saved: StateFlow<SavedGame?> = _saved.asStateFlow()

    init {
        scope.launch {
            // Bring back the game of last time - unless the learner has already started a new one.
            val kept = read()
            _saved.compareAndSet(null, SavedGame(kept))
            // From now on, save every change. A newer change replaces a save that is still waiting.
            _saved.collectLatest { saved -> if (saved != null) write(saved.game) }
        }
    }

    override fun set(game: TeachingGame?) {
        _saved.value = SavedGame(game)
    }

    override fun update(change: (TeachingGame) -> TeachingGame) {
        _saved.update { saved -> saved?.game?.let { SavedGame(change(it)) } ?: saved }
    }

    /** The saved game; `null` if there is none or the file cannot be read. */
    private suspend fun read(): TeachingGame? = withContext(io) {
        try {
            if (file.isFile) TeachingGameText.read(file.readText()) else null
        } catch (e: IOException) {
            null
        }
    }

    /** A failure is ignored: the game goes on in memory, and the next change is saved again. */
    private suspend fun write(game: TeachingGame?) = withContext(io) {
        try {
            if (game == null) {
                file.delete()
                return@withContext
            }
            // Write a new file first and swap it in, so that a crash cannot leave half a game behind.
            val fresh = File(file.parentFile, file.name + ".new")
            fresh.writeText(TeachingGameText.write(game))
            if (!fresh.renameTo(file)) {
                file.delete()
                fresh.renameTo(file)
            }
        } catch (e: IOException) {
            // Nothing to do.
        }
    }
}
