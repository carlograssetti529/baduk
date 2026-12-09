package com.baduklens.app.data

import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Position
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The position on the board. The scan screen puts a position in, the analysis screen shows it and
 * plays moves on it. The current position is saved to [saveFile], so it is still there after the
 * app was closed (the moves that led to it are not kept).
 */
class GameStore(saveFile: File, scope: CoroutineScope) {

    private val file = PositionFile(saveFile)
    private val emptyBoard = GameRecord.startingFrom(Position.empty())
    private val _record = MutableStateFlow(emptyBoard)

    /** The game as it is now. */
    val record: StateFlow<GameRecord> = _record.asStateFlow()

    init {
        scope.launch {
            // Bring back the position from last time - unless the user has already put one on the board.
            file.read()?.let { saved -> _record.compareAndSet(emptyBoard, GameRecord.startingFrom(saved)) }
            // From now on, save every change. A newer change replaces a save that is still waiting.
            _record.collectLatest { record -> file.write(record.current) }
        }
    }

    /** Replaces the game, for example with a position read from a photo, or after a move. */
    fun set(record: GameRecord) {
        _record.value = record
    }
}
