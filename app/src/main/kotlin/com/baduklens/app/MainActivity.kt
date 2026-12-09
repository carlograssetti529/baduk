package com.baduklens.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.baduklens.app.navigation.AppNavigation
import com.baduklens.app.ui.theme.BadukLensTheme

/** The app's only activity. All screens are Compose destinations inside [AppNavigation]. */
class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as BadukLensApp).container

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
    }

    /** Another app shared a picture while this app was already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        container.sharedPhotos.offer(intent)
    }
}
