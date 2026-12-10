package com.baduklens.app

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.baduklens.app.data.DataStoreSettingsRepository
import com.baduklens.app.data.EngineController
import com.baduklens.app.data.GameStore
import com.baduklens.app.data.SettingsRepository
import com.baduklens.app.data.SharedPhotoInbox
import com.baduklens.app.data.course.AssetCourseFiles
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.DataStoreProgressRepository
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.data.play.DataStoreMistakeBook
import com.baduklens.app.data.play.FileTeachingGameStore
import com.baduklens.app.data.play.MistakeBook
import com.baduklens.app.data.play.TeachingGameStore
import com.baduklens.app.data.training.DataStoreTrainingRepository
import com.baduklens.app.data.training.TrainingRepository
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.AnalysisEngines
import com.baduklens.vision.BoardRecognizer
import com.baduklens.vision.BoardRecognizers
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The app's long-lived objects, created once when the app starts.
 * Screens take what they need from here in their view-model factories (see [appContainer]).
 *
 * To add something that several screens share: create it here.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    /** For work that must go on when the user leaves a screen (loading the engine, saving the position). */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** What the user chose on the Settings screen. */
    val settings: SettingsRepository = DataStoreSettingsRepository(appContext)

    /** The Go engine (KataGo). Runs inside the app, offline. */
    val engine: AnalysisEngine = AnalysisEngines.create(appContext)

    /** Keeps [engine] loaded with the network and thread count from the settings. */
    val engineController: EngineController = EngineController(engine, settings, appScope)

    /** Reads a board from a photo. Created on first use, because it loads a native library. */
    val recognizer: BoardRecognizer by lazy { BoardRecognizers.create() }

    /** The position on the board, shared by the analysis and the scan screen. */
    val gameStore: GameStore = GameStore(File(appContext.filesDir, "current-position.sgf"), appScope)

    /** Pictures other apps share with this app. */
    val sharedPhotos: SharedPhotoInbox = SharedPhotoInbox()

    /** The lessons of the learning course. They are inside the APK (`assets/course`). */
    val course: CourseRepository = CourseRepository(AssetCourseFiles(appContext.assets))

    /** Which lessons the learner has finished, and the level they chose. */
    val courseProgress: ProgressRepository = DataStoreProgressRepository(appContext)

    /** The daily training: what is remembered about every exercise, the daily goal and the days in a row. */
    val training: TrainingRepository = DataStoreTrainingRepository(appContext)

    /** The day as the training counts days: since 1970-01-01, by the phone's clock and time zone. */
    val today: () -> Long = { LocalDate.now().toEpochDay() }

    /** The teaching game against the engine that the learner is playing, kept between visits. */
    val teachingGame: TeachingGameStore = FileTeachingGameStore(File(appContext.filesDir, "teaching-game.txt"), appScope)

    /** The learner's mistakes from their own games: the daily training asks them again. */
    val mistakes: MistakeBook = DataStoreMistakeBook(appContext)

    /** The time in milliseconds since 1970. It names a new teaching game. */
    val now: () -> Long = System::currentTimeMillis
}

/** For view-model factories: the [AppContainer] of the running app. */
fun CreationExtras.appContainer(): AppContainer {
    val application = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
    return (application as BadukLensApp).container
}
