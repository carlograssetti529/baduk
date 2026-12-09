package com.baduklens.app

import android.app.Application

/** The application object. It owns the [AppContainer], which lives as long as the app's process. */
class BadukLensApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Load the neural network straight away, so the engine is ready when the first position arrives.
        container.engineController.launch()
    }
}
