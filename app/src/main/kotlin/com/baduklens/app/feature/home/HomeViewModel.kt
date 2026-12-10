package com.baduklens.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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

/** Keeps the home screen's view of the course up to date with the learner's progress. */
class HomeViewModel(
    private val course: CourseRepository,
    private val progress: ProgressRepository,
) : ViewModel() {

    private val language = MutableStateFlow<String?>(null)

    val state: StateFlow<HomeUiState> = combine(language.filterNotNull(), progress.progress) { language, progress ->
        HomeUi.of(course, language, progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** The screen says in which language it shows its texts ("en", "es", "ko"); the course's words follow. */
    fun onLanguage(language: String) {
        this.language.value = language
    }

    /** A new learner says where they want to start. */
    fun onLevel(level: CourseLevel) {
        viewModelScope.launch { progress.chooseLevel(level) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(container.course, container.courseProgress)
            }
        }
    }
}
