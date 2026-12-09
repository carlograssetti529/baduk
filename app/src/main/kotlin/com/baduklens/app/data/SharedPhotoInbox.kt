package com.baduklens.app.data

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Holds a picture that another app shared with this app ("Share" -> "Baduk Lens")
 * until the scan screen takes it.
 */
class SharedPhotoInbox {

    private val _pending = MutableStateFlow<Uri?>(null)

    /** The picture that is waiting, or `null`. */
    val pending: StateFlow<Uri?> = _pending.asStateFlow()

    /** Call with every intent the activity receives. Intents that do not share a picture are ignored. */
    fun offer(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("image/") != true) return
        val picture = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: return
        _pending.value = picture
    }

    /** Hands out the waiting picture, once. */
    fun take(): Uri? = _pending.getAndUpdate { null }
}
