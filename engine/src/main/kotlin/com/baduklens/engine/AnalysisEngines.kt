package com.baduklens.engine

import android.content.Context
import com.baduklens.engine.internal.KataGoEngine

/** Creates the app's [AnalysisEngine]. */
object AnalysisEngines {

    /** Call once (for example from the Application object) and share the result. */
    fun create(context: Context): AnalysisEngine = KataGoEngine(context.applicationContext)
}
