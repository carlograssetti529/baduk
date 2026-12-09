package com.baduklens.vision

import com.baduklens.vision.internal.NativeBoardRecognizer

/** Creates the app's [BoardRecognizer]. */
object BoardRecognizers {

    /** Call once and share the result; the recogniser works on one photo at a time anyway. */
    fun create(): BoardRecognizer = NativeBoardRecognizer()
}
