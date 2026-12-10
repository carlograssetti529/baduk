package com.baduklens.engine

import android.content.Context
import com.baduklens.engine.internal.KataGoEngine
import com.baduklens.engine.internal.KataGoNative
import com.baduklens.engine.internal.ModelCatalog
import com.baduklens.engine.internal.ModelInstaller
import java.io.File

/** Creates the app's [AnalysisEngine]. */
object AnalysisEngines {

    /** Call once (for example from the Application object) and share the result. */
    fun create(context: Context): AnalysisEngine {
        val app = context.applicationContext
        val directory = File(app.filesDir, "katago")
        val networks = ModelInstaller(app.assets, File(directory, "models"))
        return KataGoEngine(directory, ModelCatalog.read(app.assets), networks) { KataGoNative }
    }
}
