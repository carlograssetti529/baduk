package com.baduklens.app.feature.scan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.GameStore
import com.baduklens.app.data.SharedPhotoInbox
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.vision.BoardRecognizer
import com.baduklens.vision.ImagePoint
import com.baduklens.vision.PhotoLoader
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * The logic of the scan screen: a picture comes in (camera, gallery, or shared from another app),
 * the recogniser reads it, the user corrects the result, and the position goes to the board.
 */
class ScanViewModel(
    private val appContext: Context,
    private val recognizer: BoardRecognizer,
    private val gameStore: GameStore,
    private val sharedPhotos: SharedPhotoInbox,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanUiState>(ScanUiState.Capture)
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    /** The reading that is under way; a newer one replaces it. */
    private var reading: Job? = null

    init {
        // Pictures shared from other apps arrive here, also while this screen is already open.
        viewModelScope.launch {
            sharedPhotos.pending.filterNotNull().collect { sharedPhotos.take()?.let(::onPicture) }
        }
    }

    /** A picture was taken or chosen: open it and read the board. */
    fun onPicture(picture: Uri) {
        reading?.cancel()
        reading = viewModelScope.launch {
            _state.value = ScanUiState.Reading(photo = null)
            val photo = PhotoLoader.load(appContext, picture)
            if (photo == null) {
                _state.value = ScanUiState.Unreadable
                return@launch
            }
            _state.value = ScanUiState.Reading(photo)
            _state.value = ScanUiState.Review(ReviewBuilder.first(photo, recognizer.recognize(photo)))
        }
    }

    fun onCornerMoved(index: Int, position: ImagePoint) = changeReview { ReviewBuilder.moveCorner(it, index, position) }

    fun onStoneTap(point: Point) = changeReview { ReviewBuilder.cycleStone(it, point) }

    fun onToPlay(stone: Stone) = changeReview { it.copy(toPlay = stone) }

    /** Reads the stones again inside the corners as the user placed them, for a board of [size] lines. */
    fun onReadAgain(size: Int) {
        val review = currentReview() ?: return
        reading?.cancel()
        reading = viewModelScope.launch {
            _state.value = ScanUiState.Review(review.copy(busy = true))
            val result = recognizer.recognizeWithCorners(review.photo, review.corners, size)
            // The user may have corrected something meanwhile; build on what is on screen now.
            val latest = currentReview() ?: review
            _state.value = ScanUiState.Review(ReviewBuilder.readAgain(latest, result, size))
        }
    }

    /** Back to the camera for another picture. */
    fun onRetake() {
        reading?.cancel()
        _state.value = ScanUiState.Capture
    }

    /** Puts the reviewed position on the board. Returns `false` if there is nothing to put there yet. */
    fun onAccept(): Boolean {
        val review = currentReview() ?: return false
        gameStore.set(GameRecord.startingFrom(Position(review.board, review.toPlay)))
        _state.value = ScanUiState.Capture
        return true
    }

    private fun currentReview(): BoardReview? = (_state.value as? ScanUiState.Review)?.review

    private fun changeReview(change: (BoardReview) -> BoardReview) {
        val review = currentReview() ?: return
        _state.value = ScanUiState.Review(change(review))
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                val application = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ScanViewModel(application, container.recognizer, container.gameStore, container.sharedPhotos)
            }
        }
    }
}
