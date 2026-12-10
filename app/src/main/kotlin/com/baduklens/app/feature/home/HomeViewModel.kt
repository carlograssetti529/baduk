package com.baduklens.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.data.play.MistakeBook
import com.baduklens.app.data.play.TeachingGameStore
import com.baduklens.app.data.training.TrainingRepository
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Keeps the home screen's view of the course up to date with the learner's progress, their daily
 * training and their teaching game.
 *
 * @param today the day, as `LocalDate.toEpochDay()` counts it.
 */
class HomeViewModel(
    private val course: CourseRepository,
    private val progress: ProgressRepository,
    private val training: TrainingRepository,
    mistakes: MistakeBook,
    games: TeachingGameStore,
    private val today: () -> Long,
) : ViewModel() {

    private val language = MutableStateFlow<String?>(null)

    /** A game changes with every move; the home screen only needs to know what kind of game is saved. */
    private val playOffer = games.saved.map(HomeUi::playOffer).distinctUntilChanged()

    val state: StateFlow<HomeUiState> =
        combine(language.filterNotNull(), progress.progress, training.progress, mistakes.mistakes, playOffer) { language, progress, training, own, offer ->
            HomeUi.of(course, language, progress, training, today(), own).copy(play = offer)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** The screen says in which language it shows its texts ("en", "es", "ko"); the course's words follow. */
    fun onLanguage(language: String) {
        this.language.value = language
    }

    /** A new learner says where they want to start. */
    fun onLevel(level: CourseLevel) {
        viewModelScope.launch { progress.chooseLevel(level) }
    }

    /** The learner chooses how many exercises a day they want to solve. */
    fun onGoal(goal: Int) {
        viewModelScope.launch { training.setGoal(goal, today()) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(
                    course = container.course,
                    progress = container.courseProgress,
                    training = container.training,
                    mistakes = container.mistakes,
                    games = container.teachingGame,
                    today = container.today,
                )
            }
        }
    }
}
