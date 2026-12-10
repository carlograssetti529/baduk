package com.baduklens.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.baduklens.app.data.AppLanguage
import com.baduklens.app.navigation.AppNavigation
import com.baduklens.app.ui.theme.BadukLensTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The app's only activity. All screens are Compose destinations inside [AppNavigation]. */
class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as BadukLensApp).container

    /** The language this window shows. A window keeps its language; see [followLanguageChoice]. */
    private var shownLanguage = AppLanguage.SYSTEM

    /** Called before anything is drawn: the place to give the window the language from the settings. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // `application` is not set yet at this point, but the base context already knows it.
        val settings = (newBase.applicationContext as BadukLensApp).container.settings
        shownLanguage = ChosenLanguage.read(settings)
        ChosenLanguage.configurationFor(shownLanguage, newBase.resources.configuration)?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only a fresh start can carry a newly shared picture; after a rotation the intent is an old one.
        if (savedInstanceState == null) container.sharedPhotos.offer(intent)
        setContent {
            BadukLensTheme {
                AppNavigation(sharedPhotos = container.sharedPhotos)
            }
        }
        followLanguageChoice()
    }

    /** Another app shared a picture while this app was already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        container.sharedPhotos.offer(intent)
    }

    /**
     * When another language is chosen in the settings, the window is built again in that language.
     * The screens keep what they show: Android hands their state over, as it does after a rotation.
     */
    private fun followLanguageChoice() {
        lifecycleScope.launch {
            container.settings.settings.map { it.language }.distinctUntilChanged().collect { chosen ->
                if (chosen != shownLanguage) recreate()
            }
        }
    }
}
