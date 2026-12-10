package com.baduklens.app.feature.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Keeps the list of lessons up to date with the learner's progress and the level they look at. */
class LearnViewModel(
    private val course: CourseRepository,
    private val progress: ProgressRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val language = MutableStateFlow<String?>(null)

    /** The level picked on this screen. Until the learner picks one, the level they are working on is shown. */
    private val picked: StateFlow<String?> = saved.getStateFlow(PICKED, null)

    val state: StateFlow<LearnUiState> = combine(language.filterNotNull(), picked, progress.progress) { language, picked, progress ->
        LearnUi.of(course, language, picked?.let(CourseLevel::withId), progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearnUiState())

    /** The screen says in which language it shows its texts ("en", "es", "ko"); the lessons' titles follow. */
    fun onLanguage(language: String) {
        this.language.value = language
    }

    /** The learner picks a level: its lessons are listed, and "next lesson" on the home screen follows it. */
    fun onLevel(level: CourseLevel) {
        saved[PICKED] = level.id
        viewModelScope.launch { progress.chooseLevel(level) }
    }

    companion object {
        private const val PICKED = "picked_level"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                LearnViewModel(container.course, container.courseProgress, createSavedStateHandle())
            }
        }
    }
}
